# NYX AI Provider Architecture Decision

**Status:** PRODUCT DECISION LOCKED — user-configured providers only
**Decision owner:** VISHAL (backend)
**Decision date:** 2026-12-29

## Decision

NYX has **no default AI provider and no default cloud model**. NYX must not silently select OpenAI, Gemini, Anthropic, or any other provider.

A user may optionally add and configure an AI provider and choose a model offered by that provider. OpenAI is one optional choice, not the primary or preselected provider. Other providers and models must be supported through provider adapters.

If a user has not configured a provider, local/on-device NYX capabilities continue to work. A cloud-AI action must explain that provider setup is required and guide the user to add one; it must not silently fall back to a provider.

## User-facing provider configuration

The intended settings experience allows a user to:
- Add a provider connection.
- Choose a supported provider/integration type.
- Enter a provider display name where useful, API base URL for custom compatible endpoints, model identifier, and API key/credential.
- Validate the configuration without exposing the credential.
- Select, edit, disable, or delete a configured provider.
- Choose which configured provider/model is used for cloud chat.

Provider and model catalogs may be offered as convenience, but they must not force a default selection. Custom OpenAI-compatible endpoints should be supported, with explicit adapters for providers whose API protocol differs.

## Security and privacy requirements

- Provider credentials are user-scoped secrets. They must be encrypted at rest using a managed encryption/key-management mechanism, never stored in plaintext, never returned to clients after initial submission, and never logged.
- Never embed provider keys in the Android APK, public source code, client-visible configuration, CI logs, or issue/PR comments.
- Provider configuration and requests must be isolated by authenticated user/account. One user must never be able to read, update, use, or delete another user's provider credentials.
- Validate provider URLs and enforce outbound-network protections (HTTPS in production, block loopback/private/link-local/metadata destinations, defend against DNS rebinding and redirects) to prevent SSRF.
- Never attach NYX repository source code, Android/backend source files, build files, secrets, environment files, logs, or private project documents to provider prompts.
- The provider adapter should receive only the user-approved chat message and the selected provider configuration needed to make that request. No GitHub/repository/file access or conversation-history retrieval is permitted.
- Users must be warned not to paste source code, passwords, API keys, or confidential content into chat. A heuristic code filter is not a perfect detector.
- Provider data handling differs by provider. Show the selected provider in the UI and publish a clear provider-specific data-processing notice. Do not promise zero processing or zero retention without evidence.
- Do not enable persistent chat history or memory in the initial pilot unless separately approved and privacy-reviewed.

## Backend adapter registry — Phase 1

The backend now has a common `ChatProvider` protocol and an explicit `ProviderAdapterRegistry`. Adapter factories are registered under a named adapter type and instantiated only when that exact type is requested. The registry rejects duplicate/empty registrations and raises a controlled internal not-registered condition for unknown types. It never selects a first/only registered adapter as a default and never falls back to another adapter.

The current built-in registry registers only the `openai-compatible` protocol adapter. This is a protocol implementation, not a default provider or a claim that all providers using the same protocol behave identically. Dedicated adapters are required for different provider protocols.

The `NYX_AI_ADAPTER_TYPE` environment setting is temporary development/test wiring only. It must be explicitly set to `openai-compatible`; an absent or unknown value leaves cloud chat unavailable. This environment setting is not the final multi-user provider-selection mechanism.

## Architecture implications

- The existing deployment-wide `NYX_AI_BASE_URL`, `NYX_AI_API_KEY`, and `NYX_AI_MODEL` configuration is only a temporary development/test adapter configuration. It is **not** the product provider-selection model and must not be treated as a default provider.
- Production provider selection must be driven by an authenticated user's saved provider configuration, not a single global environment variable.
- The chat request must identify the selected provider configuration through a safe, user-scoped identifier or an agreed selection mechanism. The server must resolve ownership and credentials; the client must never send a trusted provider secret.
- The existing Android/backend chat contract must not be changed unilaterally. Coordinate the provider-selection and account/authentication contract with GHOST before implementation.
- No provider is selected until the user adds one.

## Production prerequisites

1. Agree an authentication and account-identity contract with Android Core.
2. Design user-scoped provider configuration APIs and persistence.
3. Select managed encryption/key-management for provider credentials and define rotation/deletion.
4. Implement provider adapters and model capability validation.
5. Implement SSRF-safe URL validation and outbound network policy for custom endpoints.
6. Add per-user rate limits, spend controls, quotas, and abuse protections.
7. Add tests proving cross-account isolation and that credentials never appear in API responses/logs.
8. Publish provider-specific privacy and retention disclosures.
9. Run staging tests with user-supplied credentials only after explicit approval; no production provider key or paid live request is authorized by this decision.

## Explicit non-decisions

- No default provider or model.
- No automatic provider selection or silent fallback.
- No provider key has been created, committed, or deployed.
- No live provider request, billing activation, or production deployment is authorized.
- No Android API contract change is included in this decision.
