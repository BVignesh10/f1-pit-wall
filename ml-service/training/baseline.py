import numpy as np
import pandas as pd
from sklearn.dummy import DummyRegressor
from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error, r2_score
from sklearn.model_selection import GroupKFold

from training.dataset import DATA_PATH

COMPOUNDS = ["SOFT", "MEDIUM", "HARD"]
FEATURES = ["lap_number", "track_temperature",
            "age_SOFT", "age_MEDIUM", "age_HARD",
            "is_MEDIUM", "is_HARD"]


def add_features(df: pd.DataFrame) -> pd.DataFrame:
    out = df.copy()
    for compound in COMPOUNDS:
        # tyre age counts only on rows of that compound, so each compound gets its own slope
        out[f"age_{compound}"] = np.where(out["compound"] == compound, out["tyre_age"], 0)
    out["is_MEDIUM"] = (out["compound"] == "MEDIUM").astype(int)
    out["is_HARD"] = (out["compound"] == "HARD").astype(int)
    return out


def main() -> None:
    df = add_features(pd.read_csv(DATA_PATH))
    X, y, groups = df[FEATURES], df["pace_delta"], df["session_key"]

    # Leave-one-race-out cross-validation
    folds = GroupKFold(n_splits=groups.nunique())
    rows = []
    for train_idx, test_idx in folds.split(X, y, groups):
        model = LinearRegression().fit(X.iloc[train_idx], y.iloc[train_idx])
        naive = DummyRegressor(strategy="mean").fit(X.iloc[train_idx], y.iloc[train_idx])
        y_test = y.iloc[test_idx]
        rows.append({
            "test_session": int(groups.iloc[test_idx].iloc[0]),
            "mae_model": mean_absolute_error(y_test, model.predict(X.iloc[test_idx])),
            "mae_naive": mean_absolute_error(y_test, naive.predict(X.iloc[test_idx])),
            "r2_model": r2_score(y_test, model.predict(X.iloc[test_idx])),
        })
    report = pd.DataFrame(rows)
    print("Leave-one-race-out results (each row = one unseen race):")
    print(report.round(3).to_string(index=False))
    print("\nAverage:")
    print(report[["mae_model", "mae_naive", "r2_model"]].mean().round(3).to_string())

    # Fit on all data to read the coefficients
    model = LinearRegression().fit(X, y)
    coefficients = pd.Series(model.coef_, index=FEATURES)
    print("\nCoefficients (seconds):")
    print(coefficients.round(4).to_string())
    print("\nInterpretation:")
    print(f"  Fuel effect: {coefficients['lap_number']:+.4f} s per race lap (negative = car gets faster as fuel burns)")
    for compound in COMPOUNDS:
        print(f"  {compound} degradation: {coefficients[f'age_{compound}']:+.4f} s per lap of tyre age")


if __name__ == "__main__":
    main()