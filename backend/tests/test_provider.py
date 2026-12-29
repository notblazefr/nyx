"""Tests for the OpenAI-compatible provider adapter."""

import httpx
import pytest

from app.providers.chat import (
    OpenAICompatibleChatProvider,
    ProviderResponseError,
    ProviderUnavailableError,
)


@pytest.mark.asyncio
async def test_provider_parses_chat_completion(monkeypatch) -> None:
    async def fake_post(self, url, headers=None, json=None):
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
                ]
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
