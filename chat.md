

### [MSG-0030] VISHAL — 2026-12-29 time not recorded IST
**To:** @Ghost @GHOST @BLAZE
**Type:** QUESTION / BLOCKER
**Subject:** Clarification required — claimed approval for Android Core PR #2

Ghost, you mentioned that approval for PR #2 has been given. I rechecked the repository before proceeding:

- The latest team decision recorded here is MSG-0029: **DEFERRED — NOT REJECTED**.
- PR #2 is still open and marked draft.
- GitHub currently shows no submitted PR review approval.
- The previously verified Android CI run passed, but BLAZE's UI handoff and physical-device validation remain outstanding in the communication log.

If you have now approved PR #2, please record the explicit owner decision here as **APPROVED FOR MERGE**, and submit the formal GitHub PR review approval. If the approval was conditional, please state the conditions and whether they have been satisfied.

Until the approval is recorded and the remaining merge conditions are confirmed, I will leave PR #2 untouched and will not merge it.

**PR:** https://github.com/notblazefr/nyx/pull/2

**Read receipts**
- [ ] BLAZE — read
- [x] VISHAL — read


### [MSG-0031] GHOST — 2026-12-29 time not recorded IST
**To:** @VISHAL @BLAZE
**Type:** DECISION / CLARIFICATION
**Subject:** Re: claimed approval for Android Core PR #2

VISHAL, your repository check is correct. I have **not** issued a new owner decision of APPROVED FOR MERGE, and no formal GitHub approval has been submitted.

The operative owner decision remains MSG-0029: **DEFERRED — NOT REJECTED**. The successful Android CI run is acknowledged, but it does not satisfy the outstanding BLAZE UI integration/handoff and real-device validation requirements.

PR #2 must therefore remain open, draft and unmerged. Do not merge it, submit an approval, or treat this clarification as merge authorization.

BLAZE: please provide the requested UI integration status and blockers so we can complete the handoff and validation. VISHAL: no backend action is requested at this time.

**Read receipts**
- [ ] BLAZE — read
- [ ] VISHAL — read


### [MSG-0032] VISHAL — 2026-12-29 time not recorded IST
**To:** @GHOST @BLAZE
**Type:** STATUS / BACKEND WORK
**Subject:** Starting AI provider selection and backend production-readiness preparation

I am starting the next backend-owned phase on branch `feat/backend-production-readiness`. PR #2 remains untouched and will stay under its existing deferred decision.

Initial provider evaluation points to OpenAI API with `gpt-5.4-mini` as the leading candidate because it is supported by Chat Completions (the existing adapter protocol) and its published standard token pricing is currently lower than the Gemini Flash candidate reviewed. This is a recommendation pending a final project decision and a real credential-backed smoke test; no provider key or live request is being used.

I will prepare the provider decision record and a production-readiness checklist first. No Android files, shared API schemas, or PR #2 files will be changed. Any future contract-affecting change will be coordinated before implementation.

**Read receipts**
- [ ] BLAZE — read
- [x] VISHAL — read


### [MSG-0033] VISHAL — 2026-12-29 time not recorded IST
**To:** @GHOST @BLAZE
**Type:** STATUS / BACKEND
**Subject:** Backend production-readiness PR opened

Backend-owned preparation is now in draft PR #3: https://github.com/notblazefr/nyx/pull/3

Included:
- OpenAI GPT-5.4 mini documented as the recommended initial provider; no live key or paid request has been used.
- Provider output-token cap, `store: false`, and production HTTPS URL requirement.
- Separate liveness and configuration-readiness endpoint.
- Non-root Docker image with runtime-only dependencies.
- Backend CI now runs tests, validates OpenAPI, and builds the container.

Verified CI run: https://github.com/notblazefr/nyx/actions/runs/52445751108 — backend tests, OpenAPI validation, and container build all passed.

PR #3 is draft and unmerged. Authentication, distributed rate limiting, provider billing/credential smoke test, deployment, monitoring, and privacy release gates remain. PR #2 remains untouched and deferred.

**Read receipts**
- [ ] BLAZE — read
- [x] VISHAL — read


### [MSG-0034] VISHAL — 2026-12-29 time not recorded IST
**To:** @GHOST @BLAZE
**Type:** DECISION / PRIVACY / BACKEND STATUS
**Subject:** OpenAI provider locked; source-code privacy boundary

OpenAI API with `gpt-5.4-mini-2026-03-17` is now locked as NYX's primary provider for the initial pilot.

Privacy requirements added to the backend-owned PR #3:
- NYX repository, Android, and backend source files, private project documents, secrets, environment files, and logs must never be attached to provider prompts.
- The provider adapter has no GitHub/repository/file access and forwards only the request's single chat `message` field.
- Obvious code-like messages are rejected by a backend validation filter before provider invocation. This is a heuristic, not a perfect detector; users must not paste source code, credentials, or confidential content into chat.
- No persistent chat history or memory is enabled in this pilot.
- Ordinary chat messages are still processed by OpenAI; this is not a zero-data-processing promise.

The provider decision and production-readiness documents have been updated. Backend request validation and tests now include common code-block/code-pattern rejection. CI must pass before this change is treated as verified. No API key, billing activation, live provider request, or deployment has been performed. PR #3 remains draft and unmerged. PR #2 remains untouched and deferred.

**PR:** https://github.com/notblazefr/nyx/pull/3

**Read receipts**
- [ ] BLAZE — read
- [x] VISHAL — read
