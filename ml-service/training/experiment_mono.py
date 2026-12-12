import pandas as pd
from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error, r2_score
from sklearn.model_selection import GroupKFold
from xgboost import XGBRegressor

from app.features import FEATURES
from training.baseline import FEATURES as LINEAR_FEATURES
from training.train import PARAMS, load_training_frame

# FEATURES order: lap_number, tyre_age, track_temperature, compound_code
# lap_number: pace must not get worse as fuel burns (-1); tyre_age: pace must not get better as tyres wear (+1)
MONOTONE = (-1, 1, 0, 0)

CANDIDATES = {
    "xgb_mono_depth2": {**PARAMS, "max_depth": 2, "monotone_constraints": MONOTONE},
    "xgb_mono_depth3": {**PARAMS, "monotone_constraints": MONOTONE},
}


def evaluate(df: pd.DataFrame) -> pd.DataFrame:
    y, groups = df["pace_delta"], df["session_key"]
    x_xgb, x_lin = df[FEATURES].astype(float), df[LINEAR_FEATURES]
    scores = {name: [] for name in [*CANDIDATES, "linear"]}

    for train_idx, test_idx in GroupKFold(n_splits=groups.nunique()).split(x_xgb, y, groups):
        y_train, y_test = y.iloc[train_idx], y.iloc[test_idx]
        for name, params in CANDIDATES.items():
            model = XGBRegressor(**params).fit(x_xgb.iloc[train_idx], y_train)
            pred = model.predict(x_xgb.iloc[test_idx])
            scores[name].append((mean_absolute_error(y_test, pred), r2_score(y_test, pred)))
        lin = LinearRegression().fit(x_lin.iloc[train_idx], y_train)
        pred = lin.predict(x_lin.iloc[test_idx])
        scores["linear"].append((mean_absolute_error(y_test, pred), r2_score(y_test, pred)))

    rows = []
    for name, values in scores.items():
        frame = pd.DataFrame(values, columns=["mae", "r2"])
        rows.append({"model": name, "mae": frame["mae"].mean(), "r2": frame["r2"].mean()})
    return pd.DataFrame(rows).sort_values("mae")


if __name__ == "__main__":
    print("Average over 7 unseen races (sorted, best first):")
    print(evaluate(load_training_frame()).round(3).to_string(index=False))