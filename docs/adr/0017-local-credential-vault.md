# ADR-0017: Local Credential Vault with Brokered Fill

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

The assistant can automate logins in apps and browsers, but users must never be asked to paste passwords into chat, and secrets must never reach the AI provider. Storing plaintext credentials or putting them in memory/Room would violate the privacy model.

## Decision

Build a local credential vault separate from memory and chat:

- Secrets are encrypted at rest with Android Keystore-backed AES-GCM and never stored in Room memory tables, DataStore, logs, transcripts, notifications, or exports.
- Vault access requires biometric or device-credential authentication (with `USE_BIOMETRIC`), and the vault UI uses `FLAG_SECURE`.
- The agent never receives a secret. It can request `use_credential` with an entry id, target package or domain, and field role. The safety guard verifies package/domain binding and explicit user confirmation, then the accessibility service fills the field directly from the vault.
- Unattended scheduled runs and prompt-injected instructions cannot trigger vault fills.
- Credentials are excluded from cloud backup, and export is disabled by default; if added later it must be an encrypted, user-initiated export with a new ADR.

## Consequences

- Users can let the assistant sign in without exposing passwords to the model, provider, chat history, or memory.
- Android accessibility limitations still apply to password fields and system dialogs; some apps may block automated fill and require manual login.
- Biometric prompt flows add friction; per-session approval can reduce repeated prompts while keeping scope limited.
- A compromised or rooted device, a malicious accessibility service, or a malicious keyboard remains outside the threat model and must be documented honestly.
- The vault adds `USE_BIOMETRIC` to the permission list and requires dedicated security tests.
