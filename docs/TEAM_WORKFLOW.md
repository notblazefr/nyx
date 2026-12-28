# NYX — Team Workflow

NYX is developed by three collaborators in one GitHub repository. Use GitHub as the source of truth for code, decisions, issues and reviews.

## Three-person work split

Give each developer a clear primary ownership area. These assignments are the recommended split; the team can swap roles based on skills, but keep one clear owner for each area.

### Developer 1 — Kotlin Android UI and user experience

**Owns:** the Android presentation layer, implemented in Kotlin with Jetpack Compose.

- Build the NYX home screen using Kotlin and Jetpack Compose.
- Create the theme, colors, typography, reusable UI components and animations.
- Build navigation and the conversation screen.
- Display listening, processing, speaking, offline and error states.
- Build settings and permission-explanation screens.
- Add UI tests and keep layouts responsive across phone sizes.

**Main deliverables:** polished Compose screens, UI state rendering, navigation and UI tests.

**Coordinate with:** Developer 3 for ViewModel/UI state interfaces; Developer 2 for how AI responses and errors should appear.

### Developer 2 — AI, backend and cloud services

**Owns:** the separate server and online intelligence layer. The Android APK remains a Kotlin application; Developer 2's Python code runs on the backend, not inside the APK.

- Set up the separate Python + FastAPI backend (not part of the Android APK).
- Define and document request/response API contracts with Developer 3.
- Integrate the selected cloud AI provider.
- Implement validation, timeouts, rate limits and safe error handling.
- Keep provider keys and other secrets on the backend only.
- Add backend tests and deployment instructions.
- Research/evaluate offline AI or speech options with the team; do not promise offline cloud features.

**Main deliverables:** working backend, documented API, cloud AI integration, backend tests and secure configuration.

**Coordinate with:** Developer 3 on API models and routing; Developer 1 on response states and user-facing errors.

### Developer 3 — Kotlin Android core, voice and device integration

**Owns:** the Kotlin Android logic that connects user input to actions. All Android app source and device integration code must be Kotlin.

- Set up the Android app foundation and app architecture with the team.
- Implement microphone permission and tap-to-talk flow.
- Integrate speech-to-text and Android TextToSpeech.
- Build command models, parsing and local command routing.
- Implement supported Android actions and permission handling.
- Connect the Android app to Developer 2's backend.
- Add unit/integration tests and later evaluate wake-word integration.

**Main deliverables:** working voice pipeline, command engine, Android action handlers and Android/backend integration.

**Coordinate with:** Developer 1 on ViewModel/UI state contracts; Developer 2 on API contracts and cloud request/response handling.

## Shared responsibilities

- All three developers must be able to clone, build and run the project.
- Agree on package name, minimum Android version, architecture and shared data models before parallel implementation.
- Keep `main` stable; use a feature branch and pull request for each task.
- Each pull request must be reviewed by at least one other teammate.
- Do not have multiple developers edit the same files at the same time unless coordinated.
- All three help test integrated features on real devices or emulators.
- Discuss interface changes before merging work that depends on those interfaces.
- No one commits API keys, passwords, signing keys, tokens or private user data.

## Suggested phase ownership

| Roadmap phase | Primary owner | Support |
|---|---|---|
| 0 — Team and repository setup | All three | All three |
| 1 — App foundation and home screen | Developer 1 | Developer 3 |
| 2 — Manual microphone and speech-to-text | Developer 3 | Developer 1 |
| 3 — Text-to-speech and response flow | Developer 3 | Developer 1 |
| 4 — Core command engine | Developer 3 | Developer 2 |
| 5 — First Android actions | Developer 3 | Developer 1 |
| 6 — Cloud AI and backend | Developer 2 | Developer 3 |
| 7 — Offline capability | Developer 3 | Developer 2 |
| 8 — Wake-word activation | Developer 3 | Developer 1 |
| 9 — Memory and personalization | Developer 3 | Developer 2 |
| 10 — Settings, testing, polish and release | All three | All three |

Developer 1 should continue UI work as the later phases add features. Developer 2 should own backend/cloud work but also help define the AI/offline boundaries. Developer 3 owns most Android logic; avoid making this a bottleneck by having the other two contribute tests, documentation and small Android tasks after agreeing on interfaces.

## Branching

- Keep main buildable and stable.
- Create a short-lived branch for each feature or fix.
- Suggested branch names: `feature/nyx-home-ui`, `feature/voice-input`, `feature/cloud-api`, `fix/command-routing`.
- Do not force-push shared branches.
- Open a pull request into main when the work is ready for review.

## Pull request checklist

Before requesting review:
- [ ] The change has a clear purpose and linked issue where practical.
- [ ] The project builds, or the PR explains why it cannot yet build.
- [ ] Relevant tests have been added or updated.
- [ ] No API keys, passwords, signing secrets or personal data are committed.
- [ ] Permissions and user-facing behavior are documented.
- [ ] Screenshots or recordings are attached for meaningful UI changes.
- [ ] The PR describes risks, limitations and manual test steps.

At least one other teammate should review a pull request before it is merged. For sensitive changes involving permissions, background services, data storage or cloud security, request an additional review where possible.

## Commit messages

Use short, descriptive messages, for example:
- Add initial NYX Compose home screen
- Define command routing interfaces
- Add local app-launch command
- Document wake-word constraints

## Coordination

- Create GitHub Issues for features, bugs and decisions.
- Keep issues small enough to review independently.
- Discuss interface changes before multiple contributors implement against them.
- Avoid editing the same files on separate branches where possible.
- Update documentation when behavior or architecture changes.

## Secrets and configuration

Never commit .env files containing real credentials, API keys, signing keys or tokens. Commit only safe templates such as .env.example. Use GitHub repository secrets for CI and a secure deployment secret store for backend credentials. Android APKs are inspectable; never embed cloud provider secrets in the app.
