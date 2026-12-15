# Phase 3 — Agent Core (Text Mode)

**Status:** Code complete, device verification pending
**Depends on:** Phase 2
**Outcome:** A text command produces a validated, safety-checked action that is executed on the device through the accessibility service, with a visible step log.

## Deliverables

- Shared action schema and parser in `:core-model`.
- Agent loop in `:core-agent` with step budget, retries, and cancellation.
- Safety guard with protected-screen and risky-action rules.
- Accessibility service that exposes the node tree and performs gestures.
- Action executor with typed results.
- A scripted mock provider for deterministic testing.

## Tasks

### Action schema

- [x] Define sealed `AgentAction` types: tap, long press, swipe, scroll, type, key, open app, wait, ask user, done.
- [x] Define `ActionPlan` with action, reason, and confidence (no separate target: the target lives inside each action).
- [x] Implement strict JSON parsing that rejects unknown actions, missing fields, and wrong types.
- [x] Implement coordinate and duration validation with configurable bounds.
- [x] Add unit tests for every action type, malformed JSON, unknown actions, and boundary values.

### Accessibility service

- [x] Declare the service with `BIND_ACCESSIBILITY_SERVICE` and a user-facing description.
- [x] Implement service connection state exposed as `StateFlow` (`AccessibilityBridge`).
- [x] Implement window node snapshot into a compact tree with text, content description, view id, bounds, and flags.
- [x] Exclude password fields and protected nodes from the snapshot and mark them as blocked.
- [x] Implement tap, long press, swipe, and scroll through `dispatchGesture`.
- [x] Implement text entry through the focused editable node (`ACTION_SET_TEXT`).
- [x] Implement global key actions: back, home, recents, enter, delete.
- [x] Implement app launch by package with explicit intent and graceful failure.
- [ ] Clipboard paste fallback for text entry — deferred: it needs the clipboard privacy review from Phase 10, so text entry fails explicitly instead of silently pasting.
- [x] Add tests for snapshot filtering (`:service-accessibility` JVM tests against an `AccessibilityNode` seam).
- [ ] Instrumentation tests for real gesture dispatch — written for the UI layer, must run on a device; the build host has no emulator.

### Safety guard

- [x] Block actions when the active window is flagged secure or contains a protected field target.
- [x] Require confirmation for send, purchase, delete, permission grant, and account-change intents.
- [x] Enforce maximum steps, maximum duration, and maximum consecutive failures.
- [x] Implement an immediate kill switch that cancels the loop and any in-flight gesture.
- [x] Add unit tests for every block and confirmation rule.

### Agent runtime

- [x] Define the planner, observer, executor, and confirmation interfaces (`ActionPlanner`, `ScreenObserver`, `ActionExecutor`, `ConfirmationGate`).
- [x] Implement the agent loop: plan, validate, execute, observe, repeat.
- [ ] Persist each step with timestamp, action, result, and failure reason — captured in `StepRecord` (start, duration, reason, status) and surfaced in the UI; durable storage lands with the chat-history work in Phase 8.
- [x] Implement bounded retry with re-planning after a failed action.
- [x] Implement cancellation through coroutine cancellation and the kill switch.
- [x] Add a scripted mock provider that returns deterministic plans for tests.
- [x] Add unit tests for success, retry, max-step termination, cancellation, and invalid plan handling.

### Text command UI

- [x] Connect the assistant bar to the agent runtime with a text command.
- [x] Render live step updates in the step log.
- [x] Show a confirmation dialog for risky actions with approve and cancel.
- [x] Show clear errors for missing accessibility, missing provider, and protected screens (the home screen shows a 3-step setup guide that opens the system accessibility screen).
- [ ] Add Compose UI tests for command submission, step updates, and confirmation flow — written in `feature-chat/src/androidTest`, not yet executed because no device or emulator is reachable from the build host.

## Planning scope for this phase

The planner is deterministic (`RuleBasedPlanner`) and understands a small command grammar: `open <app>`, `tap <text>`, `type <text>`, `search <text>`, `back`, `home`, `recents`, `scroll [up|down|left|right]`, `wait`, `stop`. Model-backed planning needs a configured provider, which is Phase 9 (BYOK). This keeps Phase 3 free of API keys and network code, exactly as decided for the phase.

## Exit criteria

- [ ] A text command such as "open Settings and search battery" completes on the reference device with a correct step log — pending: needs the device run.
- [x] No action executes without schema validation and safety-guard approval.
- [x] Cancellation stops execution within one step boundary (checked before every plan and every execute).
- [ ] Unit and instrumentation tests pass in CI — unit tests pass in CI; instrumentation tests are not in CI yet because the runner needs a device.
- [x] The step log never contains credentials: password nodes are dropped at snapshot time and the log only stores action summaries.
