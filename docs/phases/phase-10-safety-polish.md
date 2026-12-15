# Phase 10 — Safety, Privacy, and Polish

**Status:** Not started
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

- [ ] Enumerate every risky action class and confirm a confirmation or block rule exists.
- [ ] Add a pre-flight check that refuses to run when accessibility or projection is missing.
- [ ] Add an emergency stop accessible from the notification, overlay, and app.
- [ ] Add a task history view showing what was done and how to undo user-visible effects where possible.
- [ ] Run an adversarial review of prompt injection through screen content and add mitigations.
- [ ] Add tests for injection attempts, confirmation bypass, coordinate abuse, and step-budget evasion.
- [ ] Record findings and resolutions in the phase file.

### Privacy

- [ ] Audit every network call and confirm it goes only to the configured provider.
- [ ] Confirm no analytics, telemetry, or third-party SDK transmits data.
- [ ] Verify frame, audio, and transcript persistence settings match `PRIVACY.md`.
- [ ] Add a data-flow screen in settings summarizing what leaves the device.
- [ ] Verify backup exclusion for keys and sensitive databases.
- [ ] Update `PRIVACY.md` and `docs/POLICY_NOTES.md` for any change.

### Accessibility and localization

- [ ] Run TalkBack through onboarding, home, live, overlay, memory, and settings.
- [ ] Fix focus order, labels, and state announcements.
- [ ] Verify contrast, touch targets, and font scaling at 200%.
- [ ] Extract all remaining hardcoded strings and add Hindi translations.
- [ ] Add a locale switch that follows the system by default.

### Performance and quality

- [ ] Measure cold start, frame capture, planning overhead, overlay latency, and live session memory against budgets.
- [ ] Profile battery during a 10-minute live session and document results.
- [ ] Reduce APK size to the agreed budget and record the breakdown.
- [ ] Resolve all lint, Detekt, and compiler warnings or document accepted exceptions.
- [ ] Run the full manual test script on the device matrix.

## Exit criteria

- All safety tests pass and the adversarial review has no unresolved high-severity finding.
- Privacy documentation matches observed behavior.
- TalkBack and font scaling pass on the reference device.
- Performance and battery results are within budget or explicitly accepted with rationale.
- CI is green and the release candidate installs cleanly.
