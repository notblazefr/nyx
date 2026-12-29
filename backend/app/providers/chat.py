"""Provider abstractions, adapter registry, and OpenAI-compatible adapter."""

from dataclasses import dataclass
from typing import Callable, Protocol

import httpx

from app.config import Settings
from app.providers.endpoint_security import UnsafeProviderEndpoint, validate_provider_base_url


class ProviderUnavailableError(Exception):
    """The configured upstream provider cannot currently serve requests."""


class ProviderResponseError(Exception):
    """The upstream provider returned an invalid or unusable response."""


class ProviderAdapterNotRegisteredError(Exception):
    """No adapter has been registered for the explicitly requested type."""


@dataclass(frozen=True)
class ChatCompletion:
    content: str
    prompt_tokens: int | None = None
    completion_tokens: int | None = None
    total_tokens: int | None = None


class ChatProvider(Protocol):
    provider_name: str
    model: str

    async def complete(self, message: str) -> ChatCompletion:
        """Return one assistant text completion."""


ProviderFactory = Callable[[Settings], ChatProvider | None]


class ProviderAdapterRegistry:
    """Explicit registry of provider adapter factories; it never chooses a default."""

    def __init__(self) -> None:
        self._factories: dict[str, ProviderFactory] = {}

    def register(self, adapter_type: str, factory: ProviderFactory) -> None:
        """Register one adapter type, rejecting empty names and duplicates."""
        key = adapter_type.strip()
        if not key:
            raise ValueError("adapter_type must not be empty")
        if key in self._factories:
            raise ValueError(f"adapter type already registered: {key}")
        self._factories[key] = factory

    @property
    def registered_types(self) -> tuple[str, ...]:
        """Return registered adapter identifiers in registration order."""
        return tuple(self._factories)

    def create(self, adapter_type: str, settings: Settings) -> ChatProvider | None:
        """Create only the explicitly requested adapter; never fall back."""
        key = adapter_type.strip()
        if not key:
            raise ProviderAdapterNotRegisteredError
        factory = self._factories.get(key)
        if factory is None:
            raise ProviderAdapterNotRegisteredError
        return factory(settings)


class OpenAICompatibleChatProvider:
    """Minimal adapter for APIs implementing OpenAI chat completions."""

    provider_name = "openai-compatible"

    def __init__(
        self,
        *,
        base_url: str,
        api_key: str,
        model: str,
        timeout_seconds: float = 20.0,
        max_output_tokens: int = 512,
        client: httpx.AsyncClient | None = None,
    ) -> None:
        self._base_url = base_url.rstrip("/")
        self._api_key = api_key
        self.model = model
        self._timeout_seconds = timeout_seconds
        self._max_output_tokens = max_output_tokens
        self._client = client

    def set_client(self, client: httpx.AsyncClient) -> None:
        """Attach the application-scoped client used for pooled connections."""
        self._client = client

    async def complete(self, message: str) -> ChatCompletion:
        url = f"{self._base_url}/chat/completions"
        headers = {
            "Authorization": f"Bearer {self._api_key}",
            "Content-Type": "application/json",
        }
        payload = {
            "model": self.model,
            "messages": [{"role": "user", "content": message}],
            "stream": False,
            "max_completion_tokens": self._max_output_tokens,
            "store": False,
        }

        try:
            if self._client is not None:
                response = await self._client.post(url, headers=headers, json=payload, timeout=self._timeout_seconds)
            else:
                async with httpx.AsyncClient(timeout=self._timeout_seconds, follow_redirects=False) as client:
                    response = await client.post(url, headers=headers, json=payload)
        except httpx.HTTPError as exc:
            raise ProviderUnavailableError from exc

        if response.status_code == 429 or response.status_code >= 500:
            raise ProviderUnavailableError
        if response.status_code < 200 or response.status_code >= 300:
            raise ProviderResponseError

        try:
            data = response.json()
            content = data["choices"][0]["message"]["content"]
        except (ValueError, KeyError, IndexError, TypeError):
            raise ProviderResponseError from None

        if not isinstance(content, str) or not content.strip():
            raise ProviderResponseError

        usage = data.get("usage")
        if not isinstance(usage, dict):
            usage = {}

        def token_count(name: str) -> int | None:
            value = usage.get(name)
            return value if isinstance(value, int) and not isinstance(value, bool) and value >= 0 else None

        return ChatCompletion(
            content=content.strip(),
            prompt_tokens=token_count("prompt_tokens"),
            completion_tokens=token_count("completion_tokens"),
            total_tokens=token_count("total_tokens"),
        )


def _build_openai_compatible_provider(settings: Settings) -> ChatProvider | None:
    """Build the explicitly configured OpenAI-compatible adapter."""
    if not settings.ai_base_url or not settings.ai_model or not settings.ai_api_key:
        return None

    try:
        base_url = validate_provider_base_url(
            settings.ai_base_url,
            production=settings.environment.lower() == "production",
        )
    except UnsafeProviderEndpoint:
        return None

    api_key = settings.ai_api_key.get_secret_value()
    if not api_key.strip():
        return None

    return OpenAICompatibleChatProvider(
        base_url=base_url,
        api_key=api_key,
        model=settings.ai_model,
        timeout_seconds=settings.ai_timeout_seconds,
        max_output_tokens=settings.ai_max_output_tokens,
    )


def build_provider_registry() -> ProviderAdapterRegistry:
    """Return the built-in adapter registry without selecting an adapter."""
    registry = ProviderAdapterRegistry()
    registry.register("openai-compatible", _build_openai_compatible_provider)
    return registry


def build_chat_provider(
    settings: Settings,
    registry: ProviderAdapterRegistry | None = None,
    client: httpx.AsyncClient | None = None,
) -> ChatProvider | None:
    """Build only the adapter type explicitly named in settings.

    This environment-backed selector is temporary development/test wiring.
    User-scoped provider selection will be introduced with the authenticated
    provider-configuration contract; no product-wide default is provided here.
    """
    adapter_type = settings.ai_adapter_type
    if not adapter_type:
        return None

    selected_registry = registry or build_provider_registry()
    try:
        provider = selected_registry.create(adapter_type, settings)
    except ProviderAdapterNotRegisteredError:
        return None
    if provider is not None and client is not None and hasattr(provider, "set_client"):
        provider.set_client(client)
    return provider
