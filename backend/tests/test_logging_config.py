"""Tests for allow-listed JSON logging."""

import json
import logging

from app.logging_config import JsonLogFormatter


def _record(message: str) -> logging.LogRecord:
    return logging.LogRecord(
        name="nyx.provider",
        level=logging.INFO,
        pathname=__file__,
        lineno=10,
        msg=message,
        args=(),
        exc_info=None,
    )


def test_json_formatter_emits_safe_allowlisted_metadata() -> None:
    record = _record("provider_request_complete")
    record.request_id = "req-123"
    record.provider = "custom-compatible"
    record.model = "model-a"
    record.duration_ms = 12.5
    record.total_tokens = 21
    record.prompt = "PRIVATE PROMPT MUST NOT APPEAR"
    record.api_key = "PRIVATE KEY MUST NOT APPEAR"

    payload = json.loads(JsonLogFormatter().format(record))

    assert payload["event"] == "provider_request_complete"
    assert payload["logger"] == "nyx.provider"
    assert payload["request_id"] == "req-123"
    assert payload["provider"] == "custom-compatible"
    assert payload["model"] == "model-a"
    assert payload["duration_ms"] == 12.5
    assert payload["total_tokens"] == 21
    assert "prompt" not in payload
    assert "api_key" not in payload
    assert "PRIVATE" not in json.dumps(payload)


def test_json_formatter_masks_unrecognized_event_messages() -> None:
    record = _record("private prompt content must never be emitted")

    payload = json.loads(JsonLogFormatter().format(record))

    assert payload["event"] == "log_event"
    assert "private prompt content" not in json.dumps(payload)


def test_json_formatter_omits_missing_optional_fields() -> None:
    payload = json.loads(JsonLogFormatter().format(_record("request_complete")))

    assert payload["event"] == "request_complete"
    assert "request_id" not in payload
    assert "provider" not in payload
