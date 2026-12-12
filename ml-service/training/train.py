import json
from datetime import datetime, timezone
from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.dummy import DummyRegressor
from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error, r2_score
from sklearn.model_selection import GroupKFold
from xgboost import XGBRegressor

from app.features import COMPOUND_CODES, FEATURES, build_frame
from training.baseline import FEATURES as LINEAR_FEATURES
from training.baseline import add_features
from training.dataset import DATA_PATH

MODELS_DIR = Path(__file__).resolve().parents[1] / "models"
MODEL_VERSION = "xgb-1.0"

PARAMS = {
    "n_estimators": 300,
    "max_depth": 3,
    "learning_rate": 0.05,
    "subsample": 0.8,
    "colsample_bytree": 0.8,
    "min_child_weight": 20,
    "random_state": 42,
    "n_jobs": 1,
}


def load_training_frame() -> pd.DataFrame:
    df = add_features(pd.read_csv(DATA_PATH))  # adds the columns the linear baseline needs
    df["compound_code"] = df["compound"].map(COMPOUND_CODES)
    return df


def cross_validate(df: pd.DataFrame) -> pd.DataFrame:
    """Leave-one-race-out: train on 6 races, test on the 7th that the model never saw."""
    x_xgb = df[FEATURES].astype(float)
    x_lin = df[LINEAR_FEATURES]
    y = df["pace_delta"]
    groups = df["session_key"]

    rows = []
    for train_idx, test_idx in GroupKFold(n_splits=groups.nunique()).split(x_xgb, y, groups):
        y_train, y_test = y.iloc[train_idx], y.iloc[test_idx]
        xgb = XGBRegressor(**PARAMS).fit(x_xgb.iloc[train_idx], y_train)
        lin = LinearRegression().fit(x_lin.iloc[train_idx], y_train)
        naive = DummyRegressor(strategy="mean").fit(x_lin.iloc[train_idx], y_train)

        xgb_pred = xgb.predict(x_xgb.iloc[test_idx])
        lin_pred = lin.predict(x_lin.iloc[test_idx])
        naive_pred = naive.predict(x_lin.iloc[test_idx])
        rows.append({
            "test_session": int(groups.iloc[test_idx].iloc[0]),
            "mae_xgb": mean_absolute_error(y_test, xgb_pred),
            "mae_linear": mean_absolute_error(y_test, lin_pred),
            "mae_naive": mean_absolute_error(y_test, naive_pred),
            "r2_xgb": r2_score(y_test, xgb_pred),
            "r2_linear": r2_score(y_test, lin_pred),
        })
    return pd.DataFrame(rows)


def main() -> None:
    df = load_training_frame()
    print(f"Training rows: {len(df)} | races: {df['session_key'].nunique()}\n")

    report = cross_validate(df)
    print("Leave-one-race-out results (each row = one unseen race):")
    print(report.round(3).to_string(index=False))
    averages = report.drop(columns="test_session").mean().round(3)
    print("\nAverage:")
    print(averages.to_string())

    # Final model: train on all races.
    x_all = df[FEATURES].astype(float)
    model = XGBRegressor(**PARAMS).fit(x_all, df["pace_delta"])

    print("\nFeature importance:")
    print(pd.Series(model.feature_importances_, index=FEATURES).round(3).sort_values(ascending=False).to_string())

    print("\nLearned pace (seconds vs driver median) at lap 25, track 35C, by tyre age:")
    ages = np.array([1, 10, 20, 30])
    print("  tyre age:", ages.tolist())
    for name, code in COMPOUND_CODES.items():
        frame = build_frame(np.full(len(ages), 25), ages, 35.0, np.full(len(ages), code))
        print(f"  {name:7}", [f"{p:+.2f}" for p in model.predict(frame)])

    MODELS_DIR.mkdir(exist_ok=True)
    model.save_model(MODELS_DIR / "tyre_model.json")
    metadata = {
        "model_version": MODEL_VERSION,
        "features": FEATURES,
        "compound_codes": COMPOUND_CODES,
        "params": PARAMS,
        "cv_metrics": averages.to_dict(),
        "training_rows": int(len(df)),
        "training_sessions": sorted(int(s) for s in df["session_key"].unique()),
        "trained_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
    }
    (MODELS_DIR / "metadata.json").write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    print(f"\nSaved model and metadata to {MODELS_DIR}")


if __name__ == "__main__":
    main()