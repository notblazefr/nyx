# NYX AI Provider Decision

**Status:** LOCKED — primary provider for the initial NYX pilot
**Decision owner:** VISHAL (backend)
**Decision date:** 2026-12-29

## Decision

Use the **OpenAI API with `gpt-5.4-mini-2026-03-17`** as the primary cloud chat model for the first NYX pilot.

This is a provider/model selection decision only. It does not authorize production credentials, billing activation, deployment, or launch. Those remain separate release gates.

Keep the existing provider adapter boundary and make provider/model selection deployment configuration. The API key must remain backend-only in a secret manager. Never place it in Android, source control, CI logs, issue comments, or client-visible configuration.

## Why this candidate

- It supports the existing `POST /v1/chat/completions` protocol used by the backend adapter.
- OpenAI lists the model as suitable for high-volume workloads and documents Chat Completions support.
- Published standard text-token pricing at the time of review: **US$0.75 per 1M input tokens and US$4.50 per 1M output tokens**.
- A dated model snapshot provides a reproducible model identifier.

Official references:
- [GPT-5.4 mini model details and pricing](https://developers.openai.com/api/docs/models/gpt-5.4-mini)
- [OpenAI API pricing](https://developers.openai.com/api/docs/pricing)
- [Create Chat Completion API](https://developers.openai.com/api/reference/resources/chat/subresources/completions/methods/create)

## Privacy and source-code boundary — mandatory

NYX must **never send its own repository source code, Android source files, backend source files, build files, secrets, environment files, logs, or private project documents** to the AI provider as prompt context.

- The provider adapter receives only the single chat `message` field from the API request. It does not read GitHub, repository files, local files, Android assets, environment files, or conversation history.
- No repository/code-search, file-upload, retrieval, or tool-context feature may be added to provider requests without a separate explicit privacy review and owner decision.
- Obvious pasted code payloads (for example fenced code blocks and common programming-language constructs) are rejected by request validation before any provider call. This heuristic is a safety filter, **not a perfect source-code detector**.
- Users must be told not to paste source code, passwords, API keys, personal identifiers, or confidential material into NYX chat. Ordinary chat messages are still sent to OpenAI for inference.
- Do not claim that no user data is processed by the provider. OpenAI states API data is not used to train/improve models by default unless the customer opts in, but abuse-monitoring logs may retain content for up to 30 days by default. This is not zero retention.
- Do not enable persistent chat history or memory in this pilot.

Reference: [OpenAI API data controls](https://developers.openai.com/api/docs/guides/your-data).

## Pilot configuration

Use these deployment values only after a dedicated API project/key has been created and spend limits have been configured:

```dotenv
NYX_AI_BASE_URL=https://api.openai.com/v1
NYX_AI_MODEL=gpt-5.4-mini-2026-03-17
NYX_AI_API_KEY=<set-in-secret-manager>
```

## Conditions before production

1. Create a dedicated API project/key for NYX and configure a low initial spend limit and alerts.
2. Confirm billing, account eligibility, rate limits, and model availability.
3. Run a credential-backed smoke test in non-production staging.
4. Record latency, token usage, error rate, and estimated cost per representative request.
5. Review provider terms and the NYX privacy notice before sending real user content.
6. Verify the source-code boundary and request validation with tests.
7. Keep a documented provider/model rollback procedure.

## Explicit non-decisions

- No live API key has been created or committed.
- No real provider request has been made.
- No production endpoint or deployment has been created.
- No automatic multi-provider failover is enabled.
- The Android API contract is unchanged.
