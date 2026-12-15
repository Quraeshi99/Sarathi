# Phase 3 — Agent Core (Text Mode)

**Status:** Not started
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

- [ ] Define sealed `AgentAction` types: tap, long press, swipe, scroll, type, key, open app, wait, ask user, done.
- [ ] Define `ActionPlan` with action, optional target, reason, and confidence.
- [ ] Implement strict JSON parsing that rejects unknown actions, missing fields, and wrong types.
- [ ] Implement coordinate and duration validation with configurable bounds.
- [ ] Add unit tests for every action type, malformed JSON, unknown actions, and boundary values.

### Accessibility service

- [ ] Declare the service with `BIND_ACCESSIBILITY_SERVICE` and a user-facing description.
- [ ] Implement service connection state exposed as `StateFlow`.
- [ ] Implement window node snapshot into a compact tree with text, content description, view id, bounds, and flags.
- [ ] Exclude password fields and protected nodes from the snapshot and mark them as blocked.
- [ ] Implement tap, long press, swipe, and scroll through `dispatchGesture`.
- [ ] Implement text entry through the focused editable node, with fallback to clipboard paste only when allowed.
- [ ] Implement global key actions: back, home, recents, enter, delete.
- [ ] Implement app launch by package with explicit intent and graceful failure.
- [ ] Add Robolectric tests for snapshot filtering and instrumentation tests for gesture dispatch.

### Safety guard

- [ ] Block actions when the active window is flagged secure or contains a protected field target.
- [ ] Require confirmation for send, purchase, delete, permission grant, and account-change intents.
- [ ] Enforce maximum steps, maximum duration, and maximum consecutive failures.
- [ ] Implement an immediate kill switch that cancels the loop and any in-flight gesture.
- [ ] Add unit tests for every block and confirmation rule.

### Agent runtime

- [ ] Define `ActionProvider` and `ConversationProvider` interfaces in `:core-model` or `:core-network`.
- [ ] Implement the agent loop: plan, validate, execute, observe, repeat.
- [ ] Persist each step with timestamp, action, result, and failure reason.
- [ ] Implement bounded retry with re-planning after a failed action.
- [ ] Implement cancellation through coroutine cancellation and the kill switch.
- [ ] Add a scripted mock provider that returns deterministic plans for tests.
- [ ] Add unit tests for success, retry, max-step termination, cancellation, and invalid plan handling.

### Text command UI

- [ ] Connect the assistant bar to the agent runtime with a text command.
- [ ] Render live step updates in the step log.
- [ ] Show a confirmation dialog for risky actions with approve and cancel.
- [ ] Show clear errors for missing accessibility, missing provider, and protected screens.
- [ ] Add Compose UI tests for command submission, step updates, and confirmation flow.

## Exit criteria

- A text command such as "open Settings and search battery" completes on the reference device with a correct step log.
- No action executes without schema validation and safety-guard approval.
- Cancellation stops execution within one second.
- Unit and instrumentation tests pass in CI.
- The step log never contains API keys or full screen text beyond what is necessary.
