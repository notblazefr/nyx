"""Tests for the shared API error envelope."""

from fastapi import FastAPI, HTTPException
from fastapi.testclient import TestClient

from app.core.errors import register_error_handlers

error_test_app = FastAPI()
register_error_handlers(error_test_app)


@error_test_app.get("/needs-integer")
async def needs_integer(count: int) -> dict[str, int]:
    return {"count": count}


@error_test_app.get("/missing")
async def missing_resource() -> None:
    raise HTTPException(status_code=404, detail="Resource not found")


client = TestClient(error_test_app)


def test_validation_errors_use_standard_envelope() -> None:
    response = client.get("/needs-integer?count=not-a-number")

    assert response.status_code == 422
    assert response.json() == {
        "error": {
            "code": "validation_error",
            "message": "Request validation failed",
        }
    }


def test_http_errors_use_standard_envelope() -> None:
    response = client.get("/missing")

    assert response.status_code == 404
    assert response.json() == {
        "error": {
            "code": "http_error",
            "message": "Request failed",
        }
    }
    assert "Resource not found" not in response.text
