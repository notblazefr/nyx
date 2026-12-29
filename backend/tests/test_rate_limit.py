"""Tests for sliding-window rate limiting and safe 429 responses."""

import asyncio

import pytest
from fastapi.testclient import TestClient

from app.api.routes import chat as chat_route
from app.config import get_settings
from app.main import app
from app.rate_limit import (
    InMemorySlidingWindowStore,
    RateLimiter,
    RateLimitExceeded,
)


@pytest.mark.asyncio
async def test_sliding_window_allows_limit_then_returns_retry_after() -> None:
    now = [100.0]
    store = InMemorySlidingWindowStore(clock=lambda: now[0])
    limiter = RateLimiter(store, limit=2, window_seconds=10)

    await limiter.check("client-a")
    await limiter.check("client-a")
    with pytest.raises(RateLimitExceeded) as error:
        await limiter.check("client-a")

    assert error.value.retry_after_seconds == 10
    now[0] = 110.0
    await limiter.check("client-a")


@pytest.mark.asyncio
async def test_rate_limit_is_atomic_under_concurrent_requests() -> None:
    store = InMemorySlidingWindowStore()
    limiter = RateLimiter(store, limit=5, window_seconds=60)

    async def attempt() -> bool:
        try:
            await limiter.check("same-client")
            return True
        except RateLimitExceeded:
            return False

    results = await asyncio.gather(*(attempt() for _ in range(20)))
    assert sum(results) == 5


@pytest.mark.asyncio
async def test_store_bounds_key_cardinality_and_fails_closed() -> None:
    store = InMemorySlidingWindowStore(max_keys=1)
    assert await store.consume("one", 5, 60) is None
    assert await store.consume("two", 5, 60) == 60


def test_chat_endpoint_returns_safe_429_and_retry_after(monkeypatch) -> None:
    settings = get_settings()
    monkeypatch.setattr(
        chat_route,
        "get_settings",
        lambda: settings.model_copy(update={
            "rate_limit_enabled": True,
            "rate_limit_requests": 1,
            "rate_limit_window_seconds": 60,
        }),
    )
    monkeypatch.setattr(chat_route, "rate_limit_store", InMemorySlidingWindowStore())

    async def no_provider():
        return None

    app.dependency_overrides[chat_route.get_chat_provider] = lambda: None
    try:
        with TestClient(app) as client:
            first = client.post("/api/v1/chat", json={"message": "Hello NYX"})
            second = client.post("/api/v1/chat", json={"message": "Hello NYX"})
    finally:
        app.dependency_overrides.clear()

    assert first.status_code == 503
    assert second.status_code == 429
    assert second.headers["retry-after"].isdigit()
    assert second.json() == {
        "error": {
            "code": "rate_limit_exceeded",
            "message": "Too many requests. Please retry later.",
        }
    }
