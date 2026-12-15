# Phase 2 — Onboarding and Shell UI

**Status:** Not started
**Depends on:** Phase 1
**Outcome:** A first-run onboarding wizard, permission checklist, settings shell, and the home assistant bar, all persisting choices locally.

## Deliverables

- Onboarding flow: welcome, providers, permissions, avatar, ready.
- Home screen with assistant bar and empty conversation state.
- Settings shell with all sections from `docs/DESIGN.md`.
- DataStore-backed settings repository.
- Permission status detection and deep links to Android settings.

## Tasks

### Settings foundation

- [ ] Define `AssistantProfile` in `:core-model`: assistant name, role, tone, custom instructions, and user preferred name.
- [ ] Define `UserSettings` model: provider choices, model names, voice, avatar type, assistant profile, onboarding completion, safety limits.
- [ ] Implement `SettingsRepository` backed by DataStore with `Flow` observation for settings and assistant profile.
- [ ] Add unit tests for defaults, updates, missing profile fallback, and corrupt-data recovery.
- [ ] Store onboarding completion and skip any completed step on relaunch.

### Onboarding

- [ ] Build Welcome screen explaining capabilities and limits with a Get started action.
- [ ] Build Personalize step for assistant name, assistant role, tone, and user preferred name; all fields optional and skippable.
- [ ] Build voice provider selection step with provider cards and a Configure later option.
- [ ] Build action provider selection step with the same structure.
- [ ] Build permissions checklist showing live status for accessibility, microphone, notifications, overlay, and screen capture.
- [ ] Add a button per permission that opens the correct Android settings screen or system dialog.
- [ ] Build avatar selection step defaulting to the Orb with Character as the second option.
- [ ] Build Ready screen with a sample command and a Finish action.
- [ ] Persist each step and allow going back without losing selections.
- [ ] Add Compose UI tests for the wizard navigation and state persistence.

### Home and shell

- [ ] Implement root navigation with Home, Live, Memory, and Settings destinations.
- [ ] Build the assistant bar with text input, push-to-talk placeholder, and send/stop states.
- [ ] Build the empty conversation state with suggested commands.
- [ ] Build the step log component with ordered entries and status icons.
- [ ] Add string resources for all visible text and add Hindi translations for existing strings.
- [ ] Ensure all interactive elements meet 48 dp touch targets and content descriptions.

### Settings

- [ ] Build the Settings shell with sections: Assistant identity, Providers and keys, Models and voices, Avatar, Scheduled tasks, Safety limits, Privacy and data, About.
- [ ] Build Assistant identity settings screen editing the assistant profile with live preview and save.
- [ ] Add placeholder destinations for sections delivered in later phases.
- [ ] Add an About screen with version, license, and source link.
- [ ] Add unit tests for settings view models and UI tests for section navigation and profile persistence.

## Exit criteria

- A new user can finish onboarding in under two minutes without granting any permission.
- Settings and the assistant profile survive process death and app restart.
- Text-only mode remains usable with all permissions denied.
- All screens have previews and accessibility labels.
- CI is green and manual smoke test passes on the reference device.
