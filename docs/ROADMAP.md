# NYX — Development Roadmap

This roadmap is an ordered plan, not a claim that the listed features already exist. Each phase should be delivered in small pull requests with a reproducible test or acceptance check.

## Phase 0 — Repository and team foundation
- [ ] Confirm all three collaborators have the required GitHub access.
- [ ] Agree on package name, app ID and minimum Android version.
- [ ] Create the Android Studio project and verify a clean build.
- [ ] Add contribution and branch conventions.
- [ ] Record architecture decisions in this documentation.

**Exit criteria:** all collaborators can clone the repository, build the starter app and submit a reviewed pull request.

## Phase 1 — Android app shell
- [ ] Create the native Kotlin / Jetpack Compose application.
- [ ] Add the NYX theme and basic home screen.
- [ ] Add microphone permission explanation and request flow.
- [ ] Define ViewModel and UI state conventions.

**Exit criteria:** app installs and displays the initial NYX screen; permission denial is handled gracefully.

## Phase 2 — Tap-to-talk voice
- [ ] Add a microphone session controller.
- [ ] Integrate speech recognition with explicit start/stop behavior.
- [ ] Add text-to-speech responses.
- [ ] Display listening, processing, speaking and error states.

**Exit criteria:** user can tap, speak a phrase, see the transcription and hear a test response.

## Phase 3 — Local command engine
- [ ] Define a typed command and result model.
- [ ] Implement local intent routing.
- [ ] Add a small set of safe commands, starting with app launching.
- [ ] Add tests for supported and unsupported commands.

**Exit criteria:** selected basic commands work without calling the cloud backend.

## Phase 4 — Cloud AI
- [ ] Select an AI provider and review its pricing, privacy and terms.
- [ ] Build a backend API and secure secret configuration.
- [ ] Add Android networking and typed error handling.
- [ ] Add conversation UI and response speech.
- [ ] Add timeouts, rate limits and request-size limits.

**Exit criteria:** an online conversation works without embedding provider credentials in the APK.

## Phase 5 — Offline enhancements
- [ ] Evaluate on-device speech recognition engines and supported languages.
- [ ] Integrate a local speech model if device performance permits.
- [ ] Expand local commands and offline help.
- [ ] Make online/offline capability state visible to the user.

**Exit criteria:** documented basic assistant tasks work in airplane mode on tested devices.

## Phase 6 — Wake-word activation
- [ ] Compare wake-word engines, licenses and Android support.
- [ ] Prototype detection on target devices.
- [ ] Implement the compliant foreground-service lifecycle where permitted.
- [ ] Test false activations, missed activations and battery consumption.
- [ ] Provide an easy way to disable wake-word listening.

**Exit criteria:** wake-word behavior is reliable enough on the tested device set and clearly communicates its background limitations.

## Phase 7 — Memory, polish and release
- [ ] Define user-controlled memory and data retention.
- [ ] Add settings for voice, activation and privacy.
- [ ] Add accessibility and UI polish.
- [ ] Run security, performance and compatibility checks.
- [ ] Prepare signed release builds and installation instructions.

**Exit criteria:** release candidate passes the team's test checklist and has documented permissions and limitations.

## Prioritization rule

Build the smallest working vertical slice first: tap microphone → transcribe → route a simple local command → speak a result. Add cloud AI and wake-word behavior after the foundations are testable.
