# NYX — Architecture

## Architectural principles

NYX will use a modular, layered design. The Android application and APK are implemented in Kotlin. UI code should not directly contain phone-control logic, AI provider calls or database operations. Features should communicate through well-defined interfaces so that the team can work in parallel and replace implementations without rewriting the whole app. The planned Python + FastAPI service is a separate backend and is not packaged into the APK.

## High-level request flow

1. **Activation:** microphone button or wake-word detector starts a listening session.
2. **Capture:** the voice layer obtains speech input.
3. **Transcription:** speech is converted to text.
4. **Routing:** the core engine classifies the request and selects a local action or cloud conversation path.
5. **Execution:** the action layer calls supported Android APIs, or the AI repository contacts the backend.
6. **Response:** the UI displays the result and the speech layer optionally reads it aloud.

## Android implementation language and project boundary

- All Android application source code is Kotlin.
- Use Jetpack Compose for the Android UI.
- Use Gradle to build the Android app and generate APK/AAB artifacts.
- Prefer Gradle Kotlin DSL (`.gradle.kts`) for build configuration.
- Do not introduce Python into the Android app. Python + FastAPI belongs only to the separately deployed backend.
- The Android app communicates with the backend over HTTPS; it does not bundle backend code or cloud provider secrets.

## Proposed Android modules / packages

The initial codebase may use packages inside one Android app module. Split into Gradle modules only when the boundaries and build needs are clear.

| Kotlin package | Responsibility |
|---|---|
| ui | Compose screens, UI state, theme and reusable components |
| voice | Microphone session, speech recognition, wake-word adapter and text-to-speech |
| core | Assistant orchestration, command model, intent routing and session state |
| actions | Android app launching and supported system actions |
| ai | Backend API client and AI repository |
| offline | Local command matching and offline capability registry |
| data | Room database, DataStore and repository implementations |

## Component responsibilities

### UI
Displays assistant state and conversation. Sends user events to a ViewModel and renders immutable UI state. It must not hold API keys or perform system actions directly.

### Voice layer
Provides interfaces for starting/stopping capture, delivering transcription results and speaking responses. Wake-word detection should be isolated behind an interface so the engine can be changed after testing.

### Core engine
Coordinates a request from input to result. It should:
- Normalize the recognized text.
- Check local command handlers first.
- Decide whether a request needs cloud AI.
- Enforce confirmation requirements for sensitive actions.
- Return a structured result rather than directly manipulating UI widgets.

### Local command engine
Handles a deliberately limited set of deterministic commands without network access. Examples include opening an app, reading local help and changing supported in-app preferences. Android system actions must still follow platform permissions and restrictions.

### Android action layer
Contains small, testable handlers for individual actions. Each handler reports success, failure or a requirement for user interaction. Do not assume an action succeeded until Android confirms it.

### AI repository and backend
The Android app sends requests to the NYX backend over HTTPS. The backend stores provider credentials securely and calls the selected AI provider. The provider is not yet selected. The app must not ship a provider secret in its APK.

### Data layer
Room is intended for structured local records; DataStore is intended for small settings and preferences. Define retention and deletion behavior before storing conversation history or personal information.

## Backend boundary and provisional API contract

The backend is a separate service maintained outside the Android APK. Developer 2 owns its Python + FastAPI implementation; Android-side networking and typed Kotlin API models are owned by Developer 3. Agree on the JSON contract before either side implements against it.



The exact contract will be finalized when the backend is implemented. A starting shape could be:

- Request: user message, conversation/session identifier if needed, and only the context required for the request.
- Response: assistant text, optional structured action proposal, and metadata describing whether the response came from cloud or local processing.

The backend must validate input, authenticate clients as appropriate, apply rate limits, avoid exposing provider secrets and return safe, typed errors.

## Wake-word and Android background constraints

Wake-word detection is a separate concern from speech-to-text. Android SpeechRecognizer is not a general-purpose always-on wake-word engine. A wake-word implementation must be evaluated on real devices for battery use, false activations, privacy and licensing.

Background microphone access is constrained by Android foreground-service and microphone permission rules. NYX must use the applicable service type, show required notification UI, obtain runtime permissions and handle cases where the OS or device vendor stops the service. Never promise uninterrupted background listening.

## Error handling

Represent outcomes explicitly, for example:
- Success
- NeedsUserConfirmation
- PermissionRequired
- OfflineUnavailable
- UnsupportedAction
- NetworkFailure
- RecognitionFailure

Errors should be understandable to users and useful for debugging without exposing secrets or private content.

## Testing strategy

- Unit tests for command parsing, routing and local handlers.
- Repository tests for backend request/response mapping.
- UI tests for primary interaction states.
- Instrumented tests for Android actions and permission flows.
- Real-device tests for microphone, wake-word behavior, battery impact and vendor-specific restrictions.
