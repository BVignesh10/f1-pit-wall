from typing import Literal

from pydantic import BaseModel, Field


class StrategyRequest(BaseModel):
    session_key: int
    driver_number: int
    lap_number: int = Field(ge=1, description="Current lap of the race")
    compound: Literal["SOFT", "MEDIUM", "HARD"]
    tyre_age: int = Field(ge=0, description="Laps completed on the current tyre set")
    track_temperature: float = Field(description="Track temperature in Celsius")


class StrategyResponse(BaseModel):
    pit_recommended: bool
    recommended_lap: int
    estimated_degradation_s_per_lap: float
    model_version: str