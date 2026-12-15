# Phase 9 — Providers and BYOK

**Status:** Not started
**Depends on:** Phase 8
**Outcome:** Users can configure any supported provider or a custom OpenAI-compatible endpoint, store keys securely, test connectivity, and switch models without reinstalling.

## Deliverables

- Provider registry with capabilities and presets.
- Encrypted key storage backed by Android Keystore.
- Provider settings UI with validation and connection tests.
- Custom endpoint support with HTTPS enforcement and localhost exception.
- Model and voice selection independent for conversation and actions.

## Tasks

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

## Exit criteria

- A user can add, test, replace, and delete a key for every supported provider.
- Keys never appear in logs, UI state dumps, crash reports, or exports.
- Custom endpoints work against a local mock server over HTTPS or localhost.
- Switching providers takes effect for the next session without restart.
- Capability gaps are explained in the UI instead of failing silently.
