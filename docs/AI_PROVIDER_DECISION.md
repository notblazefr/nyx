# NYX AI Provider Decision

**Status:** Recommended for the first production pilot; pending owner confirmation and a credential-backed smoke test  
**Decision owner:** VISHAL (backend)  
**Reviewed:** 2026-12-29

## Recommendation

Use the **OpenAI API with `gpt-5.4-mini-2026-03-17`** as the initial cloud chat model for the first NYX backend pilot.

Keep the existing provider adapter boundary and make provider/model selection deployment configuration. Do not add a provider key to Android, source control, CI logs, or client-visible configuration.

## Why this candidate

- It supports the existing `POST /v1/chat/completions` protocol used by the backend adapter.
- OpenAI lists the model as suitable for high-volume workloads and documents Chat Completions support.
- Published standard text-token pricing is **US$0.75 per 1M input tokens and US$4.50 per 1M output tokens** at the time of review.
- A dated model snapshot is available, which gives the first pilot a reproducible model identifier instead of silently following a moving alias.

Official references:
- [GPT-5.4 mini model details and pricing](https://developers.openai.com/api/docs/models/gpt-5.4-mini)
- [OpenAI API pricing](https://developers.openai.com/api/docs/pricing)
- [Create Chat Completion API](https://developers.openai.com/api/reference/resources/chat/subresources/completions/methods/create)

## Alternative considered: Google Gemini Flash

Google's published Cloud pricing page lists Gemini Flash models and regional/discount tiers. The reviewed page shows a temporary Gemini 3.8 Flash price through 2026-12-31 and a higher rate from 2027-01-01. Pricing varies by model, region, and tier, so the team must re-check the live price before any switch.

Google also exposes an OpenAI-compatible chat-completions endpoint, but NYX should not select a provider only because the wire format is compatible. Model behavior, quotas, region availability, data terms, and support limits still need a real staging evaluation.

Reference: [Google Cloud model pricing](https://cloud.google.com/model-garden/pricing).

## Data handling

OpenAI states that API data is not used to train or improve models by default unless the customer opts in. Its documentation also states that abuse-monitoring logs may retain content for up to 30 days by default. This is not equivalent to zero retention. NYX must avoid sending unnecessary personal data and must disclose the relevant provider processing in its privacy information.

Reference: [OpenAI API data controls](https://developers.openai.com/api/docs/guides/your-data).

## Pilot configuration

Use the following deployment values only after an API project/key has been created and billing limits have been configured:

```dotenv
NYX_AI_BASE_URL=https://api.openai.com/v1
NYX_AI_MODEL=gpt-5.4-mini-2026-03-17
NYX_AI_API_KEY=<set-in-secret-manager>
```

The key remains backend-only. Never place it in the Android APK, a committed `.env`, issue comments, or screenshots.

## Conditions before production

1. Confirm the project owner accepts OpenAI as the initial provider.
2. Create a dedicated API project/key for NYX and configure a low initial spend limit/alerts.
3. Confirm billing, account eligibility, rate limits, and model availability.
4. Run a credential-backed smoke test in a non-production staging environment.
5. Record latency, token usage, error rate, and estimated cost per representative request.
6. Review provider terms and privacy notice before sending real user content.
7. Keep a documented provider/model rollback procedure.

## Explicit non-decisions

- No live API key has been created or committed.
- No real provider request has been made.
- No production endpoint or deployment has been created.
- No automatic multi-provider failover is enabled.
- The Android API contract is unchanged.
