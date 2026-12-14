from app.model import LinearPaceModel
from app.strategy import best_plans

MODEL = LinearPaceModel(
    version="test",
    intercept=0.0,
    coefficients={
        "lap_number": -0.05,
        "track_temperature": 0.0,
        "age_SOFT": 0.10,
        "age_MEDIUM": 0.05,
        "age_HARD": 0.02,
        "is_MEDIUM": 0.2,
        "is_HARD": 0.4,
    },
    mae_s=0.5,
)


def run(**overrides):
    params = dict(lap_number=20, total_laps=50, compound="SOFT", tyre_age=30,
                  track_temperature=35.0, pit_loss_s=22.0, stop_required=True, next_compound=None)
    params.update(overrides)
    return best_plans(MODEL, **params)


def test_required_stop_uses_a_different_compound_and_valid_lap():
    plans = run()
    assert plans
    assert all(p.compound != "SOFT" for p in plans)
    assert all(20 <= p.pit_lap <= 49 for p in plans)


def test_plans_are_sorted_fastest_first():
    totals = [p.total_s for p in run()]
    assert totals == sorted(totals)


def test_worn_tyres_beat_staying_out():
    assert run(stop_required=False)[0].pit_lap is not None


def test_huge_pit_loss_makes_staying_out_best():
    assert run(stop_required=False, pit_loss_s=500.0)[0].pit_lap is None


def test_forced_next_compound_is_respected():
    plans = run(next_compound="HARD")
    assert len(plans) == 1
    assert plans[0].compound == "HARD"


def test_best_pit_lap_balances_old_and_new_tyre_wear():
    plan = run(lap_number=1, tyre_age=0)[0]
    assert 5 < plan.pit_lap < 40