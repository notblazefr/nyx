"""Environment-backed application settings."""

from functools import lru_cache

from pydantic import Field, SecretStr, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    app_name: str = "NYX Backend"
    environment: str = "development"
    debug: bool = False
    log_level: str = "INFO"
    metrics_enabled: bool = False
    rate_limit_enabled: bool = True
    rate_limit_requests: int = Field(default=30, ge=1, le=10000)
    rate_limit_window_seconds: int = Field(default=60, ge=1, le=86400)
    rate_limit_max_keys: int = Field(default=10000, ge=100, le=1000000)
    api_v1_prefix: str = "/api/v1"
    cors_origins: list[str] = Field(default_factory=list)

    # Temporary development/test selector. No adapter is selected by default.
    ai_adapter_type: str | None = None
    ai_base_url: str | None = None
    ai_api_key: SecretStr | None = None
    ai_model: str | None = None
    ai_timeout_seconds: float = Field(default=20.0, gt=0, le=120)
    ai_max_output_tokens: int = Field(default=512, ge=64, le=4096)

    # Bound outbound connection reuse and concurrency at the process level.
    http_max_connections: int = Field(default=100, ge=1, le=1000)
    http_max_keepalive_connections: int = Field(default=20, ge=1, le=500)
    http_keepalive_expiry_seconds: float = Field(default=30.0, gt=0, le=300)

    @model_validator(mode="after")
    def validate_connection_pool(self) -> "Settings":
        if self.http_max_keepalive_connections > self.http_max_connections:
            raise ValueError(
                "http_max_keepalive_connections cannot exceed http_max_connections"
            )
        return self

    model_config = SettingsConfigDict(
        env_prefix="NYX_",
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )


@lru_cache(maxsize=1)
def get_settings() -> Settings:
    """Return cached settings loaded from environment variables."""
    return Settings()
