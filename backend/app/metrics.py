"""Bounded-cardinality, process-local Prometheus metrics for NYX."""

from collections import defaultdict
from threading import Lock

_HTTP_BUCKETS = (0.005, 0.01, 0.025, 0.05, 0.1, 0.25, 0.5, 1.0, 2.5, 5.0, 10.0)
_PROVIDER_BUCKETS = (0.05, 0.1, 0.25, 0.5, 1.0, 2.5, 5.0, 10.0, 20.0, 30.0)
_METHODS = {"GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS"}
_OUTCOMES = {"success", "unavailable", "invalid_response"}


class MetricsRegistry:
    """Thread-safe metrics with fixed labels; never stores request/user content."""

    def __init__(self) -> None:
        self._lock = Lock()
        self.reset()

    def reset(self) -> None:
        """Reset in-memory values; intended for tests and process startup."""
        with getattr(self, "_lock", Lock()):
            self._http_requests: dict[tuple[str, str], int] = defaultdict(int)
            self._http_latency: dict[tuple[str, str], list[float | int]] = {}
            self._provider_requests: dict[str, int] = defaultdict(int)
            self._provider_latency: dict[str, list[float | int]] = {}
            self._tokens: dict[str, int] = defaultdict(int)

    @staticmethod
    def _histogram(buckets: tuple[float, ...]) -> list[float | int]:
        return [0, 0.0, *([0] * (len(buckets) + 1))]

    def observe_http_request(self, method: str, status_code: int, duration_seconds: float) -> None:
        safe_method = method.upper() if method.upper() in _METHODS else "OTHER"
        status_class = f"{max(1, min(5, status_code // 100))}xx"
        key = (safe_method, status_class)
        with self._lock:
            self._http_requests[key] += 1
            values = self._http_latency.setdefault(key, self._histogram(_HTTP_BUCKETS))
            values[0] += 1
            values[1] += max(0.0, duration_seconds)
            for index, bound in enumerate(_HTTP_BUCKETS, start=2):
                if duration_seconds <= bound:
                    values[index] += 1
            values[-1] += 1

    def observe_provider_request(
        self,
        outcome: str,
        duration_seconds: float,
        prompt_tokens: int | None = None,
        completion_tokens: int | None = None,
        total_tokens: int | None = None,
    ) -> None:
        safe_outcome = outcome if outcome in _OUTCOMES else "unavailable"
        with self._lock:
            self._provider_requests[safe_outcome] += 1
            values = self._provider_latency.setdefault(safe_outcome, self._histogram(_PROVIDER_BUCKETS))
            values[0] += 1
            values[1] += max(0.0, duration_seconds)
            for index, bound in enumerate(_PROVIDER_BUCKETS, start=2):
                if duration_seconds <= bound:
                    values[index] += 1
            values[-1] += 1
            for token_type, count in (
                ("prompt", prompt_tokens),
                ("completion", completion_tokens),
                ("total", total_tokens),
            ):
                if isinstance(count, int) and not isinstance(count, bool) and count >= 0:
                    self._tokens[token_type] += count

    def render_prometheus(self) -> str:
        """Render Prometheus text without dynamic path, model, provider or user labels."""
        lines = [
            "# HELP nyx_http_requests_total Completed HTTP requests.",
            "# TYPE nyx_http_requests_total counter",
        ]
        with self._lock:
            http_requests = dict(self._http_requests)
            http_latency = {key: list(value) for key, value in self._http_latency.items()}
            provider_requests = dict(self._provider_requests)
            provider_latency = {key: list(value) for key, value in self._provider_latency.items()}
            tokens = dict(self._tokens)

        for (method, status_class), count in sorted(http_requests.items()):
            lines.append(f'nyx_http_requests_total{{method="{method}",status_class="{status_class}"}} {count}')

        lines.extend([
            "# HELP nyx_http_request_duration_seconds HTTP request latency.",
            "# TYPE nyx_http_request_duration_seconds histogram",
        ])
        for (method, status_class), values in sorted(http_latency.items()):
            for index, bound in enumerate(_HTTP_BUCKETS):
                lines.append(
                    f'nyx_http_request_duration_seconds_bucket{{method="{method}",status_class="{status_class}",le="{bound:g}"}} {values[index + 2]}'
                )
            lines.append(
                f'nyx_http_request_duration_seconds_bucket{{method="{method}",status_class="{status_class}",le="+Inf"}} {values[-1]}'
            )
            lines.append(f'nyx_http_request_duration_seconds_sum{{method="{method}",status_class="{status_class}"}} {values[1]:.9g}')
            lines.append(f'nyx_http_request_duration_seconds_count{{method="{method}",status_class="{status_class}"}} {values[0]}')

        lines.extend([
            "# HELP nyx_provider_requests_total Provider calls by bounded outcome.",
            "# TYPE nyx_provider_requests_total counter",
        ])
        for outcome, count in sorted(provider_requests.items()):
            lines.append(f'nyx_provider_requests_total{{outcome="{outcome}"}} {count}')

        lines.extend([
            "# HELP nyx_provider_request_duration_seconds Provider call latency.",
            "# TYPE nyx_provider_request_duration_seconds histogram",
        ])
        for outcome, values in sorted(provider_latency.items()):
            for index, bound in enumerate(_PROVIDER_BUCKETS):
                lines.append(
                    f'nyx_provider_request_duration_seconds_bucket{{outcome="{outcome}",le="{bound:g}"}} {values[index + 2]}'
                )
            lines.append(
                f'nyx_provider_request_duration_seconds_bucket{{outcome="{outcome}",le="+Inf"}} {values[-1]}'
            )
            lines.append(f'nyx_provider_request_duration_seconds_sum{{outcome="{outcome}"}} {values[1]:.9g}')
            lines.append(f'nyx_provider_request_duration_seconds_count{{outcome="{outcome}"}} {values[0]}')

        lines.extend([
            "# HELP nyx_provider_tokens_total Provider-reported token usage.",
            "# TYPE nyx_provider_tokens_total counter",
        ])
        for token_type, count in sorted(tokens.items()):
            lines.append(f'nyx_provider_tokens_total{{type="{token_type}"}} {count}')
        return "\n".join(lines) + "\n"


metrics = MetricsRegistry()
