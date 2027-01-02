"""ASGI request-body size guard."""

from typing import Any


class RequestBodyLimitMiddleware:
    """Reject request bodies larger than the configured byte limit."""

    def __init__(self, app: Any, max_bytes: int = 65536) -> None:
        self.app = app
        self.max_bytes = max_bytes

    async def __call__(self, scope: dict, receive: Any, send: Any) -> None:
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return

        headers = dict(scope.get("headers", []))
        raw_length = headers.get(b"content-length")
        if raw_length is not None:
            try:
                declared_length = int(raw_length)
            except ValueError:
                await self._reject(send, 400, "invalid_content_length", "Invalid request")
                return
            if declared_length < 0:
                await self._reject(send, 400, "invalid_content_length", "Invalid request")
                return
            if declared_length > self.max_bytes:
                await self._reject(send, 413, "request_too_large", "Request body is too large")
                return

        received = 0

        async def limited_receive() -> dict:
            nonlocal received
            message = await receive()
            if message["type"] == "http.request":
                received += len(message.get("body", b""))
                if received > self.max_bytes:
                    raise _BodyTooLarge
            return message

        try:
            await self.app(scope, limited_receive, send)
        except _BodyTooLarge:
            await self._reject(send, 413, "request_too_large", "Request body is too large")

    async def _reject(self, send: Any, status: int, code: str, message: str) -> None:
        import json

        body = json.dumps({"error": {"code": code, "message": message}}).encode()
        await send({"type": "http.response.start", "status": status, "headers": [(b"content-type", b"application/json"), (b"content-length", str(len(body)).encode())]})
        await send({"type": "http.response.body", "body": body})


class _BodyTooLarge(Exception):
    pass
