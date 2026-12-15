# Testing Strategy

## 1. Goals

- Prove that agent actions are safe, bounded, and observable.
- Catch regressions in parsing, validation, and execution before release.
- Keep manual testing focused on Android framework behavior that cannot be automated reliably.

## 2. Test pyramid

| Level | Scope | Tooling | Runs |
| --- | --- | --- | --- |
| Unit | Pure Kotlin: schema validation, safety rules, planning, parsing, state reducers | JUnit 5, Kotest assertions, Turbine | Every commit |
| Integration (JVM) | Repositories, Room, DataStore, provider adapters with mock servers | Robolectric, MockWebServer | Every commit |
| UI | Compose screens, navigation, state rendering | Compose UI test | Every pull request |
| Instrumented | Accessibility service, media projection, overlay, audio | AndroidX Test, UIAutomator | Phase completion and release |
| Manual | Real devices, OEM behavior, permission flows | Device matrix below | Phase completion |

## 3. Required coverage per area

| Area | Required tests |
| --- | --- |
| Action schema | Valid actions parse; unknown or malformed actions are rejected |
| Safety guard | Password fields, payment sheets, out-of-bounds coordinates, step budget, kill switch |
| Agent loop | Success path, retry after failed action, max-step termination, user cancellation |
| Accessibility executor | Gesture dispatch results, node resolution fallbacks |
| Screen capture | Downscale correctness, secure-screen detection, stop on task end |
| Live session | Session start and stop, microphone release, reconnection, error surfacing |
| Provider adapters | Request shape, streaming parse, auth failure, rate limit, timeout |
| Memory | Session persistence, summarization, deletion, export |
| Persona and context | Assistant name, role, tone, user profile injection, token budget truncation, side-thread isolation |
| Threads | Main and side chat creation, switching, search, merge audit, deletion |
| Scheduler | Recurrence and time zone math, pause and resume, reminder delivery, unlocked-device check, blocked unattended actions |
| Credential vault | Encryption, biometric gate, domain and package binding, secret non-disclosure, cancelled fills, no-log guarantees |
| Avatar | State transitions, fallback to Orb on asset failure |

## 4. Test data rules

- Never use real user data, real transcripts, or real API keys in tests.
- Fixtures live under `src/test/resources` and contain synthetic screens and commands.
- Screenshots used for vision tests are synthetic UI mockups, not real app captures.

## 5. Device matrix

| Tier | Device | Android | Purpose |
| --- | --- | --- | --- |
| Reference | iQOO Z9x / Dimensity 7300, 8 GB | 16 | Primary development target |
| Minimum | 4 GB RAM device | 8.0 (API 26) | Compatibility floor |
| Recommended | Mid-range 6 GB device | 13 | Typical user experience |
| OEM stress | Aggressive battery manager device | 14+ | Background survival, permission revocation |

Emulators cover API 26, 30, 33, and 36 for UI tests. Instrumented service tests require a physical device.

## 6. Manual test script per release

1. Fresh install, complete onboarding with each avatar option.
2. Grant and revoke accessibility; verify graceful degradation.
3. Grant and revoke screen capture mid-task.
4. Run: open an app, search, type, scroll, go back.
5. Run a task on a `FLAG_SECURE` screen; verify a clear message instead of a black screenshot.
6. Enable airplane mode mid-task; verify a readable error and recovery.
7. Rotate the device during a live session.
8. Kill the app from recents during a task; verify no microphone or projection leak.
9. Verify overlay stop control works during an action.
10. Verify memory deletion removes sessions and summaries.
11. Schedule a one-time reminder two minutes ahead; verify delivery, notification actions, and history entry.
12. Schedule an unattended automation; verify it fails closed with a clear reason when the screen is locked or permissions are missing.
13. Switch between main and side chat; verify context isolation and explicit merge confirmation.
14. Save a test credential in the vault, fill it into a test login form after confirmation, and verify the secret never appears in chat, memory, logs, or screen capture.
15. Attempt a vault fill on a mismatched domain and during a locked screen; verify both are cancelled.

## 7. Regression policy

- Every fixed bug gets a test that fails before the fix.
- Flaky tests are quarantined and fixed within the same phase; they are never silently skipped.
- Test coverage of `core-model` and safety logic must not decrease.

## 8. Reporting

Test results are recorded in the phase file with the date, device, and outcome. Failures are reported with reproduction steps and logs that contain no user data or secrets.
