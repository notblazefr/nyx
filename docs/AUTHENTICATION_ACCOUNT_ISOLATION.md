# NYX Authentication and Account Isolation — Architecture Baseline

**Owner:** VISHAL (backend)  
**Status:** Backend design proposal — identity/client contract pending coordination  
**Reviewed:** 2026-12-29

This document records backend security requirements and an implementation boundary. It does not select an identity vendor, create a token issuer, or authorize changes to the Android client contract. See [IDENTITY_PROVIDER_OPTIONS.md](IDENTITY_PROVIDER_OPTIONS.md) for the comparison and recommendation prepared for owner review.

## 1. Product and security invariants

- Cloud API access must be tied to an authenticated NYX account; an APK-wide static API key is not user authentication.
- Provider credentials and provider configurations belong to exactly one authenticated account.
- The backend derives account identity from verified authentication context. It never trusts an account ID supplied by a client as proof of ownership.
- A user can only list, read, create, update, disable, or delete their own provider configurations.
- No provider or model is selected by default. Authentication must not implicitly create or select a provider.
- Provider credentials remain backend-only and write-only after submission.
- Authentication failures and cross-account resource probes must not reveal token-validation internals, resource existence, or provider secrets.

## 2. Proposed token boundary — pending agreement

The current backend proposal is a short-lived bearer access token sent in the Authorization header. This is a proposal, not an agreed Android integration contract. GHOST and backend must confirm the identity/login flow, token issuer, audience, account claim mapping, refresh behavior, secure storage, and client error handling before implementation.

Backend verification requirements:
- Verify cryptographic signatures using an explicit algorithm allow-list and trusted issuer key material (for example, issuer JWKS); never accept unsigned tokens or choose an algorithm from untrusted input.
- Validate exact issuer and intended audience.
- Require and validate expiry; validate not-before and issued-at claims with a small documented clock-skew allowance.
- Require a stable subject and map it to a NYX account identity using an agreed claim/mapping policy.
- Validate required scopes/permissions for each operation.
- Reject malformed, expired, revoked where supported, wrong-issuer, wrong-audience, and invalid-signature tokens.
- Cache issuer key material safely, refresh on unknown key IDs, and fail closed if trusted verification material cannot be obtained or validated.
- Never log raw tokens, authorization headers, personal claims, or token payloads.

No issuer, JWKS URL, signing algorithm, account claim name, or identity provider is selected in this design. Those are integration decisions, not safe defaults.

## 3. Backend principal and account ownership

After successful token verification, backend dependencies should produce an immutable authenticated principal containing only the minimum required identity context: trusted issuer, stable issuer subject, resolved NYX account ID, and validated scopes/permissions.

The exact token claim and account-mapping shape remains pending coordination. The principal must be created only by the authentication verifier; request models must not construct or override it.

Every user-owned data operation must receive the authenticated principal/account context from the backend dependency. Database queries must include the owner/account predicate, rather than fetching by resource ID and checking ownership only after retrieval.

For an unknown configuration ID and a configuration owned by another account, return the same not-found response. Do not reveal whether another account's resource exists.

## 4. Route access policy proposal

| Route class | Proposed access |
|---|---|
| Liveness (/health) | Public; reveals only process/service liveness |
| Operational readiness (/ready) | Restrict to infrastructure/operator access or keep response non-sensitive; final deployment policy pending |
| Cloud chat (/chat) | Authenticated account required |
| Provider configuration CRUD | Authenticated account required; account-scoped authorization |
| Provider credential submission | Authenticated account required; write-only secret body over HTTPS |

The existing /api/v1/chat request and response body shapes should remain unchanged if the agreed client contract can carry authentication in the HTTP header. This is a design target, not an assertion that Android integration is agreed.

Missing or invalid authentication should produce a generic 401 response. A valid identity lacking required permission should receive a generic 403 response. Do not return raw verifier exceptions, issuer metadata, key IDs, token contents, or cryptographic failure details.

## 5. Account isolation requirements

- Resolve account ID from verified authentication context only.
- Enforce account ownership in every database read, update, and delete predicate.
- Use unguessable opaque provider-configuration IDs, but never treat ID secrecy as authorization.
- Use transactions for create/update/disable/delete lifecycle operations where multiple records or credential envelopes change together.
- Scope caches and idempotency keys by account ID; never use a global cache key for user-owned data.
- Ensure background jobs carry a server-created account context and re-check ownership at execution time.
- Avoid cross-account timing or error differences where practical.
- Audit security events using opaque IDs and action outcomes; never include credentials, tokens, full prompts, or raw provider errors.

## 6. Token lifecycle and client responsibilities

The identity provider and Android client must jointly define access-token lifetime, refresh-token lifecycle, secure device storage, logout behavior, account switching, revocation after compromise or suspension, clock skew, and offline behavior.

The backend must not assume that an access token can be refreshed by the API itself unless the chosen identity architecture explicitly supports that flow. Long-lived provider API keys are separate secrets and must never be used as user access tokens.

## 7. Required acceptance tests

- Missing bearer token is rejected.
- Malformed, expired, wrong-issuer, wrong-audience, wrong-signature, and unsupported-algorithm tokens are rejected.
- A valid token resolves to the expected server-side account principal.
- Client-supplied account IDs cannot override the authenticated account.
- Account A cannot list, read, update, disable, or delete account B's provider configuration.
- Unknown and cross-account configuration IDs have indistinguishable not-found responses.
- Scope failures return 403 without exposing protected resource details.
- Token/JWKS verifier outages fail closed and return safe errors.
- Logs, traces, metrics, and error bodies contain no raw token or credential.
- Public liveness remains independent of identity-provider or AI-provider availability.
- No default provider/model is created as a side effect of authentication or account creation.

## 8. Decisions required before implementation

1. Identity provider and account-registration/login flow.
2. Token issuer, audience, accepted signing algorithms, and trusted JWKS/key-distribution configuration.
3. Stable account identity claim and mapping rules, including whether one user can belong to multiple NYX accounts.
4. Android token acquisition, secure storage, refresh, logout, and bearer interceptor behavior.
5. Scope/permission model and account lifecycle semantics.
6. Production deployment/network configuration for trusted issuer discovery and key refresh.

No database, identity provider, token library, KMS, or hosting vendor is selected here. Do not implement a production verifier with placeholder issuer/audience values or accept unverified tokens to keep development working.

## 9. Implementation boundary

This document is backend-owned design work only. It does not change Android files, existing shared API schemas, or PR #2. Once GHOST confirms the client/auth boundary, backend implementation can proceed with concrete verifier configuration and tests. Provider CRUD and credential-vault persistence remain blocked on the agreed account identity and production storage/KMS choices.

## Status

**Design documented; authentication is not implemented.** Cloud chat is not production-authenticated, provider configurations are not user-scoped at runtime, and the credential vault remains documentation-only. This document must not be used as evidence that the production authentication release gate has passed.