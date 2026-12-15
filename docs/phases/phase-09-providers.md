# Phase 9 — Providers, BYOK and Credential Vault

**Status:** Not started
**Depends on:** Phase 8
**Outcome:** Users can configure any supported provider or custom endpoint, store keys securely, and keep login credentials in a local encrypted vault that the agent can use without ever exposing secrets to the model or provider.

## Deliverables

- Provider registry with capabilities and presets.
- Encrypted key storage backed by Android Keystore.
- Provider settings UI with validation and connection tests.
- Custom endpoint support with HTTPS enforcement and localhost exception.
- Local credential vault separate from memory and chat, with brokered fill and biometric gate.
- Model and voice selection independent for conversation and actions.

## Tasks

### Credential vault

- [ ] Define `CredentialEntry` metadata and `CredentialVault` interface in `:core-model`.
- [ ] Implement Keystore-backed AES-GCM vault storage in `:core-data`, separate from Room and DataStore.
- [ ] Add biometric or device-credential gate with `USE_BIOMETRIC`, failure limits, and lockout handling.
- [ ] Build the vault screen with add, edit, delete, lock, and clear-all; set `FLAG_SECURE` and confirm accessibility labels.
- [ ] Implement package and website domain binding per entry, with origin validation and cross-domain cancellation.
- [ ] Add `use_credential` intent schema with entry id, target, and field role; never include secret values in planner state.
- [ ] Implement brokered fill in the accessibility executor: user confirmation or limited session grant, direct field fill, buffer clearing, and no clipboard by default.
- [ ] Block vault fills from scheduled unattended runs and from untrusted prompt context.
- [ ] Exclude vault data from backup, logs, crash reporting, memory, chat history, and exports.
- [ ] Add unit and instrumentation tests for encryption, auth failure, domain mismatch, secret non-disclosure, cancel, and no-log guarantees.
- [ ] Document vault limitations and threat model in `SECURITY.md` and `PRIVACY.md`.

### Key storage

- [ ] Implement `SecretStore` using Android Keystore with AES-GCM and per-entry IVs.
- [ ] Store keys by provider identifier and never expose them to UI state or logs.
- [ ] Implement key rotation, deletion, and corruption recovery.
- [ ] Add unit and instrumentation tests for encryption, retrieval, deletion, and failure paths.
- [ ] Confirm keys are excluded from backups and from exported diagnostics.

### Provider registry

- [ ] Define `ProviderDescriptor` with id, name, capabilities, auth type, default models, and docs link.
- [ ] Register the initial providers: Gemini Live, OpenAI Realtime, OpenRouter, OpenAI-compatible custom endpoint.
- [ ] Implement capability checks so unsupported combinations are disabled with an explanation.
- [ ] Add a preset selector for common setups without forcing a default.
- [ ] Add tests for registry integrity and capability gating.

### Provider settings UI

- [ ] Build the provider list with configured state and last test result.
- [ ] Build the key entry screen with masked input, paste support, and save validation.
- [ ] Build the model and voice selection screens with searchable lists and custom model entry.
- [ ] Build the custom endpoint screen with URL, headers, model, and test request.
- [ ] Enforce HTTPS for custom endpoints except explicit localhost addresses.
- [ ] Add a connection test that reports latency and a clear error category.
- [ ] Add Compose UI tests for save, test, invalid key, and network failure.

### Routing

- [ ] Implement dual-brain routing: conversation provider and action provider configured independently.
- [ ] Implement single-model mode with an explicit warning about action accuracy.
- [ ] Resolve the active provider per task and fail closed when unconfigured.
- [ ] Record provider and model used for each session without recording keys.
- [ ] Add integration tests for routing, fallback, and unconfigured states.

- A user can store, edit, delete, and use a login credential without the secret appearing in any prompt, transcript, log, memory item, or provider request payload.
- Vault fills require confirmation or an explicit limited grant and fail closed on domain mismatch or unattended scheduling.

## Exit criteria

- A user can add, test, replace, and delete a key for every supported provider.
- Keys never appear in logs, UI state dumps, crash reports, or exports.
- Custom endpoints work against a local mock server over HTTPS or localhost.
- Switching providers takes effect for the next session without restart.
- Capability gaps are explained in the UI instead of failing silently.
