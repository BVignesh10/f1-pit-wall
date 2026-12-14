from typing import Literal

from pydantic import BaseModel, Field, model_validator

Compound = Literal["SOFT", "MEDIUM", "HARD"]


class StrategyRequest(BaseModel):
    session_key: int
    driver_number: int
    lap_number: int = Field(ge=1, description="Current lap of the race")
    total_laps: int = Field(ge=2, le=100, description="Race distance in laps")
    compound: Compound
    tyre_age: int = Field(ge=0, description="Age in laps of the current tyres on this lap")
    track_temperature: float = Field(description="Track temperature in Celsius")
    stop_required: bool = Field(default=True, description="True if the driver has not yet used two different dry compounds")
    next_compound: Compound | None = Field(default=None, description="Force a specific next tyre; otherwise all are evaluated")
    pit_loss_s: float = Field(default=22.0, gt=0, le=60, description="Time lost by a pit stop in seconds (varies by track)")

    @model_validator(mode="after")
    def check_consistency(self):
        if self.lap_number > self.total_laps:
            raise ValueError("lap_number cannot be greater than total_laps")
        if self.stop_required:
            if self.lap_number >= self.total_laps:
                raise ValueError("a required stop needs at least one lap left")
            if self.next_compound == self.compound:
                raise ValueError("next_compound must differ from compound when a stop is required")
        return self


class PlanOption(BaseModel):
    pit_lap: int | None
    compound: Compound | None
    delta_vs_best_s: float


class StrategyResponse(BaseModel):
    pit_recommended: bool
    recommended_lap: int | None
    recommended_compound: Compound | None
    estimated_degradation_s_per_lap: float
    options: list[PlanOption]
    model_version: str
    model_mae_s: float