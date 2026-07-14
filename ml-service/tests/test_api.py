"""FastAPI endpoints: /health and /score response shape and behaviour."""

from __future__ import annotations

from fastapi.testclient import TestClient

from app.main import app
from app.schema import FEATURES

client = TestClient(app)

SAFE_SESSION = {
    "stake_escalation_ratio": 1.0,
    "loss_chase_score": 0.1,
    "session_duration_min": 20,
    "bets_per_min": 0.8,
    "deposit_velocity": 0.3,
    "time_of_day_bucket": 1,
    "max_single_loss": 10,
    "net_position": 5,
}

RISKY_SESSION = {
    "stake_escalation_ratio": 3.6,
    "loss_chase_score": 0.9,
    "session_duration_min": 210,
    "bets_per_min": 6.0,
    "deposit_velocity": 4.5,
    "time_of_day_bucket": 3,
    "max_single_loss": 480,
    "net_position": -620,
}


def test_health_reports_model_loaded():
    resp = client.get("/health")
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "ok"
    assert body["model_loaded"] is True
    assert body["features"] == FEATURES


def test_score_response_shape():
    resp = client.post("/score", json=RISKY_SESSION)
    assert resp.status_code == 200
    body = resp.json()

    assert set(body.keys()) == {"risk_score", "risk_band", "top_factors"}
    assert 0.0 <= body["risk_score"] <= 1.0
    assert body["risk_band"] in {"green", "amber", "red"}

    assert isinstance(body["top_factors"], list)
    assert len(body["top_factors"]) >= 1
    for factor in body["top_factors"]:
        assert set(factor.keys()) == {"feature", "contribution", "value"}
        assert factor["feature"] in FEATURES
        assert isinstance(factor["contribution"], (int, float))
        assert isinstance(factor["value"], (int, float))


def test_risky_scores_higher_than_safe():
    risky = client.post("/score", json=RISKY_SESSION).json()["risk_score"]
    safe = client.post("/score", json=SAFE_SESSION).json()["risk_score"]
    assert risky > safe


def test_missing_field_is_rejected():
    incomplete = dict(RISKY_SESSION)
    del incomplete["net_position"]
    resp = client.post("/score", json=incomplete)
    assert resp.status_code == 422


def test_out_of_range_bucket_is_rejected():
    bad = dict(SAFE_SESSION)
    bad["time_of_day_bucket"] = 9  # allowed range is 0..3
    resp = client.post("/score", json=bad)
    assert resp.status_code == 422
