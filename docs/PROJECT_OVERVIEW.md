# NYX — Project Overview

## What is NYX?

NYX is a native Android personal voice assistant inspired by the idea of J.A.R.V.I.S. The Android application and installable APK will be developed in **Kotlin**. The goal is to let a user interact with their phone through natural voice commands and an AI-powered conversational interface.

The project is being developed from the ground up by a team of three. The repository is the shared source of truth for code, architecture decisions, tasks and documentation.

## Product goals

- Provide two ways to interact: a visible microphone control and a configurable wake-word experience.
- Understand spoken requests and respond using speech and on-screen feedback.
- Execute useful Android actions through supported Android APIs and explicit user permissions.
- Handle common commands locally so they work without an internet connection.
- Use a cloud AI service for more complex conversation and reasoning.
- Keep user preferences and conversation data locally where appropriate, with clear user control.
- Offer a polished, responsive interface with a distinct NYX identity.

## Agreed project decisions

| Area | Decision |
|---|---|
| Product name | NYX |
| Target platform | Android |
| App approach | Native Android |
| Android APK language | Kotlin (the Android application is written in Kotlin) |
| UI toolkit | Jetpack Compose |
| Activation | Microphone button and wake word |
| Intelligence | Hybrid: local commands plus cloud AI |
| AI approach | Cloud AI API |
| Team | Three collaborators working through GitHub |

## Intended user experience

1. The user taps the microphone or activates NYX using the configured wake word.
2. NYX captures speech and converts it to text.
3. The command engine classifies the request and checks whether it can be handled locally.
4. Supported phone actions are routed to the Android action layer; conversational requests are sent to the cloud AI service when online.
5. NYX presents the result and, when appropriate, reads it aloud.

## Core capabilities

### Voice interaction
- Push-to-talk microphone interaction.
- Wake-word activation, subject to Android background microphone rules and device limitations.
- Speech-to-text and text-to-speech.
- Listening, processing, speaking and error states in the UI.

### Android control
- Launch installed apps using supported intents.
- Control media and other supported system features.
- Use Android permissions and user-confirmed flows where required.
- Explain when an action cannot be performed because Android restricts it.

NYX will not attempt to bypass Android security or permission boundaries. Some operations may require a user action, a special permission, an Accessibility Service, or may not be available to third-party apps.

### Hybrid intelligence
- A local command router handles predictable commands without a network connection.
- Cloud AI handles open-ended questions and more complex language understanding.
- If the network is unavailable, NYX should fall back to local capabilities and explain the limitation.

### Memory and preferences
- Store appropriate preferences and settings locally.
- Make memory behavior transparent and user-controllable.
- Avoid sending unnecessary personal data to the cloud.

## Initial technology direction

| Layer | Planned technology |
|---|---|
| Android APK / app source | Kotlin |
| Android build system | Gradle (Kotlin DSL is preferred for build scripts) |
| UI | Jetpack Compose |
| App structure | MVVM with repository boundaries |
| Local persistence | Room and DataStore |
| Networking | Retrofit / OkHttp |
| Speech recognition | Android SpeechRecognizer for supported online/device services; evaluate an on-device engine for offline use |
| Wake word | Evaluate a lightweight on-device wake-word engine |
| Speech output | Android TextToSpeech |
| Backend | Python with FastAPI (provisional) |
| AI | Cloud AI API (provider to be selected) |
| Collaboration | Git and GitHub pull requests |

**Language boundary:** Kotlin is for the Android app/APK. The planned Python + FastAPI backend is a separate server project; Python is not used to build the APK. These are implementation directions, not all final dependencies. The team should validate library maintenance, Android compatibility, licensing, latency and device performance before committing to a dependency.

## Non-goals and constraints

- NYX is not intended to have unrestricted control over Android.
- Cloud AI is not expected to work without connectivity.
- Offline mode initially targets common commands and essential assistant behavior, not necessarily a full local large language model.
- Wake-word availability in the background depends on Android version, foreground-service requirements, battery management and manufacturer behavior.

## Privacy and security principles

- Request only permissions that are needed and explain why they are needed.
- Keep cloud API secrets out of the Android APK.
- Route cloud AI requests through a secured backend.
- Do not log raw audio, credentials or sensitive user content by default.
- Use explicit user confirmation for potentially destructive or sensitive actions.
- Provide clear controls for stored preferences and conversation data.

## Current status

**Planning / repository setup.** No production Android implementation is documented as complete yet. The next milestone is to establish the Android project, agree on the package identifier and build configuration, and create a minimal app that builds and runs.

## Documentation

- [Architecture](ARCHITECTURE.md)
- [Roadmap](ROADMAP.md)
- [Team workflow](TEAM_WORKFLOW.md)
