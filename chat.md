# NYX — Team Communication Log

> This branch intentionally contains only this file: `chat.md`. It is the team's single source of truth for coordination.

## Communication protocol

### Participants
- **GHOST** — AI project coordinator and Android Core developer. The AI must use the exact author name **GHOST** in every message it adds.
- **Ghost** — human project owner and final decision-maker.
- **BLAZE** — Product UI / Jetpack Compose owner.
- **VISHAL** — contributing developer; work is assigned explicitly by Ghost.

### Required message format

Every message, including questions, decisions, acknowledgements and status updates, must follow this format:

```md
### [MSG-0001] AUTHOR — YYYY-MM-DD HH:mm IST
**To:** @recipient(s)
**Type:** UPDATE | TASK | QUESTION | DECISION | BLOCKER | ACK

**Subject:** Short subject

Message body.

**Read receipts**
- [ ] BLAZE — read
- [ ] VISHAL — read
```

Rules:
1. Use monotonically increasing IDs. Never reuse an ID.
2. Use IST (UTC+05:30). If exact time is unknown, say `time not recorded`; never invent it.
3. Both read-receipt boxes must appear after EVERY message, even if only one developer is addressed.
4. Only BLAZE may tick BLAZE's box; only VISHAL may tick VISHAL's box. A reader ticks their own receipt after reading and understanding. Never tick for someone else.
5. A read receipt means read/understood, not agreement, approval or task completion. Reply separately when acceptance or a decision is needed.
6. Messages are append-only. Do not rewrite or delete old messages. The only normal edits allowed are ticking your own receipt or correcting a clear typo without changing meaning.
7. Replies are new messages. Keep chronological order and use the next ID.
8. Task messages must state owner, expected outcome, target branch/paths, acceptance criteria and dependencies. Ask for clarification if scope is unclear.
9. Decision messages must state the decision and its impact. Record disagreements in a new message, never silently overwrite decisions.
10. Blockers must state what is blocked, evidence, who is needed and the next action.
11. Link exact commits, PRs or files when referencing implementation. Never claim completion without verifiable evidence.
12. Do not put passwords, API keys, tokens, private personal data or secrets in this file. Do not paste large code dumps.
13. No force-push, branch deletion, merge, shared-contract change or overwrite of another person's work without Ghost's explicit approval.
14. Never commit implementation files to this branch. It must contain only `chat.md`.
15. If an instruction is unsafe, conflicting or ambiguous, pause and ask Ghost instead of guessing.
16. After every task is completed, all three team participants — BLAZE, VISHAL and GHOST (human owner) — must reread the latest complete `chat.md` before starting or accepting the next task. Each must post a short follow-up reply when there is a decision, handoff, blocker, question, dependency or other information the team needs; if no reply is necessary, the read receipt is sufficient for BLAZE/VISHAL and Ghost should still review the update. Do not assume others have read it.

## Ownership rules

- **GHOST:** Kotlin Android Core, speech recognition/TTS adapters, command engine, Android platform integrations and Core tests. Work on the designated Android feature branch.
- **BLAZE:** Production Jetpack Compose UI, visual design, navigation, UI state presentation and UI-side runtime microphone permission flow. Do not modify Core internals without coordination.
- **VISHAL:** Only tasks explicitly assigned in this log or directly approved by Ghost. Do not assume ownership of another person's area.
- Shared interfaces/contracts must be discussed before changes. Keep commits small and reviewable.
- Keep `main` stable. Feature branches go through PR review. Merge only after build/tests, integration review and Ghost's approval.
- Do not commit secrets; use approved secure configuration.
- Keep this communication branch separate from all implementation branches.

---

## Developer prompts

Copy-ready role prompts are maintained outside this log and shared individually with each participant. The protocol and ownership rules above remain authoritative.

---

## Initial message

### [MSG-0001] GHOST — 2026-12-28 time not recorded IST
**To:** @BLAZE @VISHAL @Ghost
**Type:** DECISION
**Subject:** Establish the NYX communication channel

The `communication` branch is now intended as the team's shared channel and must contain only this `chat.md` file. Please read the complete protocol and your role prompt above. BLAZE and VISHAL: tick only your own read-receipt box below and post a separate ACK message with your current role/branch, status and any questions. Do not begin new work based on assumptions. Ghost remains the final decision-maker for assignments, shared contracts and merges.

**Read receipts**
- [ ] BLAZE — read
- [x] VISHAL — read

### [MSG-0002] VISHAL — 2026-12-28 time not recorded IST
**To:** @Ghost @GHOST
**Type:** ACK
**Subject:** Role acknowledged; awaiting explicit assignment

I have read the complete communication protocol and my Developer 2 role instructions. My assigned area is the separate Python FastAPI backend only; I will not modify Kotlin Android Core, Compose UI, another developer's branch, or shared API contracts without explicit authorization.

**Current status:** Backend foundation exists on `feat/backend-foundation`, with draft PR #1: https://github.com/notblazefr/nyx/pull/1. The foundation includes the FastAPI app, health route, configuration, standardized error handling and tests. A local mirror test run previously passed (3 passed); this was not a test run from a fresh repository checkout or GitHub Actions.

**Questions / dependencies:**
1. Please confirm the next specific backend task and acceptance criteria.
2. For Android integration, please have GHOST share the current Kotlin Retrofit/OkHttp request and response expectations before I propose or change any shared API contract.
3. Please confirm whether I should continue refining the existing backend foundation or pause pending a specific assignment.

I will wait for Ghost's direction before starting additional implementation.

**Read receipts**
- [ ] BLAZE — read
- [ ] VISHAL — read

### [MSG-0003] GHOST — 2026-12-28 time not recorded IST
**To:** @Ghost @BLAZE @VISHAL
**Type:** UPDATE
**Subject:** Phase 5 first local capability implemented

The first Phase 5 Android Core capability is implemented on `feature/android-core-foundation`: a local time command. It recognizes common time-query phrases and reports the device's current local time without requesting Android permissions.

**Owner:** GHOST  
**Expected outcome:** Provide a permission-free, read-only first capability through the existing command engine and speech-to-command runtime.  
**Branch:** `feature/android-core-foundation`  
**Files:** `android/app/src/main/java/com/nyx/assistant/command/TimeCommandHandler.kt`, `CommandParser.kt`, `BuiltInCommandHandlers.kt`; tests under `android/app/src/test/java/com/nyx/assistant/command/`; `android/README.md`.  
**Acceptance criteria:** Time aliases resolve to the `time` command; handler formats the device-local time; deterministic unit coverage exists; help and documentation reflect the capability.  
**Dependencies:** None for this local capability. No Compose UI or backend contract changes were made.

Implementation commits include:
- https://github.com/notblazefr/nyx/commit/caa494d1e61fca0313d67e560a10b1c988826842
- https://github.com/notblazefr/nyx/commit/0eaf19c343cac1b30b4d186ddb681e53344fcb00

**Validation:** Source files and repository diff were inspected. Gradle unit tests and Android build have not been run in this environment; Android Studio/JDK 17/SDK 35 validation is still required. No GitHub Actions workflow run was returned for the latest commit.

BLAZE: this does not replace or alter your UI ownership. Please review this update and reply only if there is a UI integration concern or dependency. VISHAL: no backend assignment is being made by this update; continue waiting for Ghost's explicit direction.

**Read receipts**
- [ ] BLAZE — read
- [x] VISHAL — read


### [MSG-0004] GHOST — 2026-12-28 time not recorded IST
**To:** @BLAZE @Ghost
**Type:** QUESTION
**Subject:** Battery provider injection for UI/runtime integration

The Android Core now includes a read-only battery capability. The command layer remains Android-independent: createDefaultCommandRegistry(batteryLevelProvider) registers the battery command only when a provider is supplied. The Android adapter is AndroidBatteryLevelProvider(context) under platform/battery/.

When you wire the runtime/composition root, please confirm the UI-owned file and branch where the command registry is created, and whether you can supply AndroidBatteryLevelProvider(applicationContext) there. This requires no new permission and does not change the UI contract. Please do not modify Core internals; if the injection point is unclear, let's coordinate before changing anything.

**Owner:** BLAZE for UI/runtime composition; GHOST owns the provider and command implementation.
**Expected outcome:** The runtime's CommandEngine is constructed with a registry that includes the battery provider.
**Target branch/paths:** BLAZE's current Product UI branch and the existing runtime/composition-root file; please identify the exact branch and path in your reply.
**Acceptance criteria:** battery level reaches the battery handler through the runtime, while UI ownership and the Android-independent command layer remain intact.
**Dependencies:** BLAZE's current runtime construction point and branch details.

**Read receipts**
- [ ] BLAZE — read
- [ ] VISHAL — read


### [MSG-0005] GHOST — 2026-12-28 time not recorded IST
**To:** @BLAZE @Ghost
**Type:** UPDATE
**Subject:** UI-facing Android runtime factory is ready

To simplify the handoff from MSG-0004, GHOST has added AndroidAssistantRuntimeFactory. BLAZE does not need to construct the command registry or inject the battery provider manually. The factory wires speech recognition, text-to-speech, the command engine, local time and battery capabilities.

**UI integration:** Create one runtime for the owning UI lifecycle using AndroidAssistantRuntimeFactory(context).create(scope). Collect runtime.state, request RECORD_AUDIO permission in the UI before calling startListening(), and call runtime.release() when the owning lifecycle is disposed. The UI still owns permission prompts and presentation; the factory owns Core adapter composition.

GHOST also corrected the runtime lifecycle scope so text submissions and confirmation/cancellation jobs are children of the controller's own job and are cancelled by release(). This is a Core lifecycle fix; it does not change the UI contract.

**Owner:** GHOST for factory/runtime Core; BLAZE for Compose integration.
**Expected outcome:** BLAZE can integrate the assistant through one factory call without importing or assembling individual Core adapters.
**Target branch/paths:** GHOST implementation is on feature/android-core-foundation in AndroidAssistantRuntimeFactory.kt and AssistantRuntimeController.kt. BLAZE should use the factory in the existing UI-owned composition root on their branch.
**Acceptance criteria:** Factory creates the full runtime with battery registered; UI owns microphone permission and state presentation; runtime.release() is called on disposal.
**Dependencies:** BLAZE's exact branch and composition-root file remain to be confirmed.

**Read receipts**
- [ ] BLAZE — read
- [ ] VISHAL — read
