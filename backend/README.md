# NYX Backend

Python/FastAPI service for NYX cloud intelligence. This service is separate from the Kotlin Android application.

## Current milestone

Phase 2 chat API v1: non-streaming assistant text responses through a configurable OpenAI-compatible chat-completions provider. Local deterministic commands remain on-device. Conversation history is not persisted; the optional conversation ID is a correlation/session identifier only.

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
- Chat: POST http://127.0.0.1:8000/api/v1/chat
- OpenAPI docs: http://127.0.0.1:8000/docs

## Chat API v1

Request:

```json
{
  "message": "Hello NYX",
  "conversation_id": null
}
```

The message is trimmed and must contain 1–8000 characters. `conversation_id` may be omitted or null; when supplied it must contain 1–128 non-whitespace characters.

Success (HTTP 200):

```json
{
  "conversation_id": "opaque-id",
  "message": {
    "role": "assistant",
    "content": "Hello. How can I help?"
  },
  "provider": "openai-compatible",
  "model": "configured-model",
  "request_id": "opaque-request-id"
}
```

Errors use the shared `{"error":{"code":"...","message":"..."}}` envelope. Validation returns 422. Missing provider configuration, upstream rate limiting, and upstream availability failures return 503. Invalid or malformed upstream responses return 502. Provider response bodies, credentials, and stack traces are not returned.

## Configuration

Settings use the `NYX_` environment-variable prefix. Set these values in the backend environment (or local, uncommitted `.env` file):

- `NYX_AI_BASE_URL`: base URL of an OpenAI-compatible API, e.g. a provider's versioned API root.
- `NYX_AI_API_KEY`: provider credential; never place this in Android or source control.
- `NYX_AI_MODEL`: provider model identifier.
- `NYX_AI_TIMEOUT_SECONDS`: HTTP timeout (default 20 seconds).

If any of the base URL, API key, or model is missing, cloud chat is disabled and the endpoint returns a safe 503 response. `.env.example` contains placeholders only.

## Android integration

Android should call `POST /api/v1/chat` using the request and response schemas above. Use an environment/build-config supplied base URL and HTTPS in production. Never embed provider credentials or shared secrets in the APK. Keep local command handling independent; deterministic local commands must not be sent to this endpoint.

## Architecture notes

- `app/main.py`: application creation and route registration.
- `app/config.py`: cached Pydantic Settings configuration.
- `app/api/routes/`: versioned HTTP routes.
- `app/providers/`: provider abstraction and OpenAI-compatible adapter.
- `app/models/`: shared Pydantic request/response models.
- `app/core/errors.py`: consistent error envelope.
- `tests/`: automated API tests.

No streaming, tool/function calls, image input, attachments, persistent history, authentication, or Android action execution are implemented in this v1 milestone.
