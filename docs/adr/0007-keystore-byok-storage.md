# ADR-0007: Keystore-Backed BYOK Key Storage

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Users supply their own provider API keys. A leaked key can incur financial cost and expose account data. Plain SharedPreferences or a local database is not acceptable.

## Decision

Store API keys in Android Keystore-backed AES-GCM encrypted storage. Keys are addressed by provider identifier, never exposed to UI state, never logged, and excluded from backup and diagnostics export. Deleting a key removes both the ciphertext and any cached material.

## Consequences

- Keys are protected at rest by hardware-backed keys where the device supports it.
- Keys are lost when the app is uninstalled or the Keystore entry is invalidated, requiring re-entry.
- Custom endpoints with header-based auth use the same store.
- Backup and export paths must be tested to prove exclusion.
- Users cannot view a stored key after saving; they can only replace or delete it.
