"""Provider abstraction and OpenAI-compatible chat-completions adapter."""

from dataclasses import dataclass
from typing import Protocol

import httpx

from app.config import Settings


class ProviderUnavailableError(Exception):
    """The configured upstream provider cannot currently serve requests."""


class ProviderResponseError(Exception):
    """The upstream provider returned an invalid or unusable response."""


@dataclass(frozen=True)
class ChatCompletion:
    content: str


class ChatProvider(Protocol):
    provider_name: str
    model: str

    async def complete(self, message: str) -> ChatCompletion:
        """Return one assistant text completion."""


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
    ) -> None:
        self._base_url = base_url.rstrip("/")
        self._api_key = api_key
        self.model = model
        self._timeout_seconds = timeout_seconds
        self._max_output_tokens = max_output_tokens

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
            async with httpx.AsyncClient(timeout=self._timeout_seconds) as client:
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

        return ChatCompletion(content=content.strip())


def build_chat_provider(settings: Settings) -> ChatProvider | None:
    """Build a provider only when all required credentials/config are present."""
    if not settings.ai_base_url or not settings.ai_model or not settings.ai_api_key:
        return None

    if settings.environment.lower() == "production" and not settings.ai_base_url.startswith("https://"):
        return None

    api_key = settings.ai_api_key.get_secret_value()
    if not api_key.strip():
        return None

    return OpenAICompatibleChatProvider(
        base_url=settings.ai_base_url,
        api_key=api_key,
        model=settings.ai_model,
        timeout_seconds=settings.ai_timeout_seconds,
        max_output_tokens=settings.ai_max_output_tokens,
    )
