from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)

PAYLOAD = {
    "session_key": 9912,
    "driver_number": 1,
    "lap_number": 20,
    "total_laps": 53,
    "compound": "SOFT",
    "tyre_age": 18,
    "track_temperature": 43.5,
}


def test_health_reports_model_version():
    response = client.get("/health")
    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "UP"
    assert body["model_version"].startswith("linear")


def test_strategy_returns_a_valid_plan():
    response = client.post("/predict/strategy", json=PAYLOAD)
    assert response.status_code == 200
    body = response.json()
    assert 20 <= body["recommended_lap"] <= 52
    assert body["recommended_compound"] in {"MEDIUM", "HARD"}
    assert body["options"][0]["delta_vs_best_s"] == 0
    assert body["estimated_degradation_s_per_lap"] > 0


def test_invalid_compound_is_rejected():
    response = client.post("/predict/strategy", json={**PAYLOAD, "compound": "BANANA"})
    assert response.status_code == 422


def test_lap_after_the_finish_is_rejected():
    response = client.post("/predict/strategy", json={**PAYLOAD, "lap_number": 60})
    assert response.status_code == 422


def test_required_stop_cannot_use_the_same_compound():
    response = client.post("/predict/strategy", json={**PAYLOAD, "next_compound": "SOFT"})
    assert response.status_code == 422