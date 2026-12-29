"""Tests for liveness and configuration-readiness endpoints."""

import socket

from fastapi.testclient import TestClient

from app.config import Settings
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

    monkeypatch.setattr(
        health,
        "get_settings",
        lambda: Settings(
            _env_file=None,
            ai_adapter_type=None,
            ai_base_url=None,
            ai_api_key=None,
            ai_model=None,
        ),
    )

    response = client.get("/api/v1/ready")

    assert response.status_code == 503
    assert response.json()["error"]["code"] == "provider_unavailable"


def test_readiness_reports_explicitly_configured_provider_without_network_call(monkeypatch) -> None:
    from app.api.routes import health
    from app.providers import endpoint_security

    monkeypatch.setattr(
        health,
        "get_settings",
        lambda: Settings(
            _env_file=None,
            environment="production",
            ai_adapter_type="openai-compatible",
            ai_base_url="https://api.provider.com/v1",
            ai_api_key="test-secret",
            ai_model="test-model",
        ),
    )
    monkeypatch.setattr(
        endpoint_security.socket,
        "getaddrinfo",
        lambda *args, **kwargs: [
            (socket.AF_INET, socket.SOCK_STREAM, socket.IPPROTO_TCP, "", ("93.184.216.34", 443))
        ],
    )

    response = client.get("/api/v1/ready")

    assert response.status_code == 200
    assert response.json() == {
        "status": "ready",
        "provider": "openai-compatible",
        "model": "test-model",
    }
