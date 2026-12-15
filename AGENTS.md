# AGENTS.md

Operating rules for AI agents and automated contributors working in the Sarathi repository.

Read this file completely before making any change. When in doubt, stop and ask instead of guessing.

## 1. Source of truth

1. Read `README.md` and the relevant documents in `docs/` before touching code.
2. The current phase and task list live in `docs/phases/`. Work only on tasks that are in scope for the current phase unless explicitly instructed otherwise.
3. Architecture decisions are recorded in `docs/adr/`. If an implementation needs to diverge from an ADR, stop and propose a new ADR first.
4. `docs/ARCHITECTURE.md` defines the module boundaries. Do not create cross-module dependencies that violate them.

## 2. Language and tone

- All documentation, code comments, commit messages, issue and PR text must be in **English**.
- Be precise and professional. No emojis in documentation, code, commits, or identifiers.
- User-facing strings are localized resources, never hardcoded in Kotlin files.

## 3. Scope and change discipline

- Prefer small, focused commits that map to a single task.
- Do not mix refactoring with feature work in the same commit.
- Do not modify files outside the stated task scope.
- Ask before any destructive or irreversible action: deleting files, rewriting history, rotating secrets, changing dependencies wholesale, or altering release configuration.
- Never commit secrets, API keys, keystores, `local.properties`, or `.env` files.
- Never print, log, or paste secret values (API keys, tokens, passwords) in terminal output, logs, code, or documentation.

## 4. Phase and task workflow

1. Pick the next unchecked task in the current phase file.
2. Implement it with tests.
3. Update the task checkbox in `docs/phases/` in the same commit.
4. Update the status section of the phase file if needed.
5. Run the required checks for the changed module before committing.
6. Commit using Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`, `chore:`, `ci:`).

Every phase ends with a short parity review: confirm that every deliverable in the phase file is satisfied and that the definition of done in `docs/DEVELOPMENT.md` is met.

## 5. Code quality standards

### Kotlin and Android

- One public top-level class or interface per file, named after the file.
- Prefer immutable data classes, sealed hierarchies (interfaces or sealed classes), and exhaustive `when` expressions.
- Keep functions small and single-purpose. No function longer than roughly 40 lines without justification.
- No blocking calls on the main thread. Use structured concurrency with `CoroutineScope` and `Flow`.
- No global mutable state. Dependencies are injected through Hilt.
- No hardcoded values: dimensions, strings, colors, URLs, timeouts, and limits belong in design tokens, resources, or configuration objects.
- UI follows unidirectional data flow: ViewModel exposes immutable `StateFlow<UiState>`, receives events through explicit functions.
- Accessibility services, media projection, and overlay code live in dedicated modules and communicate through interfaces, never directly with UI code.
- Every new public function has KDoc explaining purpose, parameters, and failure modes.
- Handle errors explicitly. Never swallow exceptions with empty catch blocks.
- Do not add an Android permission without updating `docs/POLICY_NOTES.md` and justifying it.

### Naming

- Modules: `feature-*`, `core-*`, `service-*`.
- Package root: `com.quraeshi.sarathi`.
- Tests: `Given...When...Then` behavioral names or descriptively named unit test methods.
- Resources: `snake_case` with type prefixes as required by Android.

### Security and privacy

- API keys and tokens are stored only in Android Keystore-backed encrypted storage.
- Never log user screen content, transcripts, or API keys.
- Screen capture and microphone usage require an active, visible foreground service and a one-tap stop.
- Risky actions (purchases, payments, account changes, sending messages) must be confirmed by the user before execution.
- No analytics, crash reporting, or telemetry SDK is added without an explicit decision and documentation update.

## 6. Testing

- New logic requires unit tests covering happy path, boundaries, invalid inputs, and failures.
- Services interacting with Android framework APIs require interface boundaries and Robolectric or instrumentation tests where practical.
- Bug fixes start with a failing test whenever reproducible.
- Do not delete or disable tests to make a change pass.

## 7. Dependencies

- Prefer platform APIs and stable AndroidX libraries.
- Add a dependency only when it solves a documented problem. Record significant additions in the relevant ADR or PR description.
- Keep the APK size and permission footprint minimal: avoid large 3D or ML runtimes on device unless justified.

## 8. Git workflow

- Default branch is `main`.
- Work on short-lived branches: `feature/phase-NN-short-name`, `fix/short-name`, `docs/short-name`.
- Rebase or merge `main` before opening a pull request.
- Never force-push `main`. Never rewrite shared history without approval.
- Commit messages: imperative mood, concise subject under 72 characters, optional body explaining why.

## 9. Definition of done

A task is done only when:

- The implementation matches the task description and the architecture documents.
- Tests are added and pass.
- The project builds from a clean checkout.
- Documentation and task checkboxes are updated.
- No new warnings, secrets, hardcoded values, or unhandled errors are introduced.
- Changes are committed and, for phase completion, pushed to the remote.

## 10. Reporting

When reporting work, state facts only:

- What was changed and where.
- What was verified (commands and results).
- What remains open or unverified.
- Never claim a result that was not actually observed.
