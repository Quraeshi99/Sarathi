# ADR-0005: MediaProjection for Screen Capture

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

The vision loop needs to see the screen. Android does not allow silent screen capture; any capture requires explicit user consent through MediaProjection.

## Decision

Use `MediaProjection` with an `ImageReader` to capture single frames on demand, inside a foreground service of type `mediaProjection` on Android 14 and later. Downscale and compress frames in memory, never write them to disk by default, and stop capture when the task ends, the screen locks, or the user stops.

## Consequences

- Legitimate, user-consented capture on all supported Android versions.
- A system consent dialog appears when a session starts; the token is not persisted across sessions.
- Protected screens return black frames and must be detected and reported, not retried.
- Foreground service declarations and store disclosures are required.
- Frame rate is intentionally low to control latency, cost, and battery.
