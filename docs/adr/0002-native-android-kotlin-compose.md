# ADR-0002: Native Android with Kotlin and Jetpack Compose

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

The product needs screen capture, accessibility gestures, a foreground audio session, an overlay, and a battery-efficient UI. The reference alternative is porting a desktop Electron agent, which cannot access Android accessibility or media projection APIs.

## Decision

Build a native Android application in Kotlin with Jetpack Compose and Material 3. Use Coroutines and Flow for concurrency, Hilt for dependency injection, Room and DataStore for storage, and OkHttp or Ktor for networking.

## Consequences

- Full access to Android platform APIs and predictable performance on mid-range devices.
- No code reuse from desktop agent projects; the Android implementation is written from scratch.
- The team must maintain Android-specific expertise and follow platform lifecycle rules.
- Compose keeps UI state explicit and testable.

## Alternatives considered

- **Electron or web wrapper:** no accessibility control, no media projection, poor battery behavior.
- **Flutter:** capable UI toolkit, but platform service integration and gesture dispatch require more bridging.
- **React Native:** similar bridging cost and a heavier runtime for this use case.
