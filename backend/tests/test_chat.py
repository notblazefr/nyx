"""Contract and failure-mode tests for POST /api/v1/chat."""

from collections.abc import Iterator

import pytest
from fastapi import HTTPException
from fastapi.testclient import TestClient

from app.main import app
from app.api.routes.chat import get_chat_provider
from app.providers.chat import (
    ChatCompletion,
    ProviderResponseError,
    ProviderUnavailableError,
)


class MockProvider:
    provider_name = "openai-compatible"
    model = "test-model"

    async def complete(self, message: str) -> ChatCompletion:
        assert message == "Hello NYX"
        return ChatCompletion(
            content="Hello. How can I help?",
            prompt_tokens=4,
            completion_tokens=6,
            total_tokens=10,
        )


class UnavailableProvider:
    provider_name = "openai-compatible"
    model = "test-model"

    async def complete(self, message: str) -> ChatCompletion:
        raise ProviderUnavailableError


class MalformedProvider:
    provider_name = "openai-compatible"
    model = "test-model"

    async def complete(self, message: str) -> ChatCompletion:
        raise ProviderResponseError


@pytest.fixture
def client() -> Iterator[TestClient]:
    """Run each request with the application lifespan and pooled client active."""
    with TestClient(app) as test_client:
        yield test_client


def test_chat_success_matches_v1_contract(client: TestClient, caplog: pytest.LogCaptureFixture) -> None:
    caplog.set_level("INFO", logger="nyx.provider")
    app.dependency_overrides[get_chat_provider] = lambda: MockProvider()
    try:
        response = client.post(
            "/api/v1/chat",
            json={"message": "  Hello NYX  ", "conversation_id": None},
        )
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 200
    body = response.json()
    assert body["conversation_id"]
    assert body["message"] == {
        "role": "assistant",
        "content": "Hello. How can I help?",
    }
    assert body["provider"] == "openai-compatible"
    assert body["model"] == "test-model"
    assert body["request_id"] == response.headers["x-request-id"]
    provider_record = next(
        record for record in caplog.records
        if record.getMessage() == "provider_request_complete"
    )
    assert provider_record.request_id == body["request_id"]
    assert provider_record.provider == "openai-compatible"
    assert provider_record.model == "test-model"
    assert provider_record.prompt_tokens == 4
    assert provider_record.completion_tokens == 6
    assert provider_record.total_tokens == 10
    assert "Hello NYX" not in provider_record.getMessage()


def test_chat_preserves_supplied_conversation_id(client: TestClient) -> None:
    app.dependency_overrides[get_chat_provider] = lambda: MockProvider()
    try:
        response = client.post(
            "/api/v1/chat",
            json={"message": "Hello NYX", "conversation_id": "session-123"},
        )
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 200
    assert response.json()["conversation_id"] == "session-123"


def test_request_context_adds_id_to_non_chat_responses(client: TestClient) -> None:
    response = client.get("/api/v1/health")

    assert response.status_code == 200
    assert response.headers["x-request-id"]


def test_chat_rejects_obvious_source_code_before_provider_call(client: TestClient) -> None:
    app.dependency_overrides[get_chat_provider] = lambda: MockProvider()
    try:
        for message in (
            "```python\nprint('private')\n```",
            "def internal_function():\n    return 'secret'",
            "const apiKey = 'do-not-send';",
            "#include <stdio.h>",
        ):
            response = client.post("/api/v1/chat", json={"message": message})
            assert response.status_code == 422
    finally:
        app.dependency_overrides.clear()


def test_chat_validation_rejects_blank_and_oversized_messages(client: TestClient) -> None:
    for message in ("   ", "x" * 8001):
        response = client.post("/api/v1/chat", json={"message": message})
        assert response.status_code == 422
        assert response.json() == {
            "error": {
                "code": "validation_error",
                "message": "Request validation failed",
            }
        }



def test_chat_rejects_request_body_over_byte_limit(client: TestClient) -> None:
    response = client.post(
        "/api/v1/chat",
        json={"message": "x", "extra": "a" * 65536},
    )

    assert response.status_code == 413
    assert response.json() == {
        "error": {
            "code": "request_too_large",
            "message": "Request body is too large",
        }
    }


def test_chat_validation_rejects_invalid_conversation_id(client: TestClient) -> None:
    response = client.post(
        "/api/v1/chat",
        json={"message": "Hello NYX", "conversation_id": " "},
    )

    assert response.status_code == 422


def test_chat_without_provider_configuration_returns_safe_503(client: TestClient) -> None:
    app.dependency_overrides[get_chat_provider] = lambda: None
    try:
        response = client.post("/api/v1/chat", json={"message": "Hello NYX"})
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 503
    assert response.json() == {
        "error": {
            "code": "provider_unavailable",
            "message": "The AI service is temporarily unavailable.",
        }
    }


def test_chat_upstream_failure_returns_safe_503(client: TestClient) -> None:
    app.dependency_overrides[get_chat_provider] = lambda: UnavailableProvider()
    try:
        response = client.post("/api/v1/chat", json={"message": "Hello NYX"})
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 503
    assert response.json() == {
        "error": {
            "code": "provider_unavailable",
            "message": "The AI service is temporarily unavailable.",
        }
    }


def test_chat_malformed_provider_response_returns_safe_502(client: TestClient) -> None:
    app.dependency_overrides[get_chat_provider] = lambda: MalformedProvider()
    try:
        response = client.post("/api/v1/chat", json={"message": "Hello NYX"})
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 502
    assert response.json() == {
        "error": {
            "code": "provider_error",
            "message": "The AI service returned an invalid response.",
        }
    }


def test_http_exception_handler_does_not_leak_arbitrary_detail(client: TestClient) -> None:
    async def unsafe_error() -> None:
        raise HTTPException(
            status_code=500,
            detail={
                "code": "internal_secret",
                "message": "private upstream body or stack trace",
            },
        )

    app.add_api_route("/__test/unsafe-error", unsafe_error, methods=["GET"])
    try:
        response = client.get("/__test/unsafe-error")
    finally:
        app.router.routes = [
            route
            for route in app.router.routes
            if getattr(route, "path", None) != "/__test/unsafe-error"
        ]

    assert response.status_code == 500
    assert response.json() == {
        "error": {"code": "http_error", "message": "Request failed"}
    }
    assert "private upstream body" not in response.text
