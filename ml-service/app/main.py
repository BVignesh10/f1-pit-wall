from fastapi import FastAPI

from app.schemas import StrategyRequest, StrategyResponse

app = FastAPI(title="F1 Pit Wall ML Service", version="0.1.0")

MODEL_VERSION = "stub-rules-0.1"

# Placeholder rules, NOT a trained model. Replaced by XGBoost on Day 10.
DEGRADATION_S_PER_LAP = {"SOFT": 0.12, "MEDIUM": 0.07, "HARD": 0.04}
PIT_WINDOW_LAPS = {"SOFT": 15, "MEDIUM": 25, "HARD": 35}


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP", "service": "ml-service", "model_version": MODEL_VERSION}


@app.post("/predict/strategy", response_model=StrategyResponse)
def predict_strategy(request: StrategyRequest) -> StrategyResponse:
    window = PIT_WINDOW_LAPS[request.compound]
    laps_left = max(0, window - request.tyre_age)

    # Hotter track means faster wear (simple placeholder factor).
    temp_factor = 1.0 + max(0.0, request.track_temperature - 35.0) * 0.02
    degradation = round(DEGRADATION_S_PER_LAP[request.compound] * temp_factor, 3)

    return StrategyResponse(
        pit_recommended=laps_left == 0,
        recommended_lap=request.lap_number + laps_left,
        estimated_degradation_s_per_lap=degradation,
        model_version=MODEL_VERSION,
    )