from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "UP"


def test_worn_soft_tyre_should_pit_now():
    payload = {
        "session_key": 9912,
        "driver_number": 1,
        "lap_number": 20,
        "compound": "SOFT",
        "tyre_age": 20,
        "track_temperature": 43.5,
    }
    response = client.post("/predict/strategy", json=payload)
    assert response.status_code == 200
    body = response.json()
    assert body["pit_recommended"] is True
    assert body["recommended_lap"] == 20


def test_fresh_hard_tyre_should_not_pit():
    payload = {
        "session_key": 9912,
        "driver_number": 1,
        "lap_number": 5,
        "compound": "HARD",
        "tyre_age": 5,
        "track_temperature": 30.0,
    }
    response = client.post("/predict/strategy", json=payload)
    body = response.json()
    assert body["pit_recommended"] is False
    assert body["recommended_lap"] == 35


def test_invalid_compound_is_rejected():
    payload = {
        "session_key": 9912,
        "driver_number": 1,
        "lap_number": 5,
        "compound": "BANANA",
        "tyre_age": 5,
        "track_temperature": 30.0,
    }
    response = client.post("/predict/strategy", json=payload)
    assert response.status_code == 422