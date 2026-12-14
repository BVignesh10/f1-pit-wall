import json
from datetime import datetime, timezone
from pathlib import Path

import pandas as pd
from sklearn.dummy import DummyRegressor
from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error, r2_score
from sklearn.model_selection import GroupKFold

from training.baseline import FEATURES, add_features
from training.dataset import DATA_PATH

MODEL_PATH = Path(__file__).resolve().parents[1] / "models" / "linear_model.json"
MODEL_VERSION = "linear-1.0"


def cross_validate(x: pd.DataFrame, y: pd.Series, groups: pd.Series) -> dict:
    """Leave-one-race-out scores, the same test we used to pick this model."""
    maes, naive_maes, r2s = [], [], []
    for train_idx, test_idx in GroupKFold(n_splits=groups.nunique()).split(x, y, groups):
        model = LinearRegression().fit(x.iloc[train_idx], y.iloc[train_idx])
        naive = DummyRegressor(strategy="mean").fit(x.iloc[train_idx], y.iloc[train_idx])
        y_test = y.iloc[test_idx]
        pred = model.predict(x.iloc[test_idx])
        maes.append(mean_absolute_error(y_test, pred))
        naive_maes.append(mean_absolute_error(y_test, naive.predict(x.iloc[test_idx])))
        r2s.append(r2_score(y_test, pred))
    return {
        "mae_linear": round(sum(maes) / len(maes), 4),
        "mae_naive": round(sum(naive_maes) / len(naive_maes), 4),
        "r2_linear": round(sum(r2s) / len(r2s), 4),
    }


def main() -> None:
    df = add_features(pd.read_csv(DATA_PATH))
    x, y, groups = df[FEATURES], df["pace_delta"], df["session_key"]

    metrics = cross_validate(x, y, groups)
    print("Leave-one-race-out metrics:", metrics)

    model = LinearRegression().fit(x, y)
    payload = {
        "model_version": MODEL_VERSION,
        "intercept": round(float(model.intercept_), 6),
        "coefficients": {name: round(float(value), 6) for name, value in zip(FEATURES, model.coef_)},
        "cv_metrics": metrics,
        "training_rows": int(len(df)),
        "training_sessions": sorted(int(s) for s in groups.unique()),
        "trained_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
    }
    MODEL_PATH.parent.mkdir(exist_ok=True)
    MODEL_PATH.write_text(json.dumps(payload, indent=2), encoding="utf-8")

    print("\nCoefficients:")
    for name, value in payload["coefficients"].items():
        print(f"  {name:18} {value:+.4f}")
    print(f"\nSaved {MODEL_PATH}")


if __name__ == "__main__":
    main()