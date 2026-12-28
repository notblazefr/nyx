# NYX Android application

Native Android application built with Kotlin, Android SDK and Jetpack Compose.

## Requirements

- Android Studio with Android SDK Platform 35
- JDK 17
- Gradle 8.9 or compatible with Android Gradle Plugin 8.7.3

## Open and build

Open this `android/` directory in Android Studio. Android Studio can generate the Gradle wrapper if it is not present.

After a wrapper is generated, build with:

```bash
./gradlew :app:assembleDebug
```

The debug APK is generated at:

`app/build/outputs/apk/debug/app-debug.apk`

## Package

- Namespace/application ID: `com.nyx.assistant`
- Minimum Android version: API 26 (Android 8.0)
- Compile/target SDK: API 35

## Current scope

The Android foundation, manual speech-recognition adapter and text-to-speech adapter are in place. The current Compose screen is a temporary integration shell owned for replacement by Developer 1.

Developer 3 owns the core models and voice contracts/implementations under:

- `core/model/`
- `voice/recognition/`
- `voice/speech/`

## Manual speech input

- The app declares `RECORD_AUDIO`; Android runtime permission must still be requested by the Activity/UI before listening.
- `AndroidSpeechRecognitionClient` uses Android's `SpeechRecognizer` API and emits partial/final transcript, listening-state and error events through the shared contract.
- Recognition is device/service dependent and may use an online recognition service. This implementation does not guarantee offline speech recognition.
- The UI should collect `SpeechRecognitionClient.events`, request microphone permission using the Android runtime permission flow, then call `startListening()` after permission is granted.
- Call `stopListening()` when the user ends input and `release()` when the owning lifecycle is disposed.

## Text-to-speech output

- `AndroidSpeechOutputClient` wraps Android's `TextToSpeech` engine and initializes it asynchronously.
- The UI/core should collect `SpeechOutputClient.events` to observe `Started`, `Completed`, `Stopped` and `Error`.
- Call `speak(text)` to queue speech, `stop()` to interrupt it, and `release()` when the owning lifecycle is disposed.
- Speech uses the device's default locale and installed TTS engine/voice. Voice availability and quality depend on the device; this implementation does not download voice data or guarantee offline availability.

## Build validation

The repository editing environment does not currently provide a verified Android SDK/Gradle build. Open the project in Android Studio with JDK 17 and SDK Platform 35, sync Gradle, then run `./gradlew :app:assembleDebug` and the unit tests before merging. Real-device testing is required for speech engine initialization, language availability, interruption and lifecycle behavior.

## Command engine

The platform-independent command layer lives under `command/`:

- `DefaultCommandParser` normalizes text and maps supported phrases to stable command IDs.
- `CommandRegistry` maps IDs to handlers without coupling command logic to Compose or Android UI.
- `CommandEngine` dispatches recognized commands and returns the existing structured `CoreResult` outcomes.
- Handlers can opt into confirmation. The engine issues one-time confirmation tokens; confirmation consumes the token before execution, and cancellation prevents execution.
- Unknown and empty input produce explicit results instead of silently invoking an action.

The built-in handlers currently include:
- `help` — describes the assistant's available capabilities.
- `time` — reports the device's current local time using the device timezone. This is a local, read-only capability and does not require an Android permission.
- `battery` — reports the current battery percentage through Android's `BatteryManager`. It is read-only and does not require an Android permission.

The battery command is registered only when the Android wiring supplies an `AndroidBatteryLevelProvider`. The provider lives under `platform/battery/`; command logic depends only on the small `BatteryLevelProvider` interface. If the platform cannot return a valid percentage, NYX reports that the value is unavailable instead of inventing one.

The time handler accepts an injectable `Clock` and locale so its output can be tested deterministically. Battery command behavior is tested with a fake provider. Android actions should be added as separate handlers only after their platform permission, lifecycle and confirmation requirements are defined.

Command parser and handler unit tests are under `app/src/test/java/com/nyx/assistant/command/`.

## Speech-to-command runtime

`AssistantRuntimeController` coordinates recognition events, command execution and spoken responses behind the `AssistantController` contract:

- Partial/final transcripts update the presentation state; final transcripts are passed to the command engine.
- Text input follows the same command path through `submitText`.
- Successful and unsupported-command responses are surfaced and sent to TTS.
- Confirmation-required results expose a pending token in `AssistantUiState`; the UI can call `confirmPendingAction()` or `cancelPendingAction()`.
- All controller-launched operations are children of its own lifecycle job. Calling `release()` cancels those operations and releases both speech adapters.
- Runtime microphone permission requests remain outside the controller and belong to the Activity/UI layer.

`AndroidAssistantRuntimeFactory` is the UI-facing composition entry point. Create one runtime for the owning UI lifecycle:

```kotlin
val runtime = AndroidAssistantRuntimeFactory(context).create(scope)
```

The factory wires speech recognition, text-to-speech, the command engine, local time and the Android battery provider. The UI must still request microphone permission before calling `startListening()`, collect `runtime.state`, and call `runtime.release()` when the owning lifecycle is disposed.

The controller and factory are core integration components, not Compose screens or permission prompts.
