"""Non-streaming assistant chat endpoint."""

import logging
from time import perf_counter
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException, Request

from app.config import get_settings
from app.metrics import metrics
from app.models.responses import AssistantMessage, ChatRequest, ChatResponse
from app.providers.chat import (
    ChatProvider,
    ProviderResponseError,
    ProviderUnavailableError,
    build_chat_provider,
)
from app.rate_limit import RateLimiter, RateLimitExceeded, rate_limit_store

router = APIRouter(tags=["chat"])
logger = logging.getLogger("nyx.provider")


def get_chat_provider(request: Request) -> ChatProvider | None:
    """Resolve the configured provider using the app-scoped HTTP client."""
    return build_chat_provider(get_settings(), client=request.app.state.http_client)


def get_rate_limiter() -> RateLimiter:
    """Build the local rate-limit policy from validated settings."""
    settings = get_settings()
    return RateLimiter(
        rate_limit_store,
        settings.rate_limit_requests,
        settings.rate_limit_window_seconds,
    )


@router.post(
    "/chat",
    response_model=ChatResponse,
    summary="Send a message to the NYX cloud assistant",
    responses={
        422: {"description": "Invalid request"},
        429: {"description": "Rate limit exceeded; retry after the indicated delay"},
        502: {"description": "Invalid upstream provider response"},
        503: {"description": "Provider unavailable or not configured"},
    },
)
async def create_chat_completion(
    payload: ChatRequest,
    request: Request,
    provider: ChatProvider | None = Depends(get_chat_provider),
    limiter: RateLimiter = Depends(get_rate_limiter),
) -> ChatResponse:
    """Return one assistant text response; conversation history is not stored."""
    settings = get_settings()
    if settings.rate_limit_enabled:
        # Use the direct ASGI peer only. Forwarded headers are intentionally
        # ignored until a trusted-proxy deployment policy is configured.
        client_host = request.client.host if request.client else "unknown"
        try:
            await limiter.check(client_host)
        except RateLimitExceeded as exc:
            raise HTTPException(
                status_code=429,
                detail={
                    "code": "rate_limit_exceeded",
                    "message": "Too many requests. Please retry later.",
                },
                headers={"Retry-After": str(exc.retry_after_seconds)},
            ) from None

    if provider is None:
        raise HTTPException(
            status_code=503,
            detail={
                "code": "provider_unavailable",
                "message": "The AI service is temporarily unavailable.",
            },
        )

    started = perf_counter()
    try:
        completion = await provider.complete(payload.message)
    except ProviderUnavailableError:
        duration = perf_counter() - started
        metrics.observe_provider_request("unavailable", duration)
        logger.warning(
            "provider_request_failed",
            extra={
                "request_id": request.state.request_id,
                "provider": provider.provider_name,
                "model": provider.model,
                "failure_kind": "unavailable",
                "duration_ms": round(duration * 1000, 2),
            },
        )
        raise HTTPException(
            status_code=503,
            detail={
                "code": "provider_unavailable",
                "message": "The AI service is temporarily unavailable.",
            },
        ) from None
    except ProviderResponseError:
        duration = perf_counter() - started
        metrics.observe_provider_request("invalid_response", duration)
        logger.warning(
            "provider_request_failed",
            extra={
                "request_id": request.state.request_id,
                "provider": provider.provider_name,
                "model": provider.model,
                "failure_kind": "invalid_response",
                "duration_ms": round(duration * 1000, 2),
            },
        )
        raise HTTPException(
            status_code=502,
            detail={
                "code": "provider_error",
                "message": "The AI service returned an invalid response.",
            },
        ) from None

    if not isinstance(completion.content, str) or not completion.content.strip():
        metrics.observe_provider_request("invalid_response", perf_counter() - started)
        raise HTTPException(
            status_code=502,
            detail={
                "code": "provider_error",
                "message": "The AI service returned an invalid response.",
            },
        )

    duration = perf_counter() - started
    metrics.observe_provider_request(
        "success",
        duration,
        completion.prompt_tokens,
        completion.completion_tokens,
        completion.total_tokens,
    )
    logger.info(
        "provider_request_complete",
        extra={
            "request_id": request.state.request_id,
            "provider": provider.provider_name,
            "model": provider.model,
            "duration_ms": round(duration * 1000, 2),
            "prompt_tokens": completion.prompt_tokens,
            "completion_tokens": completion.completion_tokens,
            "total_tokens": completion.total_tokens,
        },
    )

    return ChatResponse(
        conversation_id=payload.conversation_id or str(uuid4()),
        message=AssistantMessage(content=completion.content.strip()),
        provider=provider.provider_name,
        model=provider.model,
        request_id=request.state.request_id,
    )
