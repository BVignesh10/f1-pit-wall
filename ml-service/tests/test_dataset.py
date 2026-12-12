import pandas as pd

from training.dataset import clean


def make_laps() -> pd.DataFrame:
    rows = []
    for lap in range(1, 11):
        rows.append({
            "session_key": 1, "driver_number": 1, "lap_number": lap,
            "lap_duration": 90.0 + lap * 0.1, "is_pit_out_lap": False,
            "date_start": pd.Timestamp("2025-01-01T12:00:00Z") + pd.Timedelta(seconds=90 * lap),
            "compound": "MEDIUM", "lap_start": 1, "tyre_age_at_start": 0,
        })
    return pd.DataFrame(rows)


def test_clean_removes_unusable_laps():
    laps = make_laps()
    laps.loc[laps["lap_number"] == 5, "lap_duration"] = 130.0   # slow outlier
    laps.loc[laps["lap_number"] == 6, "is_pit_out_lap"] = True  # out-lap
    pits = pd.DataFrame([{"session_key": 1, "driver_number": 1, "lap_number": 7}])  # in-lap
    weather = pd.DataFrame([{
        "session_key": 1,
        "recorded_at": pd.Timestamp("2025-01-01T12:00:00Z"),
        "track_temperature": 40.0,
        "rainfall": 0,
    }])

    result = clean(laps, pits, weather, min_laps=3)

    assert sorted(result["lap_number"]) == [2, 3, 4, 8, 9, 10]
    assert (result["tyre_age"] == result["lap_number"] - 1).all()


def test_clean_drops_wet_laps():
    laps = make_laps()
    pits = pd.DataFrame(columns=["session_key", "driver_number", "lap_number"])
    weather = pd.DataFrame([{
        "session_key": 1,
        "recorded_at": pd.Timestamp("2025-01-01T12:00:00Z"),
        "track_temperature": 30.0,
        "rainfall": 1,
    }])

    result = clean(laps, pits, weather, min_laps=3)

    assert result.empty