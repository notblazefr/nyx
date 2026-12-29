"""Non-streaming assistant chat endpoint."""

from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException, Request

from app.config import get_settings
from app.models.responses import AssistantMessage, ChatRequest, ChatResponse
from app.providers.chat import (
    ChatProvider,
    ProviderResponseError,
    ProviderUnavailableError,
    build_chat_provider,
)

router = APIRouter(tags=["chat"])


def get_chat_provider(request: Request) -> ChatProvider | None:
    """Resolve the configured provider using the app-scoped HTTP client."""
    return build_chat_provider(get_settings(), client=request.app.state.http_client)


@router.post(
    "/chat",
    response_model=ChatResponse,
    summary="Send a message to the NYX cloud assistant",
    responses={
        422: {"description": "Invalid request"},
        502: {"description": "Invalid upstream provider response"},
        503: {"description": "Provider unavailable or not configured"},
    },
)
async def create_chat_completion(
    payload: ChatRequest,
    request: Request,
    provider: ChatProvider | None = Depends(get_chat_provider),
) -> ChatResponse:
    """Return one assistant text response; conversation history is not stored."""
    if provider is None:
        raise HTTPException(
            status_code=503,
            detail={
                "code": "provider_unavailable",
                "message": "The AI service is temporarily unavailable.",
            },
        )

    try:
        completion = await provider.complete(payload.message)
    except ProviderUnavailableError:
        raise HTTPException(
            status_code=503,
            detail={
                "code": "provider_unavailable",
                "message": "The AI service is temporarily unavailable.",
            },
        ) from None
    except ProviderResponseError:
        raise HTTPException(
            status_code=502,
            detail={
                "code": "provider_error",
                "message": "The AI service returned an invalid response.",
            },
        ) from None

    if not isinstance(completion.content, str) or not completion.content.strip():
        raise HTTPException(
            status_code=502,
            detail={
                "code": "provider_error",
                "message": "The AI service returned an invalid response.",
            },
        )

    return ChatResponse(
        conversation_id=payload.conversation_id or str(uuid4()),
        message=AssistantMessage(content=completion.content.strip()),
        provider=provider.provider_name,
        model=provider.model,
        request_id=request.state.request_id,
    )
