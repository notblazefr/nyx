"""Centralized HTTP and validation error formatting."""

from fastapi import FastAPI, HTTPException, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse


async def http_exception_handler(
    request: Request, exc: HTTPException
) -> JSONResponse:
    code = "http_error"
    message = str(exc.detail) if isinstance(exc.detail, str) else "Request failed"
    if isinstance(exc.detail, dict):
        candidate_code = exc.detail.get("code")
        candidate_message = exc.detail.get("message")
        if isinstance(candidate_code, str) and isinstance(candidate_message, str):
            code, message = candidate_code, candidate_message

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
