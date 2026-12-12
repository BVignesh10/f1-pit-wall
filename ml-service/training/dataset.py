from pathlib import Path

import pandas as pd

from training.db import get_engine

DRY_COMPOUNDS = ["SOFT", "MEDIUM", "HARD"]
OUTLIER_FACTOR = 1.07  # laps slower than 107% of the driver's median are abnormal (traffic, yellows, mistakes)
MIN_LAPS = 10
DATA_PATH = Path(__file__).resolve().parents[1] / "data" / "laps_clean.csv"

LAPS_SQL = """
SELECT l.session_key, l.driver_number, l.lap_number,
       CAST(l.lap_duration AS DOUBLE PRECISION) AS lap_duration,
       l.is_pit_out_lap, l.date_start,
       s.compound, s.lap_start, s.tyre_age_at_start
FROM laps l
JOIN stints s
  ON s.session_key = l.session_key
 AND s.driver_number = l.driver_number
 AND l.lap_number BETWEEN s.lap_start AND COALESCE(s.lap_end, 999)
"""

PIT_SQL = "SELECT session_key, driver_number, lap_number FROM pit_stops"

WEATHER_SQL = "SELECT session_key, recorded_at, track_temperature, rainfall FROM weather_readings"


def clean(laps: pd.DataFrame, pits: pd.DataFrame, weather: pd.DataFrame,
          min_laps: int = MIN_LAPS) -> pd.DataFrame:
    """Turn raw laps into a clean training table (one row per usable lap)."""
    df = laps.copy()
    df["lap_duration"] = pd.to_numeric(df["lap_duration"], errors="coerce")
    df["date_start"] = pd.to_datetime(df["date_start"], utc=True).astype("datetime64[ns, UTC]")
    df = df.dropna(subset=["lap_duration", "date_start"])

    # Only dry tyres, not the first lap, not out-laps.
    df = df[df["compound"].isin(DRY_COMPOUNDS)]
    df = df[df["lap_number"] > 1]
    df = df[~df["is_pit_out_lap"].eq(True)]

    # Remove in-laps (the lap on which the driver entered the pits).
    pit_keys = (pits[["session_key", "driver_number", "lap_number"]]
                .drop_duplicates().assign(is_in_lap=True))
    df = df.merge(pit_keys, on=["session_key", "driver_number", "lap_number"], how="left")
    df = df[df["is_in_lap"].isna()].drop(columns="is_in_lap")

    # Attach the nearest weather reading (by time) to every lap.
    w = weather.copy()
    w["recorded_at"] = pd.to_datetime(w["recorded_at"], utc=True).astype("datetime64[ns, UTC]")
    w = w.dropna(subset=["recorded_at"]).sort_values("recorded_at")
    df = df.sort_values("date_start")
    df = pd.merge_asof(df, w[["session_key", "recorded_at", "track_temperature", "rainfall"]],
                       left_on="date_start", right_on="recorded_at",
                       by="session_key", direction="nearest")
    df = df.dropna(subset=["track_temperature"])
    df = df[df["rainfall"].fillna(0) == 0]

    # Feature: how many laps old is the tyre on this lap.
    df["tyre_age"] = df["tyre_age_at_start"].fillna(0) + (df["lap_number"] - df["lap_start"])

    # Drop abnormal slow laps, then drivers with too few laps left.
    keys = ["session_key", "driver_number"]
    median = df.groupby(keys)["lap_duration"].transform("median")
    df = df[df["lap_duration"] <= median * OUTLIER_FACTOR]
    df = df.groupby(keys).filter(lambda g: len(g) >= min_laps).copy()

    # Target: pace relative to the driver's own typical lap in this race.
    df["baseline"] = df.groupby(keys)["lap_duration"].transform("median")
    df["pace_delta"] = df["lap_duration"] - df["baseline"]

    columns = ["session_key", "driver_number", "lap_number", "compound", "tyre_age",
               "track_temperature", "lap_duration", "pace_delta"]
    return df[columns].reset_index(drop=True)


def build_dataset(save: bool = True) -> pd.DataFrame:
    engine = get_engine()
    laps = pd.read_sql(LAPS_SQL, engine)
    pits = pd.read_sql(PIT_SQL, engine)
    weather = pd.read_sql(WEATHER_SQL, engine)
    df = clean(laps, pits, weather)
    print(f"Raw laps joined with stints: {len(laps)}  ->  clean laps: {len(df)}")
    if save:
        DATA_PATH.parent.mkdir(parents=True, exist_ok=True)
        df.to_csv(DATA_PATH, index=False)
        print(f"Saved to {DATA_PATH}")
    return df


if __name__ == "__main__":
    build_dataset()