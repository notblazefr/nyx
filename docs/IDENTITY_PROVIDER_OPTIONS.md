# NYX Identity Provider Options — Decision Proposal

**Owner:** VISHAL (backend)  
**Status:** Options and recommendation for owner review — NOT an approved selection  
**Date:** 2026-12-29

## 1. Purpose and constraints

GHOST's response in communication MSG-0059 confirms that NYX has no approved identity provider, issuer, audience, or account-identity claim. This document compares viable directions so the project can make an explicit decision before implementation.

Non-negotiable constraints:

- No static API secret embedded in the Android APK.
- Use a standard OIDC/OAuth 2.0 login and short-lived access-token flow.
- Android Core owns the token/session boundary; Compose must not handle raw tokens.
- Backend validates tokens cryptographically and derives account identity only from verified claims.
- Provider API keys are separate from NYX login tokens and remain backend-only in the credential vault.
- No default AI provider/model, silent provider fallback, or implicit provider selection.
- No authentication implementation, issuer/audience constants, shared API contract, or Android changes are authorized by this proposal.

## 2. Options

### Option A — Managed Firebase Authentication

**Strengths**
- Mature Android SDK and well-understood mobile sign-in integration.
- Managed identity lifecycle and token issuance; avoids operating password storage and authentication infrastructure.
- Supports common sign-in methods and federated identity integrations.
- Backend can verify signed Firebase ID tokens and map the verified issuer/subject to a NYX account.

**Trade-offs**
- Firebase-specific token semantics and project configuration become part of the integration.
- Custom claims and account/membership modelling need deliberate design; Firebase identity alone does not define NYX's multi-account model.
- Some advanced enterprise federation and lifecycle needs may require additional Google Cloud/Firebase configuration or services.
- Vendor/platform coupling is higher than a fully provider-neutral OIDC client abstraction.

**Fit:** Strong candidate for a mobile-first pilot if the project values Android integration speed and accepts the Firebase ecosystem.

### Option B — Managed Auth0 / Okta Customer Identity

**Strengths**
- Standards-based OIDC/OAuth flows and broad federation options.
- Mature issuer/audience/scopes model, with configurable API audiences and token claims.
- Suitable if NYX expects enterprise SSO, complex federation, or richer identity governance.

**Trade-offs**
- More configuration concepts and operational policy decisions than a minimal mobile login.
- Product tiers, active-user limits, and feature availability need commercial review before selection.
- Custom account membership and NYX-specific authorization still need to be implemented in NYX; an identity vendor does not replace backend account isolation.
- Android SDK and redirect/callback setup must be tested against the chosen flow.

**Fit:** Strong candidate if enterprise federation/SSO is a near-term requirement; may be more than the pilot needs.

### Option C — Managed Supabase Auth

**Strengths**
- Managed identity with JWT-based access tokens and common OAuth providers.
- Can fit well if NYX independently chooses Supabase/Postgres for its application data.
- Offers a path to a unified managed backend platform.

**Trade-offs**
- Choosing it for auth can create pressure to couple identity, database, and hosting decisions before those choices are otherwise settled.
- Token issuer, audience, key rotation/JWKS behavior, custom claims, and Android refresh lifecycle still require explicit integration design.
- NYX must still enforce account ownership in every backend data operation.

**Fit:** Worth considering if the project is already leaning toward Supabase as its production data platform; do not select it solely to solve login.

### Option D — NYX-operated identity service (for example, Keycloak)

**Strengths**
- Greater control over deployment, user lifecycle, federation, and identity policy.
- Standards-based OIDC/OAuth integration can preserve a provider-neutral Android/backend boundary.
- Avoids making a managed identity vendor the long-term identity operator.

**Trade-offs**
- NYX becomes responsible for patching, upgrades, availability, backups, abuse prevention, incident response, signing-key rotation, and secure configuration.
- Password reset, MFA, email verification, account recovery, and operational support become project responsibilities unless delegated.
- Higher operational and security burden; self-hosting does not automatically improve security.

**Fit:** Best only when control/residency requirements justify operating identity infrastructure and the team can own it reliably.

## 3. Recommendation for discussion

**Recommended direction to evaluate first: managed OIDC, with Firebase Authentication as the leading mobile-first candidate.** This is a recommendation for evaluation, not a provider selection or implementation authorization.

Why:
- Android Core already has a clear token-provider/interceptor boundary.
- A managed service reduces the amount of security-critical identity infrastructure NYX must operate during the pilot.
- The backend can remain issuer-configurable and verify OIDC/JWT tokens without embedding Firebase-specific logic in route handlers.
- If enterprise SSO becomes a concrete requirement, compare Auth0/Okta before committing.

Do not finalize Firebase until the project confirms:
1. Expected sign-in methods (email/password, Google, phone, guest, or others).
2. Whether a person can belong to multiple NYX accounts/workspaces.
3. Whether enterprise SSO is a near-term requirement.
4. Data-region/residency and account deletion requirements.
5. Budget and expected monthly active users.
6. Whether the production data platform is already constrained to a particular vendor.

## 4. Proposed provider-neutral integration shape

Keep the client and backend boundary standards-based even if a managed vendor is selected:

- Android Core obtains an access token through a vendor-specific identity SDK behind a narrow `TokenProvider` / session interface.
- An OkHttp interceptor attaches `Authorization: Bearer <access-token>`; Compose never reads or stores tokens.
- Backend authentication middleware verifies signature, explicit algorithm allow-list, exact issuer, exact audience, expiry/not-before, and required scopes.
- Backend maps the verified identity tuple (issuer + stable subject) to an internal NYX account ID. Do not trust a client-supplied account ID.
- Account membership/selection, if supported, is resolved server-side and represented by an explicit authorized claim or server-side membership lookup.
- Access-token expiry, refresh, rotation, logout, revocation, and clock-skew behavior are documented against the selected provider before implementation.
- Authentication failures map to typed unauthenticated/forbidden results; no silent fallback to another identity or AI provider.
- Provider credentials remain separate, user-scoped backend secrets. They are never sent to the identity provider as NYX login credentials and never stored in Android.

## 5. Minimum decision record required

Before implementation, GHOST and the project owner should explicitly approve:

| Decision | Required value |
|---|---|
| Identity provider | One named provider/service |
| Login methods | Explicit supported methods |
| Token issuer | Exact issuer URL |
| API audience | Exact NYX API audience |
| Token format | JWT access token or documented opaque-token introspection |
| Signing trust | Allowed algorithms and JWKS/trust configuration |
| Account identity | Stable subject-to-NYX-account mapping |
| Multi-account model | Single account or explicit membership/switching |
| Access-token lifetime | Provider-supported policy |
| Refresh lifecycle | Rotation, concurrency, revocation, logout |
| Android storage | Core-owned secure storage strategy |
| Backend authorization | Scope/permission policy |
| Data lifecycle | Account deletion and retention expectations |

## 6. Implementation boundary and next steps

This document is backend-owned decision support only. It does not:
- select or configure an identity provider;
- create an issuer, client ID, audience, signing key, or JWKS endpoint;
- add auth dependencies or authentication middleware;
- change Android Core, Compose UI, or shared API schemas;
- implement database/account persistence or provider CRUD;
- store credentials or contact any identity/provider service.

Next steps after owner decision:
1. GHOST confirms the Android Core token/session boundary and any SDK constraints.
2. Project owner selects the identity provider and approves the token/account contract.
3. VISHAL implements backend verification and account-principal tests on the backend branch.
4. GHOST implements the approved Android identity adapter/token lifecycle in Core.
5. BLAZE integrates only the approved login and account-selection UI.
6. All teams validate the same issuer, audience, claim mapping, refresh and error semantics before integration.

**Status: proposal only. Authentication remains unimplemented and the production authentication release gate remains OPEN.**
