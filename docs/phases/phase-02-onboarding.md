# Phase 2 — Onboarding and Shell UI

**Status:** Complete (device smoke test pending)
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

- [x] Define `AssistantProfile` in `:core-model`: assistant name, role, tone, custom instructions, and user preferred name.
- [x] Define `UserSettings` model: provider choices, model names, voice, avatar type, assistant profile, onboarding completion, safety limits.
- [x] Implement `SettingsRepository` backed by DataStore with `Flow` observation for settings and assistant profile.
- [x] Add unit tests for defaults, updates, missing profile fallback, and corrupt-data recovery.
- [x] Store onboarding completion and skip any completed step on relaunch.

### Onboarding

- [x] Build Welcome screen explaining capabilities and limits with a Get started action.
- [x] Build Personalize step for assistant name, assistant role, tone, and user preferred name; all fields optional and skippable.
- [x] Build voice provider selection step with provider cards and a Configure later option.
- [x] Build action provider selection step with the same structure.
- [x] Build permissions checklist showing live status for accessibility, microphone, notifications, overlay, and screen capture.
- [x] Add a button per permission that opens the correct Android settings screen or system dialog.
- [x] Build avatar selection step defaulting to the Orb with Character as the second option.
- [x] Build Ready screen with a sample command and a Finish action.
- [x] Persist each step and allow going back without losing selections.
- [x] Add Compose UI tests for the wizard navigation and state persistence.

### Home and shell

- [x] Implement root navigation with Home, Live, Memory, and Settings destinations.
- [x] Build the assistant bar with text input, push-to-talk placeholder, and send/stop states.
- [x] Build the empty conversation state with suggested commands.
- [x] Build the step log component with ordered entries and status icons.
- [x] Add string resources for all visible text and add Hindi translations for existing strings.
- [x] Ensure all interactive elements meet 48 dp touch targets and content descriptions.

### Settings

- [x] Build the Settings shell with sections: Assistant identity, Providers and keys, Models and voices, Avatar, Scheduled tasks, Safety limits, Privacy and data, About.
- [x] Build Assistant identity settings screen editing the assistant profile with live preview and save.
- [x] Add placeholder destinations for sections delivered in later phases.
- [x] Add an About screen with version, license, and source link.
- [x] Add unit tests for settings view models and UI tests for section navigation and profile persistence.

## Verification

- `./gradlew spotlessCheck detekt testDebugUnitTest :app:assembleDebug` passes.
- `26` JVM unit tests pass across `:core-model`, `:core-data`, `:feature-onboarding`, and `:feature-settings`.
- `:app:lintDebug` passes with no errors.
- Compose UI tests are written for onboarding navigation, permissions, avatar selection, and settings navigation; they need a device or emulator to execute.
- Manual smoke test on the reference device is still pending.

## Exit criteria

- [x] A new user can finish onboarding without granting any permission; every step is optional and skippable.
- [x] Settings and the assistant profile persist through process death in DataStore with corruption recovery.
- [x] Text-only mode remains usable with all permissions denied.
- [x] All screens have previews and accessibility labels.
- [x] CI is green.
- [ ] Manual smoke test passes on the reference device. (pending: no device or emulator on the build host)
