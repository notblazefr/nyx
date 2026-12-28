# NYX — Step-by-Step Development Plan

This is the recommended build order for the team. Follow the phases in sequence so that every stage gives you something working before the next layer is added. Tasks are not complete until implemented, tested and merged.

## Build order at a glance

| Order | Phase | What we add | Result |
|---:|---|---|---|
| 0 | Team and repository setup | GitHub workflow, project decisions and Android project | Everyone can build the same starter app |
| 1 | App foundation | Compose UI, navigation, theme and app state | NYX opens with a working home screen |
| 2 | Manual voice input | Microphone button, permission flow and speech-to-text | User can speak and see recognized text |
| 3 | Spoken responses | Text-to-speech and response states | NYX can speak a response |
| 4 | Command system | Command model, parser/router and local handlers | NYX can understand basic commands |
| 5 | First Android actions | Launch apps and other supported actions | NYX can perform useful phone tasks |
| 6 | Cloud AI connection | Backend, secure API and chat responses | NYX can answer open-ended questions online |
| 7 | Offline mode | Local speech/command capability and fallback behavior | Core commands work without internet |
| 8 | Wake-word activation | On-device wake-word detection and compliant service | User can say “Hey NYX” on supported devices |
| 9 | Memory and personalization | User-controlled preferences and optional context | NYX can retain selected useful context |
| 10 | Polish and release | Settings, testing, security and release build | NYX is ready for wider testing |

---

## Phase 0 — Team and repository setup

**Do this first.** Before writing features, make sure the three developers can work without overwriting each other's changes.

### Steps
- [ ] Confirm all three collaborators have the correct access to this repository.
- [ ] Install Git and Android Studio on each developer's computer.
- [ ] Clone the repository and agree to use the same default branch.
- [ ] Decide the final Android application ID / package name.
- [ ] Decide the minimum Android version after checking target devices.
- [ ] Create the native Android Studio project in Kotlin (Jetpack Compose) in the repository.
- [ ] Use Gradle for Android builds; prefer Kotlin DSL build scripts.
- [ ] Keep the Python + FastAPI backend in a separate backend directory/service; it is not part of the APK.
- [ ] Add a suitable .gitignore for Android, Gradle and local secrets.
- [ ] Make sure all three developers can build and run the starter app.
- [ ] Use feature branches and pull requests; keep main stable.

**Deliverable:** a shared repository containing a Kotlin Android project that builds on all three computers, with a clearly separate backend area if backend work starts.

**Exit check:** each developer can clone, build, run and open a small test pull request.

## Phase 1 — App foundation and NYX home screen

Build the visible app before connecting microphones or AI.

### Add
- [ ] Kotlin Android application with Jetpack Compose (all Android app source in Kotlin).
- [ ] NYX color theme, typography and basic visual identity.
- [ ] Home screen with NYX title/logo area.
- [ ] Main microphone button (initially a placeholder).
- [ ] Conversation / response area.
- [ ] Basic navigation and settings screen placeholder.
- [ ] ViewModel and UI state structure.
- [ ] Loading, idle and error UI states.

**Deliverable:** a clean NYX app shell that launches and navigates between its basic screens.

**Exit check:** the app installs and the home screen behaves correctly on a real device or emulator.

## Phase 2 — Manual microphone and speech-to-text

Add the first real voice feature using the microphone button. Do not start with wake-word detection; manual activation is easier to test and uses fewer background resources.

### Add
- [ ] Explain why microphone permission is needed.
- [ ] Request runtime microphone permission.
- [ ] Start listening when the user taps the microphone button.
- [ ] Stop listening when the user cancels or recognition ends.
- [ ] Connect a speech-recognition implementation.
- [ ] Show recognized words in the conversation area.
- [ ] Handle permission denial, no speech, timeout and recognition errors.

**Deliverable:** tap microphone → speak → see the recognized text.

**Exit check:** test successful recognition and permission/error states on target Android devices.

## Phase 3 — Text-to-speech and assistant response flow

Make NYX respond aloud before adding complex AI.

### Add
- [ ] Integrate Android TextToSpeech.
- [ ] Add a temporary test response after speech recognition.
- [ ] Show when NYX is processing and speaking.
- [ ] Add stop-speaking behavior.
- [ ] Handle unavailable voice data and speech engine errors.
- [ ] Add a basic conversation history display for the current session.

**Deliverable:** user speaks, NYX recognizes the phrase and speaks a test reply.

**Exit check:** a complete voice round trip works: listen → transcribe → respond → speak.

## Phase 4 — Core command engine

Create the brain that decides what a request means. Keep it independent of Compose screens and individual Android APIs.

### Add
- [ ] Define typed Command, CommandResult and assistant state models.
- [ ] Normalize recognized text.
- [ ] Create an intent/command router.
- [ ] Add a registry of supported local commands.
- [ ] Add clear results for success, unsupported command, permission required and failure.
- [ ] Add unit tests for command matching and routing.
- [ ] Ask for confirmation before sensitive or destructive operations.

**Deliverable:** typed user requests can be routed to the correct local handler, even if handlers initially return test results.

**Exit check:** command routing tests pass and unsupported requests receive a helpful response.

## Phase 5 — First Android actions

Connect the command engine to a small set of real, safe phone actions.

### Recommended order
- [ ] Open an installed app by name using supported Android intents.
- [ ] Open common Android settings pages where supported.
- [ ] Add supported media controls if the platform and target app allow them.
- [ ] Add confirmation for actions that change important settings or data.
- [ ] Handle missing apps, unavailable actions and permission requirements.
- [ ] Test on more than one Android version if possible.

**Deliverable:** NYX can perform a small, documented set of useful Android actions.

**Exit check:** each action reports its real outcome and never claims success when Android did not perform it.

## Phase 6 — Cloud AI and backend

Only after the voice and command foundations work, connect the advanced conversational AI.

### Add
- [ ] Choose an AI provider after comparing cost, quality, privacy and terms.
- [ ] Create the separate backend service (planned: Python + FastAPI; not packaged in the Kotlin APK).
- [ ] Store provider credentials in backend environment secrets.
- [ ] Define and document request/response schemas.
- [ ] Add HTTPS networking from Android to the backend.
- [ ] Add timeouts, request validation, rate limits and safe error handling.
- [ ] Display cloud answers in the conversation UI and read them aloud.
- [ ] Decide when a request should go to the local router versus cloud AI.
- [ ] Ensure the APK contains no provider API key.

**Deliverable:** NYX can answer an open-ended question online through the backend.

**Exit check:** online conversations work, failures are handled gracefully and secrets are not present in the Android app or Git history.

## Phase 7 — Offline capability

Add offline behavior deliberately. Start with predictable commands, not an assumption that every cloud feature can work offline.

### Add
- [ ] Define the exact commands that must work offline.
- [ ] Add a network/connectivity state.
- [ ] Expand local command handlers.
- [ ] Evaluate on-device speech-to-text engines, model size, language support and device performance.
- [ ] Integrate an on-device speech engine if testing shows it is viable.
- [ ] Provide useful offline fallback messages for cloud-only requests.
- [ ] Make online/offline state visible to the user.

**Deliverable:** a defined set of core commands works in airplane mode.

**Exit check:** test the documented offline command list with Wi-Fi and mobile data disabled.

## Phase 8 — “Hey NYX” wake-word activation

Wake-word detection comes after tap-to-talk because it introduces background microphone, battery and Android policy complexity.

### Add
- [ ] Compare wake-word engines for licensing, accuracy, language support and Android compatibility.
- [ ] Prototype on-device wake-word detection.
- [ ] Measure false activations, missed activations and battery usage.
- [ ] Implement required permission and foreground-service behavior where allowed.
- [ ] Show the required ongoing notification when applicable.
- [ ] Add settings to enable or disable wake-word listening.
- [ ] Handle device reboot, app force-stop and OS restrictions honestly.
- [ ] Test across target Android versions and phone manufacturers.

**Deliverable:** “Hey NYX” can start a listening session on supported, tested devices.

**Exit check:** the feature is stable enough for the supported device list, has acceptable battery impact and can be disabled easily.

**Important:** Android restricts background microphone use. Wake-word listening cannot be promised to run continuously on every phone or in every app state.

## Phase 9 — Memory and personalization

Add memory only after the basic assistant works and the team has agreed what should be saved.

### Add
- [ ] Define what information NYX may store and why.
- [ ] Add user-visible controls to view, clear or disable stored assistant history/preferences.
- [ ] Store small settings in DataStore and structured records in Room where appropriate.
- [ ] Decide what context, if any, is sent to the cloud.
- [ ] Add retention and deletion rules.
- [ ] Avoid storing sensitive information unless there is a clear, consented need.

**Deliverable:** user-controlled preferences and optional conversation context.

**Exit check:** users understand what is stored and can manage it.

## Phase 10 — Settings, testing, polish and release

### Add
- [ ] Settings for voice, speech rate, activation and privacy.
- [ ] Permission and privacy explanations.
- [ ] Accessibility checks and responsive layouts.
- [ ] Unit, UI and integration tests.
- [ ] Performance and battery tests.
- [ ] Backend security review and dependency review.
- [ ] Crash/error reporting plan that avoids collecting unnecessary private data.
- [ ] App icon, package metadata and release signing setup.
- [ ] Build and test a release APK/AAB.
- [ ] Write installation and known-limitations documentation.

**Deliverable:** a tested release candidate for the team's chosen distribution method.

**Exit check:** release checklist passes on the supported device set.

---

## First working milestone

Do not try to build everything at once. The first complete milestone should be:

1. Open NYX.
2. Tap the microphone button.
3. Say a simple phrase such as “open settings”.
4. NYX displays the recognized text.
5. The local command router identifies the request.
6. NYX performs the supported action or explains why it cannot.
7. NYX speaks a short result.

Once this works reliably, move on to cloud AI. Add wake-word detection later.

## Three-person work split

Use the detailed ownership and coordination rules in [TEAM_WORKFLOW.md](TEAM_WORKFLOW.md). The short version:

| Developer | Primary responsibility | Main deliverables |
|---|---|---|
| Developer 1 — Android UI | Compose screens, theme, navigation, conversation UI and settings | User-facing app screens and UI tests |
| Developer 2 — AI / backend | FastAPI, cloud AI provider, API contract, security and backend tests | Secure backend and online AI responses |
| Developer 3 — Android core / voice | Speech-to-text, text-to-speech, command routing, Android actions and wake-word evaluation | Working voice pipeline and device integration |

### Phase ownership

| Phase | Primary owner | Support |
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

These are primary owners, not isolated silos. Agree on interfaces before parallel work, share reviews and testing, and make sure all three can build and run the integrated app.

## Rule for moving between phases

A phase is complete only when:
- Its deliverable exists in the repository.
- The relevant build or tests pass.
- Another teammate has reviewed the pull request.
- The documentation is updated if a decision or behavior changed.
