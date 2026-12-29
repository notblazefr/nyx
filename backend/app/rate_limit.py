"""Backend-local rate limiting with a replaceable shared-store contract.

The in-memory implementation is a single-process safety layer only. Production
multi-worker/replica deployments must inject a shared atomic store (for example,
a database/Redis implementation selected by the project owner) before relying
on per-client limits across instances.
"""

import asyncio
from collections import deque
from collections.abc import Awaitable, Callable
from time import monotonic


class RateLimitExceeded(Exception):
    """Raised when a key has exhausted its configured request window."""

    def __init__(self, retry_after_seconds: int) -> None:
        self.retry_after_seconds = max(1, retry_after_seconds)
        super().__init__("rate limit exceeded")


class RateLimitStore:
    """Storage contract for atomic fixed-window admission decisions."""

    async def consume(
        self, key: str, limit: int, window_seconds: int
    ) -> int | None:
        """Return None when admitted, otherwise integer seconds until retry."""
        raise NotImplementedError


class InMemorySlidingWindowStore(RateLimitStore):
    """Thread-safe bounded-cardinality sliding window for one process."""

    def __init__(
        self,
        max_keys: int = 10_000,
        clock: Callable[[], float] = monotonic,
    ) -> None:
        if max_keys < 1:
            raise ValueError("max_keys must be positive")
        self._max_keys = max_keys
        self._clock = clock
        self._events: dict[str, deque[float]] = {}
        self._lock = asyncio.Lock()

    async def consume(
        self, key: str, limit: int, window_seconds: int
    ) -> int | None:
        if not key or limit < 1 or window_seconds < 1:
            raise ValueError("key, limit and window must be valid")
        now = self._clock()
        cutoff = now - window_seconds
        async with self._lock:
            # Prune expired keys before considering new key allocation.
            expired_keys: list[str] = []
            for existing_key, events in self._events.items():
                while events and events[0] <= cutoff:
                    events.popleft()
                if not events:
                    expired_keys.append(existing_key)
            for existing_key in expired_keys:
                del self._events[existing_key]

            events = self._events.get(key)
            if events is None:
                if len(self._events) >= self._max_keys:
                    # Fail closed rather than allowing unbounded memory growth.
                    return window_seconds
                events = deque()
                self._events[key] = events

            if len(events) >= limit:
                retry_after = max(1, int(events[0] + window_seconds - now + 0.999))
                return retry_after

            events.append(now)
            return None


class RateLimiter:
    """Policy wrapper, allowing the store to be replaced without route changes."""

    def __init__(
        self,
        store: RateLimitStore,
        limit: int,
        window_seconds: int,
    ) -> None:
        if limit < 1 or window_seconds < 1:
            raise ValueError("rate-limit policy must be positive")
        self._store = store
        self._limit = limit
        self._window_seconds = window_seconds

    async def check(self, key: str) -> None:
        retry_after = await self._store.consume(
            key, self._limit, self._window_seconds
        )
        if retry_after is not None:
            raise RateLimitExceeded(retry_after)


rate_limit_store = InMemorySlidingWindowStore()
