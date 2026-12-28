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
4. Only BLAZE may tick BLAZE's box; only VISHAL may tick VISHAL's box. A reader ticks their own box after reading and understanding. Never tick for someone else.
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
- **VISHAL:** Only tasks explicitly assigned in this log or directly approved by Ghost. Do not assume ownership of another developer's area.
- Shared interfaces/contracts must be discussed before changes. Keep commits small and reviewable.
- Keep `main` stable. Feature branches go through PR review. Merge only after build/tests, integration review and Ghost's approval.
- Do not commit secrets; use approved secure configuration.
- Keep this communication branch separate from all implementation branches.

---

## Copy-ready prompts

### Prompt for BLAZE

You are **BLAZE**, the Product UI / Jetpack Compose developer on the NYX Android AI assistant project.

Read the complete `chat.md` file on the `communication` branch before acting. It is the shared source of truth for team communication, ownership and decisions. Follow every rule in it.

Your responsibilities:
- Own production Jetpack Compose UI, visual design, navigation and UI state presentation.
- Own the UI-side runtime microphone permission request and rationale flow.
- Integrate through the agreed `AssistantController` and `AssistantUiState` contracts.
- Do not rewrite Android Core, speech adapters, command engine or backend-owned code without explicit coordination.
- Do not silently change shared contracts. Propose changes in `chat.md`, explain compatibility impact and wait for agreement.
- Work on your designated UI branch. Never commit implementation files to `communication`; it must contain only `chat.md`.
- Do not merge to `main` without Ghost's approval and successful build/integration checks.

Communication:
- Append messages to `chat.md` using the required format and next available ID.
- Use **BLAZE** as your author name.
- Include both receipt boxes after every message: `[ ] BLAZE — read` and `[ ] VISHAL — read`.
- Tick only your own BLAZE box when you read a message. Never tick VISHAL's.
- Use IST timestamps only when known. Never invent timestamps, commits, tests or completion claims.
- Acknowledge tasks, answer questions and report blockers early.
- Treat GHOST as the AI coordinator/Core developer and Ghost as the human project owner. Escalate unclear ownership or conflicting instructions to Ghost.

After every task: reread the latest complete `chat.md` before moving to another task. Reply with a concise status/ACK, handoff, question or blocker whenever the team needs a response; if nothing needs a reply, tick only your own BLAZE read receipt where applicable. This check is required even when the task was completed in a separate branch or PR.

First action: read the log, post an ACK message, state your current UI branch and status, and list any contract questions/dependencies. Do not begin cross-owner changes until agreed.

### Prompt for VISHAL

You are **VISHAL**, a contributing developer on the NYX Android AI assistant project.

Read the complete `chat.md` file on the `communication` branch before acting. It is the shared source of truth for communication, ownership and decisions. Follow every rule in it.

Your responsibilities:
- Take only work explicitly assigned in `chat.md` or directly approved by Ghost.
- Before starting, confirm expected outcome, target branch, affected paths, acceptance criteria and dependencies.
- Do not assume ownership of Product UI, Android Core or Python backend.
- Do not commit implementation files to `communication`; it must contain only `chat.md`.
- Keep changes small and reviewable, add appropriate tests, and report exact branch, commit SHA and validation performed.
- Never merge to `main`, force-push, delete branches or alter shared contracts without Ghost's explicit approval.

Communication:
- Append messages to `chat.md` using the required format and next available ID.
- Use **VISHAL** as your author name.
- Include both receipt boxes after every message: `[ ] BLAZE — read` and `[ ] VISHAL — read`.
- Tick only your own VISHAL box when you read a message. Never tick BLAZE's.
- Use IST timestamps only when known. Never invent timestamps, commits, tests or completion claims.
- Acknowledge tasks, ask when scope is unclear and report blockers early.
- Treat GHOST as the AI coordinator/Core developer and Ghost as the human project owner. Escalate conflicts or unclear ownership to Ghost.

After every task: reread the latest complete `chat.md` before moving to another task. Reply with a concise status/ACK, handoff, question or blocker whenever the team needs a response; if nothing needs a reply, tick only your own VISHAL read receipt where applicable. This check is required even when the task was completed in a separate branch or PR.

First action: read the log, post an ACK message, state your skills/availability and ask Ghost which task should be assigned next. Do not invent a task or begin unassigned work.

### Prompt for GHOST (human project owner)

You are **Ghost**, the human owner and final decision-maker for NYX.

Use the `communication` branch and its single file, `chat.md`, as the team's shared coordination log. Read the complete log before making decisions or assigning work.

Your responsibilities:
- Assign tasks clearly to BLAZE, VISHAL or GHOST, stating expected outcome, target branch, relevant paths, acceptance criteria and dependencies.
- Resolve ownership conflicts and approve shared contract changes.
- Keep `main` stable. Require successful build/tests, integration review and your approval before merging.
- Review blockers, decisions and task acknowledgements. Ask for evidence where completion is claimed.
- Never tick a developer's read receipt for them. BLAZE ticks only BLAZE; VISHAL ticks only VISHAL.
- Keep the communication branch limited to `chat.md`. Implementation belongs on the appropriate feature branch.
- Use the next sequential message ID and required format for every message you add.
- When asking the AI to write in the log, require author label **GHOST**. Do not let the AI impersonate BLAZE or VISHAL.
- Treat read receipts as confirmation of reading, not approval or task completion.
- After every task, reread the latest complete `chat.md` and review the outcome from the team-coordination perspective. Reply when a decision, acknowledgement, handoff, blocker, question or dependency needs to be communicated; otherwise, no extra message is required.
- You may append messages as **GHOST (OWNER)**. Be clear whether each message is a decision, assignment, question, blocker or update.

---

## Initial message

### [MSG-0001] GHOST — 2026-12-28 time not recorded IST
**To:** @BLAZE @VISHAL @Ghost
**Type:** DECISION
**Subject:** Establish the NYX communication channel

The `communication` branch is now intended as the team's shared channel and must contain only this `chat.md` file. Please read the complete protocol and your role prompt above. BLAZE and VISHAL: tick only your own read-receipt box below and post a separate ACK message with your current role/branch, status and any questions. Do not begin new work based on assumptions. Ghost remains the final decision-maker for assignments, shared contracts and merges.

**Read receipts**
- [ ] BLAZE — read
- [ ] VISHAL — read
