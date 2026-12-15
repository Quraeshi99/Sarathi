# Phase 6 — Overlay Assistant

**Status:** Not started
**Depends on:** Phase 5
**Outcome:** A floating assistant that can be invoked from any app, shows progress, and always exposes a working stop control.

## Deliverables

- Overlay permission flow and service.
- Draggable, edge-snapping bubble with expandable card.
- Cross-app invocation through the bubble and an optional quick settings tile.
- Stop control that works during actions and live sessions.
- Overlay behavior rules for secure screens and system UI.

## Tasks

### Permission and service

- [ ] Add the overlay permission step with a clear explanation and a deep link to settings.
- [ ] Implement the overlay foreground service with lifecycle tied to the user's toggle.
- [ ] Restore the overlay after process death only if the user had enabled it.
- [ ] Hide the overlay on secure screens and during system permission dialogs.
- [ ] Add a settings toggle, bubble size, and edge preference persisted in DataStore.

### Bubble and card

- [ ] Build the collapsed bubble with avatar thumbnail and state color.
- [ ] Implement drag with edge snapping and safe-area awareness.
- [ ] Build the expanded card with current step, transcript snippet, and stop button.
- [ ] Ensure the bubble never covers the navigation bar, keyboard, or critical system controls.
- [ ] Add reduce-motion support and content descriptions.
- [ ] Add Compose UI tests for drag, snap, expand, and collapse.

### Invocation

- [ ] Wire bubble tap to open a command input or start push-to-talk.
- [ ] Add an optional quick settings tile to toggle the overlay.
- [ ] Ensure invocation from a third-party app starts a task with that app's package as context.
- [ ] Handle overlay permission revocation while running and degrade to in-app mode.
- [ ] Add instrumentation tests for overlay lifecycle and stop behavior.

### Stop and safety

- [ ] Make the stop control cancel the agent loop, gestures, live audio, and screen capture.
- [ ] Show a confirmation when stopping would leave a task partially complete.
- [ ] Add a haptic and visual acknowledgement on stop.
- [ ] Verify stop works during a gesture, during audio playback, and while the screen is rotating.
- [ ] Document overlay limitations in `docs/POLICY_NOTES.md`.

## Exit criteria

- The overlay can start a task from a third-party app and stop it at any point.
- The stop control is reachable in under one tap and never obscured.
- Secure screens and permission dialogs hide the overlay automatically.
- No overlay window leaks after the service stops or the app is killed.
- Accessibility labels and touch targets pass review.
