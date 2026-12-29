# NYX Backend Production Readiness

**Owner:** VISHAL (backend)  
**Status:** Assessment in progress  
**Reviewed:** 2026-12-29

This checklist describes the controls required before exposing the NYX cloud chat API to real users. A checked item must be supported by implementation evidence and a test or deployment record.

## Current foundation

- [x] FastAPI service separated from the Android application.
- [x] Versioned `/api/v1/chat` and `/api/v1/health` routes.
- [x] Pydantic request/response validation.
- [x] Provider credentials read from backend environment and represented as `SecretStr`.
- [x] Upstream timeout and safe mapping of provider failures.
- [x] No raw provider response body, credential, or stack trace in public error responses.
- [x] Automated API/provider tests and OpenAPI validation in GitHub Actions.
- [x] No provider key or other live secret committed.
- [x] Provider adapter forwards only the request's single `message` field; it has no repository, file, or GitHub access.
- [x] Obvious code-like payloads are rejected before provider invocation (heuristic filter; not a guarantee against every possible code format).

## Production blockers

- [ ] **Client authentication / abuse controls:** define a real user/device identity and short-lived token flow. Never rely on a static secret embedded in the APK. Decide whether auth is delegated to an identity provider or implemented as a backend-issued token.
- [ ] **Rate limiting:** enforce per-account limits and coarse IP-level limits at the edge. Use a shared store (for example Redis) for multi-instance deployments; an in-memory limiter alone is not sufficient.
- [ ] **Spend controls:** cap output tokens, cap request size, configure provider budget alerts/limits, and monitor token usage by request.
- [ ] **Provider configuration validation:** require HTTPS in production, validate the configured provider host, and reject unsafe timeout/model settings at startup.
- [ ] **Connection lifecycle:** reuse an application-scoped HTTP client with explicit connect/read/write/pool timeouts and bounded connection limits.
- [ ] **Observability:** structured logs with request ID, route, status, duration, provider/model, and token usage when available. Never log API keys, authorization headers, or full prompts by default.
- [ ] **Readiness vs liveness:** keep liveness independent of provider availability; expose readiness/configuration state without leaking secrets or making an expensive provider call on every health check.
- [ ] **CORS:** apply an explicit allow-list only if browser clients are supported. Native Android requests do not require CORS.
- [ ] **Transport and edge security:** HTTPS termination, request body limits, security headers where applicable, trusted proxy configuration, and edge DDoS protection.
- [ ] **Deployment:** reproducible container image, non-root runtime, pinned/controlled dependencies, environment-based secrets, and documented rollback.
- [ ] **CI/CD:** build/test container, dependency/security scanning, deployment only from protected reviewed commits, and environment separation.
- [ ] **Privacy:** publish a clear provider/data-processing notice; tell users not to submit source code, secrets, or confidential content; define NYX-side retention before storing conversations; review provider retention terms.
- [ ] **Operational readiness:** uptime/latency/error alerts, budget alerts, backup/restore plan for any future state store, and incident/rotation procedure for compromised keys.

## Release gates

A production launch is blocked until all of the following are true:

1. Authentication and abuse controls are implemented and tested.
2. Provider spend limits and request/output caps are configured.
3. Production secrets are stored outside GitHub source and outside the Android app.
4. HTTPS deployment passes health/readiness checks.
5. CI, dependency scan, and deployment smoke tests pass.
6. Monitoring and alert routing are active.
7. Privacy and rollback documentation are reviewed.
8. Source-code boundary is verified: NYX repository/app files are never included in provider prompts.

## Deliberately out of scope for this first hardening pass

- Persistent chat history and user memory.
- Android action execution through cloud tool calls.
- Streaming responses.
- Multi-provider automatic failover.
- Production provider credentials or production deployment without explicit owner approval.

## Evidence tracking

Add links to the relevant pull request, CI run, staging smoke test, deployment, and monitoring configuration as each gate is completed. Do not mark an item complete based only on documentation.
