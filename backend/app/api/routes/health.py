"""Health-check endpoint."""

from fastapi import APIRouter

from app.models.responses import HealthResponse

router = APIRouter(tags=["health"])


@router.get("/health", response_model=HealthResponse, summary="Health check")
async def health_check() -> HealthResponse:
    """Report whether the API process is responding."""
    return HealthResponse(service="nyx-backend", version="1")
