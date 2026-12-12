import numpy as np
import pandas as pd

# One place that defines the model's inputs, used by both training and serving.
COMPOUND_CODES = {"SOFT": 0, "MEDIUM": 1, "HARD": 2}
FEATURES = ["lap_number", "tyre_age", "track_temperature", "compound_code"]


def build_frame(lap_numbers, tyre_ages, track_temperature, compound_codes) -> pd.DataFrame:
    laps = np.asarray(lap_numbers, dtype=float)
    return pd.DataFrame({
        "lap_number": laps,
        "tyre_age": np.asarray(tyre_ages, dtype=float),
        "track_temperature": np.broadcast_to(np.asarray(track_temperature, dtype=float), laps.shape),
        "compound_code": np.asarray(compound_codes, dtype=float),
    })[FEATURES]