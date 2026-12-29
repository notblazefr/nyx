"""Allow-listed structured JSON logging for operational metadata only."""

import json
import logging
from datetime import datetime, timezone
from typing import Any

_ALLOWED_EVENTS = {
    "request_complete",
    "provider_request_complete",
    "provider_request_failed",
}
_ALLOWED_FIELDS = (
    "request_id",
    "method",
    "path",
    "status_code",
    "duration_ms",
    "provider",
    "model",
    "failure_kind",
    "prompt_tokens",
    "completion_tokens",
    "total_tokens",
)
_HANDLER_MARKER = "_nyx_json_handler"


class JsonLogFormatter(logging.Formatter):
    """Serialize only known event names and an explicit set of safe fields."""

    def format(self, record: logging.LogRecord) -> str:
        event = record.getMessage()
        payload: dict[str, Any] = {
            "timestamp": datetime.fromtimestamp(
                record.created, tz=timezone.utc
            ).isoformat(timespec="milliseconds").replace("+00:00", "Z"),
            "level": record.levelname.lower(),
            "logger": record.name,
            "event": event if event in _ALLOWED_EVENTS else "log_event",
        }
        for field in _ALLOWED_FIELDS:
            value = getattr(record, field, None)
            if value is not None:
                payload[field] = value
        return json.dumps(
            payload,
            ensure_ascii=False,
            separators=(",", ":"),
            allow_nan=False,
        )


def configure_logging(level: str = "INFO") -> None:
    """Install a single JSON stdout handler without exposing arbitrary extras."""
    root = logging.getLogger()
    normalized_level = getattr(logging, level.upper(), logging.INFO)
    if not isinstance(normalized_level, int):
        normalized_level = logging.INFO
    root.setLevel(normalized_level)

    if any(getattr(handler, _HANDLER_MARKER, False) for handler in root.handlers):
        return

    handler = logging.StreamHandler()
    handler.setFormatter(JsonLogFormatter())
    setattr(handler, _HANDLER_MARKER, True)
    root.addHandler(handler)
