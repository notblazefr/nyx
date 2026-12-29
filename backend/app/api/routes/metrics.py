"""Opt-in Prometheus metrics endpoint."""

from fastapi import APIRouter, HTTPException, Response

from app.config import get_settings
from app.metrics import metrics

router = APIRouter(tags=["observability"])


@router.get("/metrics", include_in_schema=False)
async def metrics_endpoint() -> Response:
    """Expose process-local metrics only when explicitly enabled by deployment."""
    if not get_settings().metrics_enabled:
        raise HTTPException(status_code=404, detail="Not found")
    return Response(
        content=metrics.render_prometheus(),
        media_type="text/plain; version=0.0.4; charset=utf-8",
        headers={"Cache-Control": "no-store"},
    )
