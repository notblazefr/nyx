"""Liveness and configuration-readiness endpoints."""

from fastapi import APIRouter, HTTPException

from app.config import get_settings
from app.models.responses import HealthResponse
from app.providers.chat import build_chat_provider

router = APIRouter(tags=["health"])


@router.get("/health", response_model=HealthResponse, summary="Liveness check")
async def health_check() -> HealthResponse:
    """Report whether the API process is responding, independent of AI provider."""
    return HealthResponse(service="nyx-backend", version="1")


@router.get("/ready", summary="Configuration readiness check")
async def readiness_check() -> dict[str, str]:
    """Report whether required cloud provider configuration is present.

    This is a local configuration check only; it does not make a paid provider
    request or guarantee that the upstream provider is currently reachable.
    """
    settings = get_settings()
    provider = build_chat_provider(settings)
    if provider is None:
        raise HTTPException(
            status_code=503,
            detail={
                "code": "provider_unavailable",
                "message": "The AI service is not configured.",
            },
        )

    return {
        "status": "ready",
        "provider": provider.provider_name,
        "model": provider.model,
    }
