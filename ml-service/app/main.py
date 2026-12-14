from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.model import get_model
from app.schemas import PlanOption, StrategyRequest, StrategyResponse
from app.strategy import best_plans


@asynccontextmanager
async def lifespan(_: FastAPI):
    get_model()  # fail fast at startup if the model file is missing
    yield


app = FastAPI(title="F1 Pit Wall ML Service", version="0.2.0", lifespan=lifespan)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP", "service": "ml-service", "model_version": get_model().version}


@app.post("/predict/strategy", response_model=StrategyResponse)
def predict_strategy(request: StrategyRequest) -> StrategyResponse:
    model = get_model()
    plans = best_plans(
        model,
        lap_number=request.lap_number,
        total_laps=request.total_laps,
        compound=request.compound,
        tyre_age=request.tyre_age,
        track_temperature=request.track_temperature,
        pit_loss_s=request.pit_loss_s,
        stop_required=request.stop_required,
        next_compound=request.next_compound,
    )
    best = plans[0]
    return StrategyResponse(
        pit_recommended=best.pit_lap == request.lap_number,
        recommended_lap=best.pit_lap,
        recommended_compound=best.compound,
        estimated_degradation_s_per_lap=round(model.degradation_per_lap(request.compound), 4),
        options=[
            PlanOption(pit_lap=p.pit_lap, compound=p.compound, delta_vs_best_s=round(p.total_s - best.total_s, 2))
            for p in plans
        ],
        model_version=model.version,
        model_mae_s=model.mae_s,
    )