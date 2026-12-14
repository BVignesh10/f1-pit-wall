from dataclasses import dataclass

from app.model import LinearPaceModel

COMPOUNDS = ("SOFT", "MEDIUM", "HARD")


@dataclass(frozen=True)
class Plan:
    pit_lap: int | None       # None means "stay out to the end"
    compound: str | None      # tyre fitted at the stop
    total_s: float            # predicted time relative to the driver's median pace (lower is faster)


def stint_time(model: LinearPaceModel, compound: str, first_lap: int, last_lap: int,
               first_age: int, track_temperature: float) -> float:
    return sum(
        model.predict_delta(lap, first_age + (lap - first_lap), track_temperature, compound)
        for lap in range(first_lap, last_lap + 1)
    )


def best_plans(model: LinearPaceModel, *, lap_number: int, total_laps: int, compound: str,
               tyre_age: int, track_temperature: float, pit_loss_s: float,
               stop_required: bool, next_compound: str | None = None) -> list[Plan]:
    """Best plan for each choice (stay out, or stop for each tyre), fastest first.

    A plan with pit_lap = p means: enter the pits at the end of lap p, fresh tyres from lap p + 1.
    """
    plans: list[Plan] = []

    if not stop_required:
        stay = stint_time(model, compound, lap_number, total_laps, tyre_age, track_temperature)
        plans.append(Plan(None, None, stay))

    options = [next_compound] if next_compound else list(COMPOUNDS)
    if stop_required:
        options = [c for c in options if c != compound]  # rules: use two different dry compounds

    for new_compound in options:
        best: Plan | None = None
        for pit_lap in range(lap_number, total_laps):
            old_stint = stint_time(model, compound, lap_number, pit_lap, tyre_age, track_temperature)
            new_stint = stint_time(model, new_compound, pit_lap + 1, total_laps, 1, track_temperature)
            plan = Plan(pit_lap, new_compound, old_stint + pit_loss_s + new_stint)
            if best is None or plan.total_s < best.total_s:  # '<' keeps the earliest lap on ties
                best = plan
        if best is not None:
            plans.append(best)

    return sorted(plans, key=lambda p: p.total_s)