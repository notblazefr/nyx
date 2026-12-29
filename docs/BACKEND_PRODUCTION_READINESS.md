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

## Observability — current scope

The API writes one JSON object per line to stdout. Fields are UTC timestamp, level, logger, event, and only allow-listed request/provider metadata: request ID, HTTP method/path/status/duration, provider identifier/model, failure category and validated token counts. Prompts, request bodies, authorization headers, credentials, raw provider responses and arbitrary logging extras are not serialized by the formatter. This is a structured logging baseline, not a metrics or monitoring system. Central collection, retention, dashboards, alerts and access policy remain outstanding.

## Release gates

Production remains blocked until authentication/account isolation, provider CRUD and credential encryption, production KMS/database, connection-time SSRF controls, distributed limits/spend controls, monitored deployment, privacy review and rollback procedures are implemented and verified. Do not introduce a default provider/model or silent fallback.
