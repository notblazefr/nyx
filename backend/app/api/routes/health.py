"""Liveness and backend process-readiness endpoints."""

from fastapi import APIRouter

from app.models.responses import HealthResponse

router = APIRouter(tags=["health"])


@router.get("/health", response_model=HealthResponse, summary="Liveness check")
async def health_check() -> HealthResponse:
    """Report whether the API process is responding."""
    return HealthResponse(service="nyx-backend", version="1")


@router.get("/ready", summary="Backend readiness check")
async def readiness_check() -> dict[str, str]:
    """Report whether this backend instance is ready to accept requests.

    Readiness is independent of any user's AI provider configuration. NYX has
    no global/default provider; provider availability is evaluated in the
    authenticated user's request context when user-scoped provider storage
    is implemented. Add infrastructure dependency checks here when those
    dependencies are introduced.
    """
    return {
        "status": "ready",
        "service": "nyx-backend",
        "version": "1",
    }
