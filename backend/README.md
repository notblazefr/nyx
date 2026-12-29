# NYX Backend

Python/FastAPI service for NYX cloud intelligence. This service is separate from the Kotlin Android application.

## Current milestone

Chat API v1: non-streaming assistant text responses through a configurable OpenAI-compatible chat-completions provider. The initial provider recommendation is OpenAI GPT-5.4 mini; see [AI provider decision](../docs/AI_PROVIDER_DECISION.md). Local deterministic commands remain on-device. Conversation history is not persisted; the optional conversation ID is a correlation/session identifier only.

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

- Liveness: http://127.0.0.1:8000/api/v1/health
- Configuration readiness: http://127.0.0.1:8000/api/v1/ready
- Chat: POST http://127.0.0.1:8000/api/v1/chat
- OpenAPI docs: http://127.0.0.1:8000/docs

The liveness endpoint reports that the process is responding. The readiness endpoint checks that provider configuration is present; it does not make a paid upstream request and does not guarantee provider reachability.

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

Errors use the shared `{"error":{"code":"..." ,"message":"..."}}` envelope. Validation returns 422. Missing provider configuration, upstream rate limiting, and upstream availability failures return 503. Invalid or malformed upstream responses return 502. Provider response bodies, credentials, and stack traces are not returned.

## Configuration

Settings use the `NYX_` environment-variable prefix. Set these values in the backend environment (or local, uncommitted `.env` file):

- `NYX_AI_BASE_URL`: provider's versioned API root.
- `NYX_AI_API_KEY`: provider credential; never place this in Android or source control.
- `NYX_AI_MODEL`: provider model identifier.
- `NYX_AI_TIMEOUT_SECONDS`: HTTP timeout (default 20 seconds; maximum 120).
- `NYX_AI_MAX_OUTPUT_TOKENS`: response output cap (default 512; allowed range 64–4096).

The example file contains non-secret OpenAI model defaults but deliberately leaves the API key blank. If the base URL, API key, or model is missing, cloud chat is disabled and the endpoint returns a safe 503 response.

For a production environment, the configured provider URL must use HTTPS. Put the API key in the hosting platform's secret manager; do not commit a populated `.env`.

## Container

Build from the backend directory:

```bash
docker build -t nyx-backend .
docker run --rm -p 8000:8000 --env-file .env nyx-backend
```

The image installs runtime-only dependencies and runs Uvicorn as a non-root user. Keep secrets outside the image and build context.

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

No streaming, tool/function calls, image input, attachments, persistent history, client authentication, or Android action execution are implemented yet. Review [backend production readiness](../docs/BACKEND_PRODUCTION_READINESS.md) before any public launch.
