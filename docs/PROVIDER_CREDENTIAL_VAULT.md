# NYX Provider Credential Vault — Security Design

**Owner:** VISHAL (backend)  
**Status:** Design baseline — implementation blocked on authentication and storage decisions  
**Reviewed:** 2026-12-29

## 1. Product invariants

- NYX has no default provider or model. A user may add a provider and explicitly choose a model.
- Provider credentials are always user-scoped and backend-only.
- Android receives neither provider API keys nor decrypted credentials.
- Provider credentials are never returned by list, detail, update, or status APIs after initial submission.
- Credentials, authorization headers, plaintext request bodies containing secrets, and decrypted values must never be logged, traced, or included in error responses.
- No provider failover or silent switching is permitted.
- No repository, application source, private project documents, environment files, or logs may be forwarded to providers.

## 2. Proposed storage model

Store provider configuration metadata separately from the encrypted credential payload.

**Non-secret metadata**
- opaque configuration ID (unguessable; not a sequential account identifier)
- authenticated owner/account ID
- user-defined display name
- adapter/protocol identifier
- provider base URL (validated; do not place credentials in URL)
- selected model identifier
- encrypted credential envelope reference
- credential version and key version
- status (active, disabled, needs reauthentication)
- created/updated timestamps

**Secret payload**
- provider API key or credential material only
- never stored in plaintext in the database, cache, analytics, crash reports, or logs

Database constraints must enforce ownership and unique IDs. Every read/write query must be scoped by the authenticated account ID, not by a client-supplied owner field.

## 3. Encryption strategy

Use envelope encryption backed by a managed key-management service (KMS) or hardware-backed key service in production. Do not invent or commit a master key in source code, .env.example, Docker images, or the database.

Recommended envelope:
1. Generate a fresh cryptographically secure data-encryption key (DEK) for each credential record or credential update.
2. Encrypt the credential with authenticated encryption (AES-256-GCM or an equivalently reviewed AEAD).
3. Bind ciphertext to its intended context using associated authenticated data (AAD), including account ID, provider configuration ID, adapter type, and credential version.
4. Wrap the DEK with a KMS-managed key-encryption key (KEK); store only ciphertext, nonce, authentication tag (or AEAD combined output), wrapped DEK, and key-version metadata.
5. Decrypt only inside the backend process immediately before an authorized provider call; minimize plaintext lifetime and never return it to the client.

Production must use KMS IAM/workload identity with least privilege. Local development may use a clearly isolated test-only key mechanism, but it must not be accepted in production. No production key or real credential is part of this change.

## 4. Key rotation and compromise

- Support KEK rotation by rewrapping DEKs without exposing plaintext credentials.
- Support credential re-encryption when changing the encryption scheme or DEK policy.
- Record key version and encryption format version for every envelope.
- Have a documented emergency rotation/revocation procedure for suspected KMS or provider-key compromise.
- Provider-key rotation is an explicit user action: add/validate replacement, atomically activate it, then revoke/delete the old value.
- Never silently change the selected provider or model during credential rotation.

## 5. Lifecycle and deletion

- Add: validate metadata and endpoint, encrypt the credential, persist metadata/envelope, and return metadata only.
- Read/list: return safe metadata and status only; never return a credential, ciphertext, wrapped DEK, or secret fingerprint.
- Update: create a new envelope/version atomically; retain the old one only for the minimum rollback window required by policy, then securely delete it.
- Disable: prevent new provider calls while preserving the configuration for user reactivation.
- Delete: remove metadata and encrypted envelope, invalidate caches, and revoke any provider-side credential where supported. Explain that deletion from NYX storage cannot revoke a credential at the provider unless the provider supports revocation.
- Account deletion: delete all provider configurations and envelopes belonging to that account under a documented retention/deletion process.
- Backups must be encrypted and have bounded retention; deletion semantics for backups must be documented.

## 6. Access control and isolation

- Require a verified short-lived user access token before any provider-configuration operation.
- Derive account ID only from verified token claims. Never trust an account ID in the request body or query string as the authorization source.
- Enforce ownership in the database query itself and again in the service layer where appropriate.
- Return a consistent not-found response for IDs owned by another account to avoid resource enumeration.
- Apply per-account rate limits and audit security events without recording secret values.
- Do not let support/admin APIs reveal plaintext credentials. Break-glass access, if ever required, must be separately governed and audited.

## 7. API response policy

Create/list/update/status responses may include:
- configuration ID, display name, adapter type, base URL, model ID, status, timestamps
- safe validation state and a non-sensitive error category

They must not include:
- API key or credential fragments
- encrypted payload, nonce, tag, wrapped DEK, or key material
- authorization headers or raw provider error bodies

Credential submission is write-only. A successful create/update response confirms storage and returns safe metadata only. If users need to replace a credential, they submit a new value; the old value is never revealed.

## 8. Provider validation and network boundary

- Validate endpoint syntax and DNS answers before accepting a custom URL.
- Keep the existing redirect prohibition.
- DNS checks alone do not prevent DNS rebinding or time-of-check/time-of-use attacks. Production must use network egress controls or a vetted outbound proxy that validates and pins the actual destination at connection time and blocks loopback, private, link-local, multicast, reserved, and cloud metadata ranges.
- Restrict outbound ports and protocols; never allow arbitrary schemes.
- Validate provider credentials/models through a bounded backend request only after authentication and endpoint policy checks. Never expose raw upstream errors.

## 9. Decisions still required before implementation

This design intentionally does not choose a database, KMS vendor, identity provider, or deployment platform. Those choices depend on the production hosting and authentication architecture.

Before implementing persistence:
1. Agree the authentication issuer, audience, token claims, and account identity with GHOST.
2. Select the production database and migration strategy.
3. Select managed KMS/secret-management infrastructure and workload identity.
4. Define account deletion and backup-retention policy.
5. Agree provider configuration API contract with Android Core/BLAZE before changing shared request/response schemas.

## 10. Acceptance tests required

- Cross-account read/update/delete attempts cannot access another account's configuration.
- No API response contains plaintext credentials or encrypted envelope internals.
- Logs, traces, metrics, and exception responses contain no secret values.
- Wrong AAD, modified ciphertext, nonce, or tag fails closed.
- Missing/unavailable KMS prevents credential use safely; it never falls back to plaintext.
- Rotation preserves provider/model selection and supports key-version migration.
- Delete and account-deletion flows remove active records and invalidate caches.
- Provider endpoint validation and network egress controls reject private/metadata destinations at connection time.
- No default provider/model is selected when a user has no configuration.

## Release status

This document is a security design baseline, not a completed vault implementation. The credential-vault production gate remains **OPEN** until authentication, persistent storage, managed key management, isolation tests, and operational controls are implemented and verified. No real credentials, production keys, KMS resources, or provider calls are included.
