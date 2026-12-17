# Security Policy

## 1. Reporting a vulnerability

Report security issues privately through GitHub Security Advisories on this repository ("Report a vulnerability"). Do not open a public issue for vulnerabilities and do not include API keys, personal data, or screen captures in any report.

Include:

- A description of the issue and its impact.
- Steps to reproduce or a proof of concept.
- Affected version or commit.

This is a volunteer project. Reports are reviewed as capacity allows, and credit is given unless the reporter prefers otherwise.

## 2. Scope

In scope:

- The Sarathi Android application and its source code.
- API key storage, export, and logging paths.
- Permission handling, safety guard bypasses, and unintended data transmission.
- Overlay, accessibility, and media projection behavior.

Out of scope:

- Attacks that require a rooted device, a compromised operating system, or a malicious accessibility service with equal or higher privilege.
- Vulnerabilities in third-party model providers.
- Social engineering of the user.
- Missing features listed as out of scope in `docs/PRODUCT.md`.

## 3. Security model

| Asset | Control |
| --- | --- |
| API keys | Stored in Android Keystore-backed encrypted storage; never logged, included in diagnostics, or committed |
| Vault credentials | Separate Keystore-backed encrypted store outside Room/DataStore; biometric gate; never sent to providers, prompts, memory, logs, backups, or exports |
| Screen content | Processed in memory; on-disk frame caching disabled by default |
| Transcripts and memory | Local app-private storage; export only on explicit user action |
| Provider traffic | TLS only; cleartext permitted only for explicit localhost endpoints |
| Agent actions | Validated against the action schema and safety guard before execution |
| Session control | Visible foreground notification and always-available stop control |

The app has no backend, so there is no server-side attack surface owned by the project.

### Credential vault threat model and limitations

- Vault files and API keys are encrypted with AES-256-GCM keys held in Android Keystore under versioned aliases and written only to the app's no-backup directory with atomic replacement.
- Unlocking the vault requires biometric or device-credential authentication; repeated app-level failures trigger a local cool-down, and system lockout errors are mirrored into that cool-down.
- The vault screen sets `FLAG_SECURE`, and vault data is outside Room, DataStore, exports, prompts, memory, and transcripts.
- Protected against: casual device inspection, backup extraction, screenshot capture on the vault screen, and accidental exposure through provider requests or logs.
- Not protected against: a rooted or compromised device, a knowledgeable user who can unlock the phone, or a malicious accessibility service with equal or higher privilege. Secrets are still decrypted in process memory while a fill runs, so memory-dump attacks are out of scope.
- The brokered fill model refuses unattended runs, untrusted prompt contexts, target mismatches, and fills without user approval or a limited session grant; wiring into the accessibility executor is tracked in Phase 9.

## 4. Safety guard requirements

The following are security-relevant and must have tests:

- Reject unknown actions and out-of-bounds coordinates.
- Block interaction with protected fields, payment sheets, and system permission dialogs.
- Require confirmation before sending messages, making purchases, changing account settings, or deleting content.
- Enforce step and time budgets and honor the stop control immediately.
- Stop capture and microphone when a session ends, the app is killed, or permission is revoked.
- Run scheduled automations only on an unlocked device with required permissions, block financial, destructive, and account-changing actions unattended, and fail closed with a user-visible reason.
- Broker vault fills by entry id and verified package or domain with explicit user approval or a limited grant; never return secrets to the planner and cancel on target mismatch or unattended scheduling.

## 5. Dependency and release security

- Dependencies are pinned through the Gradle version catalog and reviewed for maintenance and permissions.
- Release APKs are signed with a keystore stored outside the repository; secrets are held in encrypted CI secrets.
- Release notes include SHA-256 checksums for published artifacts.
- No analytics, telemetry, or crash reporting SDK is included unless an ADR documents the decision and the privacy policy is updated.

## 6. Disclosure

Fix, release, and publish an advisory through GitHub Security Advisories. Reporters are credited in the advisory and changelog unless they ask not to be.
