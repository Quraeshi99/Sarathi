# ADR-0004: Accessibility Service for Device Control

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Sarathi must tap, scroll, type, and launch apps in third-party applications. Android offers no public API for arbitrary UI automation without either accessibility services, root, or device-owner provisioning.

## Decision

Use an `AccessibilityService` for screen reading and gesture dispatch. Prefer semantic node targeting (text, content description, view id) over raw coordinates, fall back to coordinates only when necessary, and perform gestures through `dispatchGesture`. The service is active only during a user-initiated task and is fully usable without accessibility in text-only mode.

## Consequences

- Works on unrooted retail devices without special provisioning.
- The user must enable the service manually in Android settings; the app cannot do it.
- Protected fields, `FLAG_SECURE` screens, and system dialogs remain inaccessible by design.
- Google Play review is strict for accessibility-based automation; distribution starts with GitHub Releases.
- Every new gesture capability requires a safety review and tests.
