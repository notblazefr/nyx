"""Shared request and response models for the NYX API."""

import re
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator


_CODE_PATTERNS = (
    re.compile(r"```"),  # fenced code blocks
    re.compile(r"(?m)^\s*(?:def|class|async\s+def|import|from)\s+[\w.*]+"),
    re.compile(r"(?m)^\s*(?:const|let|var|function)\s+\w+"),
    re.compile(r"(?m)^\s*#include\s*[<\"]"),
    re.compile(r"=>|\bconsole\.log\s*\(|\bprint\s*\("),
    re.compile(r"(?m)^\s*<\?php|<script\b"),
)


class HealthResponse(BaseModel):
    status: Literal["ok"] = "ok"
    service: str
    version: str


class ChatRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    message: str = Field(min_length=1, max_length=8000)
    conversation_id: str | None = Field(default=None, min_length=1, max_length=128)

    @field_validator("message")
    @classmethod
    def message_must_not_be_blank(cls, value: str) -> str:
        if not value:
            raise ValueError("message must not be blank")
        if any(pattern.search(value) for pattern in _CODE_PATTERNS):
            raise ValueError("source code and code blocks are not accepted")
        return value

    @field_validator("conversation_id")
    @classmethod
    def conversation_id_must_not_be_blank(
        cls, value: str | None
    ) -> str | None:
        if value is not None and not value:
            raise ValueError("conversation_id must not be blank")
        return value


class AssistantMessage(BaseModel):
    role: Literal["assistant"] = "assistant"
    content: str


class ChatResponse(BaseModel):
    conversation_id: str
    message: AssistantMessage
    provider: str
    model: str
    request_id: str


class ErrorDetail(BaseModel):
    code: str
    message: str


class ErrorResponse(BaseModel):
    error: ErrorDetail
