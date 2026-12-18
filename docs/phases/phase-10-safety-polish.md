# Phase 10 — Safety, Privacy, and Polish

**Status:** In progress — safety hardening, prompt-injection mitigation, live accessibility pre-flight, privacy audit and the data-flow settings screen are implemented and unit-tested. Device-only checks (TalkBack, font scaling, performance, battery, manual test script) and remaining localization are open.
**Depends on:** Phase 9
**Outcome:** A hardened beta candidate with complete guard rails, redaction, localization, accessibility, performance, and documentation.

## Deliverables

- Completed safety guard coverage and red-team results.
- Privacy controls and data-flow audit.
- Full localization for English and Hindi.
- Accessibility audit and fixes.
- Performance and battery pass.
- Updated documentation and changelog.

## Tasks

### Safety

- [x] Enumerate every risky action class and confirm a confirmation or block rule exists. *`RiskyIntent` covers sending, money and checkout, destructive and removal actions, install/uninstall, permissions, account and sign-in changes, calling, recording, reporting, blocking and factory reset. Password fields and secure windows are blocked; taps and swipes validate coordinate bounds.*
- [x] Add a pre-flight check that refuses to run when accessibility or projection is missing. *`HomeViewModel` re-checks live accessibility state before running, `AgentRunner` refuses when `AgentAvailability` reports unavailable, and scheduled automations stay gated by `ScheduledAutomationGate`. Projection is not used yet because vision is not implemented; pre-flight must be extended with the capture permission when Phase 4 lands.*
- [ ] Add an emergency stop accessible from the notification, overlay, and app. *The app stop control and global `AgentCancellation` exist. Overlay and in-session notifications belong to Phases 5–6 and are not built yet.*
- [ ] Add a task history view showing what was done and how to undo user-visible effects where possible. *Persisted step records and conversation History exist; a dedicated task-history screen with undo is not implemented.*
- [x] Run an adversarial review of prompt injection through screen content and add mitigations. *`ScreenContentGuard` collapses and caps labels, strips zero-width and delimiter characters, flags injection-like text, and wraps provider-facing screen text in an explicit untrusted-data envelope; the deterministic planner never treats screen text as instructions.*
- [x] Add tests for injection attempts, confirmation bypass, coordinate abuse, and step-budget evasion. *Covered in `ScreenContentGuardTest`, `DefaultSafetyGuardTest`, `AgentRunnerTest`, `ActionParserTest` and `ActionValidatorTest`, including time-budget exhaustion and missing-accessibility pre-flight.*
- [x] Record findings and resolutions in the phase file. *See Findings below.*

### Privacy

- [x] Audit every network call and confirm it goes only to the configured provider. *Today the only network call is `HttpProviderConnectionTester`: `GET {baseUrl}/models` with the key only in the auth header. No provider adapters or other HTTP clients exist yet.*
- [x] Confirm no analytics, telemetry, or third-party SDK transmits data. *Version catalog and manifests contain no analytics, ads, or crash-reporting SDK; dependencies are AndroidX, Hilt, OkHttp and kotlinx-serialization.*
- [x] Verify frame, audio, and transcript persistence settings match `PRIVACY.md`. *Current code neither captures nor persists audio or screen frames; transcripts and memory are stored locally in app-private storage and redacted on write.*
- [x] Add a data-flow screen in settings summarizing what leaves the device. *Settings > What leaves your phone (`DataFlowScreen`) explains provider traffic, local-only data, manual exports, vault guarantees and the absence of telemetry, in English and Hindi.*
- [x] Verify backup exclusion for keys and sensitive databases. *`allowBackup="false"` is set with no backup rules; keys and vault files live under `noBackupFilesDir/secrets`; Room and DataStore are app-private.*
- [x] Update `PRIVACY.md` and `docs/POLICY_NOTES.md` for any change.

### Accessibility and localization

- [ ] Run TalkBack through onboarding, home, live, overlay, memory, and settings. *Needs a physical device; not available on the build host.*
- [ ] Fix focus order, labels, and state announcements. *Pending the TalkBack pass.*
- [ ] Verify contrast, touch targets, and font scaling at 200%. *Needs a physical device.*
- [ ] Extract all remaining hardcoded strings and add Hindi translations. *New data-flow strings are in both English and Hindi. Earlier Phase 9 provider/vault strings and several planner/accessibility messages still need Hindi coverage.*
- [ ] Add a locale switch that follows the system by default. *The app follows the system locale only; no in-app locale override exists.*

### Performance and quality

- [ ] Measure cold start, frame capture, planning overhead, overlay latency, and live session memory against budgets. *Needs a physical device and the later live/vision phases.*
- [ ] Profile battery during a 10-minute live session and document results. *Live sessions are not implemented yet.*
- [ ] Reduce APK size to the agreed budget and record the breakdown.
- [ ] Resolve all lint, Detekt, and compiler warnings or document accepted exceptions. *Detekt and Spotless pass; fixed the serialization opt-in and redundant `Json` warnings. Android Lint and the remaining compiler warning audit are still open.*
- [ ] Run the full manual test script on the device matrix. *Not possible on the build host.*

## Findings and resolutions

- **Prompt injection through screen labels:** a malicious app could put instruction-like text in labels that later reaches a model. Resolution: `ScreenContentGuard` normalizes labels to one line, removes zero-width and delimiter sequences, caps length, detects injection-like phrases for tests/logging, and `ScreenSnapshot.toPromptText()` wraps all screen text as untrusted data. The rule-based planner never executes instructions from screen text. Residual risk: provider prompt adapters must use `toPromptText()` and keep the untrusted policy statement when they are added.
- **Coordinate abuse:** negative or oversized coordinates could bypass UI targets. Resolution: the action parser/validator already reject them, and `DefaultSafetyGuard` now also rejects out-of-bounds tap targets and swipe endpoints as defense in depth.
- **Risk keyword coverage:** added money/UPI, destructive, install/uninstall, permissions, auth, call/record, report/block and factory reset keywords with tests for both risky and safe labels.
- **Confirmation bypass:** verified that risky actions without an approving gate are denied and never reach the executor; protected screens and password fields block before planning.
- **Budget evasion:** verified step limit, time limit and consecutive-failure limit stop the loop; added a test where a planner keeps returning actions until the time budget stops it.
- **Missing accessibility:** Home checks live availability before starting, and `AgentRunner` refuses through `AgentAvailability` so scheduled or direct callers cannot reach the planner or executor while the service is off.
- **Open residuals:** overlay/notification emergency stop, dedicated task history with undo, Hindi coverage for Phase 9 strings, accessibility/vault executor wiring, and all device-side checks remain tracked above.

## Exit criteria

- All safety tests pass and the adversarial review has no unresolved high-severity finding.
- Privacy documentation matches observed behavior.
- TalkBack and font scaling pass on the reference device.
- Performance and battery results are within budget or explicitly accepted with rationale.
- CI is green and the release candidate installs cleanly.
