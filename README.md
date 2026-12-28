# NYX

**NYX** is a native Android voice assistant project being built by a team of three. It combines voice interaction, supported Android phone actions, local/offline commands and cloud AI conversations.

## Project direction

- **Platform:** Android
- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Activation:** microphone button and planned wake-word support
- **Intelligence:** hybrid — local commands when offline, cloud AI for advanced conversations
- **Backend:** planned Python / FastAPI service (provisional)
- **Team workflow:** GitHub branches, issues and pull requests

NYX is designed around Android's supported APIs and permission model. Some phone operations require user interaction or special permissions, and background wake-word listening is subject to Android version and device restrictions.

## Documentation

Start here:

- [Project overview](docs/PROJECT_OVERVIEW.md) — goals, scope, agreed decisions and initial technology direction.
- [Architecture](docs/ARCHITECTURE.md) — component boundaries, request flow, Android constraints and testing strategy.
- [Roadmap](docs/ROADMAP.md) — phased development plan and acceptance criteria.
- [Team workflow](docs/TEAM_WORKFLOW.md) — suggested ownership, branches, pull requests and security practices.

## Current status

**Planning and repository setup.** The next milestone is to create the Android project, verify that all three contributors can build it, and establish the initial Compose app shell.

## Contributing

1. Create an issue or agree on a task with the team.
2. Create a feature branch from the latest main.
3. Make a focused change and run relevant checks.
4. Open a pull request with test steps and screenshots where useful.
5. Get at least one teammate's review before merging.

Do not commit API keys, passwords, signing credentials or other secrets. Cloud AI credentials belong on the backend, not in the Android APK.

## License

No license has been specified yet. Until the repository owners choose and add one, do not assume the project is open for reuse, redistribution or contribution under a particular license.
