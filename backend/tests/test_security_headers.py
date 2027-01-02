"""Tests for baseline HTTP response security headers."""

from fastapi.testclient import TestClient

from app.main import app


EXPECTED_HEADERS = {
    "cache-control": "no-store",
    "x-content-type-options": "nosniff",
    "x-frame-options": "DENY",
    "referrer-policy": "no-referrer",
    "content-security-policy": "default-src 'none'; frame-ancestors 'none'",
}


def assert_security_headers(response) -> None:
    for name, value in EXPECTED_HEADERS.items():
        assert response.headers[name] == value


def test_security_headers_are_added_to_success_responses() -> None:
    with TestClient(app) as client:
        response = client.get("/api/v1/health")

    assert response.status_code == 200
    assert_security_headers(response)
    assert response.headers["x-request-id"]


def test_security_headers_are_added_to_api_error_responses() -> None:
    with TestClient(app) as client:
        response = client.post("/api/v1/chat", json={"message": "Hello NYX"})

    assert response.status_code == 503
    assert_security_headers(response)


def test_security_headers_are_added_to_early_body_limit_rejections() -> None:
    with TestClient(app) as client:
        response = client.post(
            "/api/v1/chat",
            json={"message": "x", "extra": "a" * 65536},
        )

    assert response.status_code == 413
    assert_security_headers(response)
