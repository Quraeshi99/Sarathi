# ADR-0008: Avatar Strategy — Orb and 2D Character

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

The product promises a personal assistant with a visible presence, but APK size, battery, and device range constrain how much rendering is acceptable. Full 3D avatars require a heavy runtime and a rigged model, and AI-generated avatars add another pipeline.

## Decision

Ship two avatars in the first release:

1. **Orb** — a Compose Canvas sphere with six states, no bitmap assets, default.
2. **2D Character** — a single vector or Rive rig with interchangeable parts, blinking, expressions, and amplitude-driven lip-sync, with four presets per part.

Both implement one `AvatarRenderer` interface and share one state machine. If character assets fail, the app falls back to the Orb without an error. Photo-based and AI-generated avatars are deferred to a later phase.

## Consequences

- Small APK impact and predictable performance on low-end devices.
- Lip-sync is amplitude-based, not phoneme-accurate; acceptable for a companion avatar.
- A 3D avatar would require a separate ADR and a size and performance budget review.
- The avatar picker and persistence are simple and testable.
