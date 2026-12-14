import json
import os
from dataclasses import dataclass
from functools import lru_cache
from pathlib import Path

DEFAULT_MODEL_PATH = Path(__file__).resolve().parents[1] / "models" / "linear_model.json"


@dataclass(frozen=True)
class LinearPaceModel:
    """Predicts how many seconds a lap is slower (+) or faster (-) than the driver's median lap."""

    version: str
    intercept: float
    coefficients: dict[str, float]
    mae_s: float

    def predict_delta(self, lap_number: int, tyre_age: float, track_temperature: float, compound: str) -> float:
        c = self.coefficients
        value = (self.intercept
                 + c["lap_number"] * lap_number
                 + c["track_temperature"] * track_temperature
                 + c[f"age_{compound}"] * tyre_age)
        if compound == "MEDIUM":
            value += c["is_MEDIUM"]
        elif compound == "HARD":
            value += c["is_HARD"]
        return value

    def degradation_per_lap(self, compound: str) -> float:
        return self.coefficients[f"age_{compound}"]


def load_model(path: Path | None = None) -> LinearPaceModel:
    model_path = Path(path or os.getenv("MODEL_PATH", DEFAULT_MODEL_PATH))
    data = json.loads(model_path.read_text(encoding="utf-8"))
    return LinearPaceModel(
        version=data["model_version"],
        intercept=data["intercept"],
        coefficients=data["coefficients"],
        mae_s=data["cv_metrics"]["mae_linear"],
    )


@lru_cache(maxsize=1)
def get_model() -> LinearPaceModel:
    return load_model()