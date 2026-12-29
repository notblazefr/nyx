"""Tests for the provider adapter registry and OpenAI-compatible adapter."""

import httpx
import pytest

from app.config import Settings
from app.providers.chat import (
    ChatCompletion,
    OpenAICompatibleChatProvider,
    ProviderAdapterNotRegisteredError,
    ProviderAdapterRegistry,
    ProviderResponseError,
    ProviderUnavailableError,
    build_chat_provider,
)


@pytest.mark.asyncio
async def test_provider_parses_chat_completion(monkeypatch) -> None:
    async def fake_post(self, url, headers=None, json=None, timeout=None):
        assert url == "https://example.test/v1/chat/completions"
        assert headers["Authorization"] == "Bearer test-secret"
        assert json["model"] == "test-model"
        assert json["max_completion_tokens"] == 512
        assert json["store"] is False
        return httpx.Response(
            200,
            json={
                "choices": [
                    {"message": {"role": "assistant", "content": "  Hi there  "}}
                ],
                "usage": {
                    "prompt_tokens": 11,
                    "completion_tokens": 7,
                    "total_tokens": 18,
                },
            },
        )

    monkeypatch.setattr(httpx.AsyncClient, "post", fake_post)
    provider = OpenAICompatibleChatProvider(
        base_url="https://example.test/v1",
        api_key="test-secret",
        model="test-model",
    )

    result = await provider.complete("Hello")

    assert result.content == "Hi there"
    assert result.prompt_tokens == 11
    assert result.completion_tokens == 7
    assert result.total_tokens == 18



@pytest.mark.asyncio
async def test_provider_uses_injected_application_scoped_client(monkeypatch) -> None:
    shared_client = httpx.AsyncClient(follow_redirects=False)
    observed_clients = []

    async def fake_post(self, url, headers=None, json=None, timeout=None):
        observed_clients.append(self)
        return httpx.Response(
            200,
            json={"choices": [{"message": {"content": "Pooled"}}]},
        )

    monkeypatch.setattr(httpx.AsyncClient, "post", fake_post)
    provider = OpenAICompatibleChatProvider(
        base_url="https://example.test/v1",
        api_key="test-secret",
        model="test-model",
    )
    provider.set_client(shared_client)

    try:
        result = await provider.complete("Hello")
    finally:
        await shared_client.aclose()

    assert result.content == "Pooled"
    assert observed_clients == [shared_client]


@pytest.mark.asyncio
async def test_provider_maps_rate_limit_to_unavailable(monkeypatch) -> None:
    async def fake_post(self, url, headers=None, json=None):
        return httpx.Response(429, json={"error": "rate limited"})

    monkeypatch.setattr(httpx.AsyncClient, "post", fake_post)
    provider = OpenAICompatibleChatProvider(
        base_url="https://example.test/v1",
        api_key="test-secret",
        model="test-model",
    )

    with pytest.raises(ProviderUnavailableError):
        await provider.complete("Hello")


@pytest.mark.asyncio
async def test_provider_rejects_malformed_json_shape(monkeypatch) -> None:
    async def fake_post(self, url, headers=None, json=None):
        return httpx.Response(200, json={"choices": []})

    monkeypatch.setattr(httpx.AsyncClient, "post", fake_post)
    provider = OpenAICompatibleChatProvider(
        base_url="https://example.test/v1",
        api_key="test-secret",
        model="test-model",
    )

    with pytest.raises(ProviderResponseError):
        await provider.complete("Hello")


def test_registry_creates_only_explicitly_requested_adapter() -> None:
    settings = Settings()
    created = object()

    registry = ProviderAdapterRegistry()
    registry.register("custom-test", lambda configured: created)

    assert registry.registered_types == ("custom-test",)
    assert registry.create("custom-test", settings) is created


def test_registry_rejects_duplicate_and_empty_adapter_names() -> None:
    registry = ProviderAdapterRegistry()
    factory = lambda settings: None
    registry.register("custom-test", factory)

    with pytest.raises(ValueError):
        registry.register("custom-test", factory)
    with pytest.raises(ValueError):
        registry.register("   ", factory)


def test_registry_does_not_fall_back_for_unknown_adapter() -> None:
    registry = ProviderAdapterRegistry()
    registry.register("known", lambda settings: None)

    with pytest.raises(ProviderAdapterNotRegisteredError):
        registry.create("unknown", Settings())


def test_build_chat_provider_requires_explicit_adapter_type() -> None:
    settings = Settings(
        ai_base_url="https://example.test/v1",
        ai_api_key="test-secret",
        ai_model="test-model",
    )

    assert build_chat_provider(settings) is None


def test_build_chat_provider_does_not_fall_back_for_unknown_type() -> None:
    settings = Settings(
        ai_adapter_type="not-registered",
        ai_base_url="https://example.test/v1",
        ai_api_key="test-secret",
        ai_model="test-model",
    )

    assert build_chat_provider(settings) is None


def test_build_chat_provider_builds_explicit_compatible_adapter(monkeypatch) -> None:
    monkeypatch.setattr(
        "app.providers.endpoint_security.socket.getaddrinfo",
        lambda host, port, **kwargs: [
            (2, 1, 6, "", ("93.184.216.34", port))
        ],
    )
    settings = Settings(
        ai_adapter_type="openai-compatible",
        ai_base_url="https://api.provider.com/v1",
        ai_api_key="test-secret",
        ai_model="test-model",
    )

    provider = build_chat_provider(settings)

    assert isinstance(provider, OpenAICompatibleChatProvider)
    assert provider.provider_name == "openai-compatible"
    assert provider.model == "test-model"



@pytest.mark.asyncio
async def test_provider_ignores_invalid_usage_metadata(monkeypatch) -> None:
    async def fake_post(self, url, headers=None, json=None, timeout=None):
        return httpx.Response(
            200,
            json={
                "choices": [{"message": {"content": "Usage unknown"}}],
                "usage": {
                    "prompt_tokens": -1,
                    "completion_tokens": "7",
                    "total_tokens": True,
                },
            },
        )

    monkeypatch.setattr(httpx.AsyncClient, "post", fake_post)
    provider = OpenAICompatibleChatProvider(
        base_url="https://example.test/v1",
        api_key="test-secret",
        model="test-model",
    )

    result = await provider.complete("Hello")

    assert result.content == "Usage unknown"
    assert result.prompt_tokens is None
    assert result.completion_tokens is None
    assert result.total_tokens is None


def test_http_pool_settings_are_bounded_and_validated() -> None:
    settings = Settings(
        http_max_connections=80,
        http_max_keepalive_connections=16,
        http_keepalive_expiry_seconds=25,
    )

    assert settings.http_max_connections == 80
    assert settings.http_max_keepalive_connections == 16
    assert settings.http_keepalive_expiry_seconds == 25

    with pytest.raises(ValueError):
        Settings(http_max_connections=0)
    with pytest.raises(ValueError):
        Settings(http_max_keepalive_connections=501)
    with pytest.raises(ValueError):
        Settings(http_keepalive_expiry_seconds=0)
