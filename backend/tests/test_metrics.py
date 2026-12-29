"""Tests for bounded-cardinality metrics and the opt-in scrape endpoint."""

from types import SimpleNamespace

from fastapi.testclient import TestClient

from app.api.routes import metrics as metrics_route
from app.main import app
from app.metrics import MetricsRegistry, metrics


def test_metrics_registry_tracks_http_provider_and_token_usage() -> None:
    registry = MetricsRegistry()
    registry.observe_http_request("POST", 200, 0.125)
    registry.observe_http_request("CUSTOM-VERB", 503, 0.5)
    registry.observe_provider_request("success", 0.25, 3, 5, 8)
    registry.observe_provider_request("untrusted-outcome", 1.0)

    rendered = registry.render_prometheus()

    assert 'nyx_http_requests_total{method="POST",status_class="2xx"} 1' in rendered
    assert 'nyx_http_requests_total{method="OTHER",status_class="5xx"} 1' in rendered
    assert 'nyx_provider_requests_total{outcome="success"} 1' in rendered
    assert 'nyx_provider_requests_total{outcome="unavailable"} 1' in rendered
    assert 'nyx_provider_tokens_total{type="prompt"} 3' in rendered
    assert 'nyx_provider_tokens_total{type="completion"} 5' in rendered
    assert 'nyx_provider_tokens_total{type="total"} 8' in rendered
    assert 'le="+Inf"' in rendered
    assert "CUSTOM-VERB" not in rendered


def test_metrics_registry_does_not_emit_dynamic_or_sensitive_labels() -> None:
    registry = MetricsRegistry()
    registry.observe_provider_request("success", 0.2, 2, 3, 5)
    rendered = registry.render_prometheus()

    for forbidden in ("account_id", "user_id", "request_id", "model=", "provider=", "prompt="):
        assert forbidden not in rendered


def test_metrics_endpoint_is_disabled_by_default(monkeypatch) -> None:
    monkeypatch.setattr(
        metrics_route,
        "get_settings",
        lambda: SimpleNamespace(metrics_enabled=False),
    )
    with TestClient(app) as client:
        response = client.get("/metrics")

    assert response.status_code == 404


def test_metrics_endpoint_returns_prometheus_when_enabled(monkeypatch) -> None:
    monkeypatch.setattr(
        metrics_route,
        "get_settings",
        lambda: SimpleNamespace(metrics_enabled=True),
    )
    metrics.reset()
    metrics.observe_http_request("GET", 200, 0.01)
    try:
        with TestClient(app) as client:
            response = client.get("/metrics")
    finally:
        metrics.reset()

    assert response.status_code == 200
    assert response.headers["cache-control"] == "no-store"
    assert "nyx_http_requests_total" in response.text
    assert "text/plain" in response.headers["content-type"]
