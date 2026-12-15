# Phase 7 — Avatar System

**Status:** Not started
**Depends on:** Phase 6
**Outcome:** Two switchable avatars — a lightweight Orb and an animated 2D Character with lip-sync — driven by a single state machine in the app, live view, and overlay.

## Deliverables

- `AvatarRenderer` interface with Orb and Character implementations.
- Shared avatar state machine: idle, listening, thinking, speaking, acting, error.
- Orb renderer in Compose Canvas with no bitmap assets.
- 2D Character rig with presets, blinking, expressions, and amplitude-driven lip-sync.
- Avatar picker and persistence.
- Fallback to the Orb when Character assets fail.

## Tasks

### State machine

- [ ] Define `AvatarState` and `AvatarEvent` as sealed types.
- [ ] Implement a reducer that maps session, audio, and agent events to avatar state.
- [ ] Add unit tests for every transition and invalid transition handling.
- [ ] Expose state as `StateFlow` from a single session-scoped holder.
- [ ] Ensure state resets to idle on session end and process restart.

### Orb

- [ ] Implement idle pulse animation with configurable amplitude and period.
- [ ] Implement listening state with a waveform ring driven by microphone level.
- [ ] Implement thinking state with a rotating arc.
- [ ] Implement speaking state with playback amplitude pulse.
- [ ] Implement acting state with an orbiting dot and error state with a red flash and icon.
- [ ] Add a reduce-motion variant that keeps state changes but removes ambient loops.
- [ ] Add Compose tests for state rendering and a performance check under 3% CPU.

### Character

- [ ] Choose the animation format (vector or Rive) and record the decision in an ADR.
- [ ] Build one rig with interchangeable parts: skin tone, hair, outfit, background.
- [ ] Implement four presets per part with a live preview editor.
- [ ] Implement blink timing with randomized intervals.
- [ ] Implement lip-sync from the playback amplitude envelope at 30 fps.
- [ ] Implement expressions for listening, thinking, speaking, acting, and error.
- [ ] Keep character assets under 8 MB and measure APK size impact.
- [ ] Implement automatic fallback to the Orb if assets fail to load.

### Integration

- [ ] Add the avatar picker screen with two large cards and instant switching.
- [ ] Render the avatar in the chat, live session, and overlay at the specified sizes.
- [ ] Announce avatar state to screen readers.
- [ ] Persist the selected avatar and presets.
- [ ] Add UI tests for switching, persistence, and fallback.

## Exit criteria

- Both avatars render smoothly on the reference device and the minimum-tier device.
- Lip-sync follows played audio with no visible drift.
- Switching avatars takes effect immediately without restarting a session.
- Asset failure falls back to the Orb without a user-visible error.
- APK size remains within the Phase 11 budget after avatar assets are added.
