# Phase 9 — Providers, BYOK and Credential Vault

**Status:** In progress — provider registry, encrypted key storage, provider configuration UI, routing resolution, encrypted vault model/storage/broker and vault UI are implemented and covered by JVM unit tests. Provider adapters, executor wiring for vault fills, and on-device verification remain open.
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

- [x] Define `CredentialEntry` metadata and `CredentialVault` interface in `:core-model`.
- [x] Implement Keystore-backed AES-GCM vault storage in `:core-data`, separate from Room and DataStore.
- [x] Add biometric or device-credential gate with `USE_BIOMETRIC`, failure limits, and lockout handling.
- [x] Build the vault screen with add, edit, delete, lock, and clear-all; set `FLAG_SECURE` and add content descriptions for icon actions.
- [x] Implement package and website domain binding per entry, with origin validation and cross-domain cancellation in `CredentialPolicy` and `CredentialBroker`.
- [x] Add `use_credential` intent schema with entry id, target, and field role; never include secret values in planner state.
- [ ] Implement brokered fill in the accessibility executor: user confirmation or limited session grant, direct field fill, buffer clearing, and no clipboard by default. *The model-level broker and fail-closed rules exist; the accessibility executor does not yet invoke them.*
- [x] Block vault fills from scheduled unattended runs and from untrusted prompt context in `CredentialBroker`.
- [x] Exclude vault data from backup, logs, crash reporting, memory, chat history, and exports.
- [ ] Add unit and instrumentation tests for encryption, auth failure, domain mismatch, secret non-disclosure, cancel, and no-log guarantees. *JVM unit tests cover vault encryption round trips, corruption recovery, domain mismatch, secret non-disclosure, broker denials, and lockout. Compose UI tests for the vault screen compile only and still need a run on a device; instrumented Keystore tests are not written yet.*
- [x] Document vault limitations and threat model in `SECURITY.md` and `PRIVACY.md`.

### Key storage

- [x] Implement `SecretStore` using Android Keystore with AES-GCM and per-entry IVs.
- [x] Store keys by provider identifier and never expose them to UI state or logs.
- [x] Implement key rotation, deletion, and corruption recovery.
- [ ] Add unit and instrumentation tests for encryption, retrieval, deletion, and failure paths. *JVM tests cover `FileSecretStore` with AES-GCM and the repository; instrumentation tests against the real Android Keystore are pending on-device verification.*
- [x] Confirm keys are excluded from backups and from exported diagnostics.

### Provider registry

- [x] Define `ProviderDescriptor` with id, name, capabilities, auth type, default models, and docs link.
- [x] Register the initial providers: Gemini Live, OpenAI Realtime, OpenRouter, OpenAI, Gemini, Anthropic, and OpenAI-compatible custom endpoint.
- [x] Implement capability checks so unsupported combinations are disabled with an explanation.
- [x] Add a preset selector for common setups without forcing a default.
- [x] Add tests for registry integrity and capability gating.

### Provider settings UI

- [x] Build the provider list with configured state and last test result.
- [x] Build the key entry screen with masked input, paste support, and save validation.
- [ ] Build the model and voice selection screens with searchable lists and custom model entry. *Default model chips, custom model text entry, and voice display are implemented; searchable model discovery remains for the provider adapter slice.*
- [ ] Build the custom endpoint screen with URL, headers, model, and test request. *URL, HTTPS/localhost policy, and connection test are implemented; editable custom headers and model discovery are not yet exposed.*
- [x] Enforce HTTPS for custom endpoints except explicit localhost addresses.
- [x] Add a connection test that reports latency and a clear error category.
- [ ] Add Compose UI tests for save, test, invalid key, and network failure. *Compile-only Compose UI tests are added for provider list and key dialog; they need a device run and broader failure-path coverage.*

### Routing

- [x] Implement dual-brain routing: conversation provider and action provider configured independently.
- [x] Implement single-model mode with an explicit warning about action accuracy.
- [x] Resolve the active provider per task and fail closed when unconfigured.
- [ ] Record provider and model used for each session without recording keys.
- [x] Add integration tests for routing, fallback, and unconfigured states.

### Acceptance checks

- A user can store, edit, delete, and use a login credential without the secret appearing in any prompt, transcript, log, memory item, or provider request payload. *Storage and broker guarantees are implemented and unit-tested; runtime executor fill is still pending.*
- Vault fills require confirmation or an explicit limited grant and fail closed on domain mismatch or unattended scheduling. *Enforced in `CredentialBroker`; executor integration pending.*

## Verification notes

- JVM unit tests added in `:core-model`, `:core-data`, and `:feature-settings` for provider registry, routing, endpoint validation, encrypted secret/vault storage, provider config persistence, HTTP connection testing, and all three settings ViewModels.
- Android instrumentation and Compose UI tests compile in this environment but cannot run without an emulator or device; they must be verified on a phone before release.
- Provider adapters that actually call models are not part of this slice; routing and settings are ready for them.

## Exit criteria

- A user can add, test, replace, and delete a key for every supported provider.
- Keys never appear in logs, UI state dumps, crash reports, or exports.
- Custom endpoints work against a local mock server over HTTPS or localhost.
- Switching providers takes effect for the next session without restart.
- Capability gaps are explained in the UI instead of failing silently.
