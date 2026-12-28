# NYX Backend

Python/FastAPI service for NYX cloud intelligence. This service is separate from the Kotlin Android application.

## Current milestone

Phase 1 foundation: FastAPI app, versioned health endpoint, environment-backed settings, shared response models, centralized HTTP/validation error formatting, and a basic test.

Chat request/response schemas are intentionally not finalized yet. They must be agreed with Developer 3 (Android) before implementation.

## Requirements

- Python 3.11+
- pip

## Run locally

From the repository root:

```bash
cd backend
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
uvicorn app.main:app --reload
```

The API is available at:

- Health: http://127.0.0.1:8000/api/v1/health
- OpenAPI docs: http://127.0.0.1:8000/docs

## Run tests

From the `backend/` directory:

```bash
pytest -q
```

## Configuration

Settings use the `NYX_` environment-variable prefix. Copy `.env.example` to `.env` for local development. Never commit real provider credentials or production secrets. No AI provider key is needed for Phase 1.

## Android integration

The Android app should call the backend over HTTPS in production. The versioned base path is `/api/v1`; the only endpoint currently available is `GET /api/v1/health`. Coordinate chat payloads, authentication, timeouts, and error handling with Developer 3 before wiring the Kotlin client.

## Architecture notes

- `app/main.py`: application creation and route registration.
- `app/config.py`: cached Pydantic Settings configuration.
- `app/api/routes/`: versioned HTTP routes.
- `app/models/`: shared Pydantic response models.
- `app/core/errors.py`: consistent error envelope.
- `tests/`: automated API tests.

Rate limiting, authentication, AI provider integration, and conversation storage are later milestones; they are not represented as complete in this foundation PR.
