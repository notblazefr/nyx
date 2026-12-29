"""Tests for liveness and configuration-readiness endpoints."""

from fastapi.testclient import TestClient

from app.api.routes.health import get_settings
from app.main import app

client = TestClient(app)


def test_health_endpoint_returns_service_status() -> None:
    response = client.get("/api/v1/health")

    assert response.status_code == 200
    assert response.json() == {
        "status": "ok",
        "service": "nyx-backend",
        "version": "1",
    }


def test_readiness_returns_503_without_provider_configuration(monkeypatch) -> None:
    from app.api.routes import health

    monkeypatch.setattr(health, "get_settings", lambda: get_settings().model_copy(update={
        "ai_base_url": None,
        "ai_api_key": None,
        "ai_model": None,
    }))

    response = client.get("/api/v1/ready")

    assert response.status_code == 503
    assert response.json()["error"]["code"] == "http_error"
