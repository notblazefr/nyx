# NYX Backend Production Readiness

**Owner:** VISHAL (backend)  
**Status:** Assessment in progress  
**Reviewed:** 2026-12-29

This checklist describes controls required before exposing the NYX cloud chat API to real users. A checked item requires implementation evidence and a test or deployment record.

## Current foundation

- [x] Versioned FastAPI chat, liveness and backend-readiness routes with Pydantic validation.
- [x] Explicit provider adapter registry; no default provider/model, implicit first-provider selection or silent fallback.
- [x] Safe upstream timeout/error mapping; no raw upstream body, credential or stack trace in public errors.
- [x] Request correlation via internally generated ID and `X-Request-ID`.
- [x] Request-size guard (64 KiB) and message character cap.
- [x] Shared bounded HTTPX client, redirects disabled, configured timeout, application-lifetime cleanup.
- [x] Initial endpoint validation rejects non-HTTPS and non-public destinations; connection-time SSRF enforcement is still a production blocker.
- [x] Provider telemetry logs contain request ID, provider/model, duration and validated token counts only.
- [x] Operational logs are newline-delimited JSON with UTC timestamp, severity, logger and event. An explicit allow-list controls serialized metadata; arbitrary `extra` fields are ignored.
- [x] Process-local metrics record HTTP request totals/status classes/latency, provider outcomes/latency and validated token usage with bounded labels.
- [x] Process-local sliding-window rate limiter for the unauthenticated chat endpoint, with bounded key storage, concurrency-safe admission and safe 429/Retry-After responses.
- [x] Baseline HTTP response headers: no-store, nosniff, frame denial, no-referrer and restrictive CSP; HSTS remains an edge/TLS-termination responsibility.

## Locked provider requirement

NYX has **no default AI provider or model**. Users may optionally add a supported provider and explicitly choose a model. OpenAI is optional. Provider credentials must be backend-only, user-scoped, encrypted at rest, never returned after submission, and never logged. No silent provider switching or fallback is permitted. Local/on-device capabilities remain available without a cloud provider.

## Production blockers

- [ ] Authentication, identity and account isolation; agree the issuer/audience/token/account mapping with Android Core.
- [ ] User-scoped provider configuration API and credential-vault runtime.
- [ ] Select production database, KMS and workload identity; implement envelope encryption and lifecycle.
- [ ] Connection-time SSRF egress enforcement/proxy; DNS validation alone is insufficient.
- [ ] Distributed per-account/IP rate limits, quotas and spend controls.
- [ ] Provider-specific model/credential validation and adapter coverage.
- [ ] Centralized log collection with access controls and retention limits.
- [ ] Metrics aggregation, dashboards, alert routing and incident runbooks.
- [ ] Production TLS/edge protections, deployment hardening, rollback and smoke tests.
- [ ] Privacy notice and provider-specific data-processing/retention disclosures.

## HTTP response security headers

Every HTTP response receives `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, and a restrictive `Content-Security-Policy` that disables resource loading and framing. The middleware covers normal API responses, application errors and early request-size rejections. HSTS is deliberately not emitted by the application because TLS termination and public-hostname policy belong to the deployment edge; production ingress must configure HSTS after HTTPS is correctly enforced.

## Rate limiting — current scope

The current in-memory sliding-window store applies a conservative per-direct-peer limit to chat requests (default 30 per 60 seconds). It ignores forwarded client-IP headers and is atomic only within one process. The store is bounded by a maximum key count and fails closed when full. This is a local safety layer, not a distributed quota: multiple workers/replicas do not share counters, and traffic behind a reverse proxy may be grouped under the proxy peer address. Production must select and implement a shared atomic store, define trusted-proxy handling, add authenticated per-account quotas and spend limits, and verify behavior across replicas before relying on it as an abuse or billing control.

## Observability — current scope

The API writes one JSON object per line to stdout. Fields are UTC timestamp, level, logger, event, and only allow-listed request/provider metadata. In-process metrics use fixed, bounded labels only (HTTP method/status class, provider outcome and token type); no user/account ID, request ID, prompt, provider/model name or URL is a metric label. The `/metrics` scrape endpoint is disabled by default and returns 404 unless `NYX_METRICS_ENABLED=true` is explicitly set. When enabled, it must be restricted to trusted monitoring networks at the deployment ingress; it is not an authenticated public endpoint. Metrics are process-local and reset on restart; multi-worker/replica aggregation, dashboards, alerts, central log collection, retention and access policy remain outstanding.

## Release gates

Production remains blocked until authentication/account isolation, provider CRUD and credential encryption, production KMS/database, connection-time SSRF controls, distributed limits/spend controls, monitored deployment, privacy review and rollback procedures are implemented and verified. Do not introduce a default provider/model or silent fallback.


## Container health check

The production Docker image defines a Docker `HEALTHCHECK` against the backend's process-liveness endpoint at `/api/v1/health`. It uses the Python standard library, so no additional runtime package or shell dependency is introduced. The check runs as the existing non-root `nyx` user, with a 3-second request timeout, 30-second interval, 5-second Docker timeout, 10-second start period and three retries. This reports whether the HTTP process is responding; it does not prove that a user's optional AI provider is configured or reachable. The orchestrator must be configured to observe container health and apply its own restart/traffic policy; Docker health status alone does not restart a container.

Backend CI now also starts the built production image, verifies an HTTP 200 response from `/api/v1/health`, and waits for Docker to report the container as healthy. This exercises the packaged runtime and image health check in CI; it is not a deployment or production-environment smoke test.


## Container runtime isolation checks

The backend CI container smoke test additionally asserts that the running image declares the non-root `nyx` user and that development-only `/app/.env` and `/app/tests` paths are absent from the runtime filesystem. These checks validate two image properties at build/test time; they do not replace secret scanning, image vulnerability scanning, or deployment-level policy. The checks are considered verified only when the corresponding Backend CI run succeeds.


## Readiness endpoint container smoke test

The production-container CI smoke test checks both `/api/v1/health` and `/api/v1/ready`. The readiness response must be HTTP 200 and match the expected provider-independent service status payload. This confirms that a backend instance can accept requests without requiring a global/default AI provider; it does not validate authentication, a user's provider configuration, or external infrastructure dependencies.
