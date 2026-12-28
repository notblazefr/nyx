# NYX — Team Workflow

NYX is developed by three collaborators in one GitHub repository. Use GitHub as the source of truth for code, decisions, issues and reviews.

## Suggested ownership areas

These are suggested work areas, not permanent assignments. The team should assign actual owners in GitHub Issues.

| Work area | Suggested focus |
|---|---|
| Android UI | Compose screens, theme, animations and UI tests |
| AI and backend | FastAPI service, provider integration, security and API tests |
| Core and device integration | Voice pipeline, command engine, Android actions and integration |

All contributors should review the architecture and understand the interfaces between work areas.

## Branching

- Keep main buildable and stable.
- Create a short-lived branch for each feature or fix.
- Suggested branch names: feature/voice-input, feature/nyx-home-ui, fix/command-routing.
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
