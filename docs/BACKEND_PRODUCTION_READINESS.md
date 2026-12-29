# NYX Backend Production Readiness

**Owner:** VISHAL (backend)  
**Status:** Assessment in progress  
**Reviewed:** 2026-12-29

This checklist describes the controls required before exposing the NYX cloud chat API to real users. A checked item must be supported by implementation evidence and a test or deployment record.

## Current foundation

- [x] FastAPI service separated from the Android application.
- [x] Versioned `/api/v1/chat` and `/api/v1/health` routes.
- [x] Pydantic request/response validation.
- [x] Provider protocol and explicit adapter registry exist; adapter creation requires an exact configured adapter type, with no default or fallback.
- [x] OpenAI-compatible adapter remains one optional protocol adapter; other protocols require dedicated implementations.
- [x] Upstream timeout and safe mapping of provider failures.
- [x] No raw provider response body, credential, or stack trace in public error responses.
- [x] Automated API/provider tests and OpenAPI validation in GitHub Actions.
- [x] No provider key or other live secret committed.
- [x] Provider adapter has no repository, file, or GitHub access.
- [x] Obvious code-like payloads are rejected before provider invocation (heuristic filter; not a guarantee against every possible code format).
- [x] Provider endpoint URL validation rejects non-HTTPS URLs, credentials in URLs, query/fragment components, non-standard ports, local hostnames, IP literals and DNS answers in non-public ranges; HTTP redirects are disabled.
- [x] Every HTTP request receives an internally generated correlation ID returned as `X-Request-ID`; request metadata logging excludes prompts, headers and credentials.
- [x] Outbound HTTP connections use a shared application-lifetime client with configurable maximum connections, keep-alive connections and expiry; the client closes during application shutdown.

## Locked product requirement — user-configured providers only

- NYX has **no default AI provider and no default model**.
- Users may optionally add OpenAI or another supported provider, then choose a model.
- Custom provider configuration must be user-scoped and authenticated.
- No provider is silently selected when a user has not configured one. Cloud AI requests should return a safe setup-required response while local capabilities remain available.
- Provider credentials must be encrypted at rest, isolated by account, and never returned after submission or written to logs.
- Custom provider URLs require strict SSRF protections and outbound-network restrictions.
- OpenAI-compatible APIs can share an adapter; providers with different protocols need dedicated adapters.
- Provider selection must be visible to the user; no silent fallback or hidden provider switching.

## Production blockers

- [ ] **Authentication / account identity:** agree a real user identity and short-lived token flow with Android Core. Never rely on a static secret embedded in the APK.
- [ ] **Provider configuration API:** design authenticated add/list/update/disable/delete operations for user-owned provider configurations. Do not expose stored credentials on read.
- [x] **Credential vault security design:** documented envelope encryption, authenticated encryption/AAD, KMS-managed wrapping keys, account isolation, write-only credential handling, rotation, deletion, and acceptance tests in docs/PROVIDER_CREDENTIAL_VAULT.md. **Implementation and production key management remain incomplete.**
- [ ] **Provider adapters and model selection:** extend the explicit registry with tested adapters for selected provider protocols, then support user-selected models without any default.
- [ ] **Custom endpoint security (partially implemented):** application validation rejects local/private/link-local/metadata destinations and mixed public/private DNS answers, and redirects are disabled. This is not yet a complete SSRF control: DNS can change between validation and connection. Before accepting arbitrary user-supplied endpoints in production, enforce network-layer egress restrictions or a vetted outbound proxy that resolves and pins destinations, blocks all non-public ranges, revalidates redirect targets, and restricts ports. Keep this release gate unchecked until that control is deployed and tested.
- [ ] **Rate limiting:** enforce per-account limits and coarse IP-level limits at the edge. Use a shared store (for example Redis) for multi-instance deployments; an in-memory limiter alone is not sufficient.
- [x] **Request-size cap:** reject HTTP request bodies over 64 KiB and enforce the chat message character cap. This does not replace edge-level limits.
- [ ] **Spend controls:** cap output tokens and request size; implement per-user quotas and provider-specific spend visibility/limits where available.
- [ ] **Provider configuration validation:** validate credentials and model availability safely without leaking provider errors or secrets.
- [x] **Connection lifecycle (bounded baseline):** the FastAPI lifespan owns one pooled HTTPX client, provider requests reuse it, redirects remain disabled, and each upstream request applies the configured timeout. Pool limits are configurable (default 100 total connections, 20 keep-alive connections, 30-second keep-alive expiry) and validated at startup. Tune against deployment load and worker count before launch.
- [ ] **Observability (partially implemented):** request IDs, method, path, status and duration are logged without request content; the `X-Request-ID` response header supports correlation. Provider success/failure events now include provider/model, duration and validated token-usage counts when the upstream supplies them; malformed usage metadata is ignored. These are metadata logs, not aggregated metrics. Structured JSON log formatting, metrics aggregation, dashboards and alerts remain outstanding. Never log API keys, authorization headers, or full prompts by default.
- [x] **Readiness vs liveness (basic process check):** `/health` reports process liveness and `/ready` reports backend-instance readiness independently of any user's AI provider. NYX has no global/default provider. Add database/KMS/identity dependency checks to readiness only when those production dependencies are introduced; provider availability is evaluated in the authenticated user's request context.
- [ ] **CORS:** apply an explicit allow-list only if browser clients are supported. Native Android requests do not require CORS.
- [ ] **Transport and edge security:** HTTPS termination, security headers where applicable, trusted proxy configuration, and edge DDoS protection. The API currently rejects request bodies over 64 KiB in ASGI middleware; edge-level limits remain required.
- [ ] **Deployment:** reproducible container image, non-root runtime, pinned/controlled dependencies, environment-based infrastructure secrets, and documented rollback.
- [ ] **CI/CD:** build/test container, dependency/security scanning, deployment only from protected reviewed commits, and environment separation.
- [ ] **Privacy:** publish provider-specific data-processing notices; tell users not to submit source code, secrets, or confidential content; define NYX-side retention before storing conversations.
- [ ] **Operational readiness:** uptime/latency/error alerts, budget/usage alerts, backup/restore plan for any future state store, and incident/credential-rotation procedure.

## Provider endpoint validation — current scope

The current validator runs when the temporary environment-backed adapter is constructed. It requires HTTPS, rejects URL userinfo/query/fragment and non-standard ports, rejects local/special-use hostnames and any DNS response containing a non-global address, and normalizes the base URL. HTTPX redirect following is explicitly disabled. DNS validation alone cannot eliminate rebinding/time-of-check-to-use risk because the HTTP client performs its own connection lookup. Do not treat this change as production approval for arbitrary custom endpoints; network egress enforcement remains mandatory.

## Readiness endpoint semantics

`/api/v1/health` is a liveness endpoint. `/api/v1/ready` is a backend-instance readiness endpoint and must not depend on a globally configured AI provider, because provider configuration is user-scoped and NYX has no default provider/model. The current readiness response confirms only that this API instance is ready to accept requests; it does not claim that a particular user's provider is configured or reachable. Add checks for mandatory shared infrastructure (such as database, identity verification, or KMS) only when those dependencies are selected and implemented.

## Credential vault design status

The security design baseline is documented in [PROVIDER_CREDENTIAL_VAULT.md](PROVIDER_CREDENTIAL_VAULT.md). This is documentation only: no database schema, credential persistence, encryption implementation, KMS integration, authentication, or user-scoped API has been implemented. The production release gate remains blocked until those components and isolation tests are deployed and verified.

## Release gates

A production launch is blocked until all of the following are true:

1. Authentication and account isolation are implemented and tested.
2. Provider configuration CRUD, credential encryption, and user-scoped selection are implemented and tested.
3. No default provider/model or silent provider fallback exists.
4. Custom endpoint SSRF protections and provider adapter tests pass.
5. Per-user rate limits, request/output caps, and spend controls are configured.
6. Production secrets are stored outside GitHub source and outside the Android app.
7. HTTPS deployment passes health/readiness checks.
8. CI, dependency scan, and deployment smoke tests pass.
9. Monitoring and alert routing are active.
10. Privacy and rollback documentation are reviewed.
11. Source-code boundary is verified: NYX repository/app files are never included in provider prompts.

## Deliberately out of scope for this first hardening pass

- Persistent chat history and user memory.
- Android action execution through cloud tool calls.
- Streaming responses.
- Automatic provider failover or silent provider switching.
- Production provider credentials or production deployment without explicit owner approval.

## Evidence tracking

Add links to the relevant pull request, CI run, staging smoke test, deployment, and monitoring configuration as each gate is completed. Do not mark an item complete based only on documentation.
