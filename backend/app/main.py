"""FastAPI application entry point."""

from contextlib import asynccontextmanager
from typing import AsyncIterator

import httpx
from fastapi import FastAPI

from app.api.routes.chat import router as chat_router
from app.api.routes.health import router as health_router
from app.api.routes.metrics import router as metrics_router
from app.config import get_settings
from app.core.errors import register_error_handlers
from app.logging_config import configure_logging
from app.middleware.request_context import RequestContextMiddleware
from app.middleware.security_headers import SecurityHeadersMiddleware
from app.middleware.request_size import RequestBodyLimitMiddleware

settings = get_settings()
configure_logging(settings.log_level)


@asynccontextmanager
async def lifespan(application: FastAPI) -> AsyncIterator[None]:
    """Own one bounded pooled outbound HTTP client for the application lifetime."""
    limits = httpx.Limits(
        max_connections=settings.http_max_connections,
        max_keepalive_connections=settings.http_max_keepalive_connections,
        keepalive_expiry=settings.http_keepalive_expiry_seconds,
    )
    application.state.http_client = httpx.AsyncClient(
        follow_redirects=False,
        limits=limits,
    )
    try:
        yield
    finally:
        await application.state.http_client.aclose()


app = FastAPI(
    title=settings.app_name,
    version="1.0.0",
    debug=settings.debug,
    description="Cloud intelligence API for the NYX Android assistant.",
    lifespan=lifespan,
)

app.add_middleware(RequestBodyLimitMiddleware, max_bytes=65536)
app.add_middleware(SecurityHeadersMiddleware)
app.add_middleware(RequestContextMiddleware)
register_error_handlers(app)
app.include_router(health_router, prefix=settings.api_v1_prefix)
app.include_router(chat_router, prefix=settings.api_v1_prefix)
app.include_router(metrics_router)


@app.get("/", include_in_schema=False)
async def root() -> dict[str, str]:
    """Return a minimal service identity document."""
    return {"service": "nyx-backend", "docs": "/docs"}
