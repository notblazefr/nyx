"""Centralized HTTP and validation error formatting."""

from fastapi import FastAPI, HTTPException, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse


# Only explicitly approved public errors may cross the API boundary.
# Never reflect arbitrary HTTPException details into client responses.
_SAFE_HTTP_ERRORS = {
    (429, "rate_limit_exceeded"): "Too many requests. Please retry later.",
    (502, "provider_error"): "The AI service returned an invalid response.",
    (503, "provider_unavailable"): "The AI service is temporarily unavailable.",
}


async def http_exception_handler(
    request: Request, exc: HTTPException
) -> JSONResponse:
    code = "http_error"
    message = "Request failed"

    if isinstance(exc.detail, dict):
        candidate_code = exc.detail.get("code")
        safe_message = (
            _SAFE_HTTP_ERRORS.get((exc.status_code, candidate_code))
            if isinstance(candidate_code, str)
            else None
        )
        if safe_message is not None:
            code = candidate_code
            message = safe_message

    return JSONResponse(
        status_code=exc.status_code,
        content={"error": {"code": code, "message": message}},
        headers=exc.headers,
    )


async def validation_exception_handler(
    request: Request, exc: RequestValidationError
) -> JSONResponse:
    return JSONResponse(
        status_code=422,
        content={
            "error": {
                "code": "validation_error",
                "message": "Request validation failed",
            }
        },
    )


def register_error_handlers(app: FastAPI) -> None:
    app.add_exception_handler(HTTPException, http_exception_handler)
    app.add_exception_handler(RequestValidationError, validation_exception_handler)
