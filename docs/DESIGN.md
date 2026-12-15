# Design Specification

## 1. Brand

- **Name:** Sarathi (Sanskrit: the one who drives the chariot).
- **Tagline:** Your phone, by voice.
- **Personality:** Calm, capable, respectful. It assists; it does not take over.
- **Voice:** Short sentences, no filler, no over-promising. Confirms what it did and what it could not do.

## 2. Visual language

| Token | Value |
| --- | --- |
| Primary | Deep indigo `#3D5AFE` |
| Secondary | Warm amber `#FFB300` |
| Surface | Material 3 dynamic color with a light and dark scheme |
| Error | `#D32F2F` |
| Success | `#2E7D32` |
| Corner radius | 20 dp cards, 28 dp sheets, full pill for the bar |
| Typography | System default with Material 3 type scale; no custom fonts in the base APK |

Motion rules:

- State changes are animated with 180-240 ms ease-in-out.
- Nothing loops faster than 2 Hz except the listening waveform.
- Reduce-motion setting disables ambient animation.

## 3. Screen map

```
Onboarding
 ├── Welcome
 ├── Personalize (assistant name, role, user name; all optional)
 ├── Choose voice provider
 ├── Choose action provider
 ├── Permissions checklist
 ├── Choose avatar
 └── Ready

Home
 ├── Thread switcher (Main chat + Side chats)
 ├── Assistant bar (text and push-to-talk)
 ├── Conversation view
 ├── Step log
 └── Quick actions

Scheduled
 ├── Upcoming list
 ├── Task detail and edit
 └── History and missed runs

Memory
 ├── Sessions list
 ├── Session detail
 ├── Memory items by category
 └── Assistant and user profile

Settings
 ├── Assistant identity
 ├── Credential vault
 ├── Providers and keys
 ├── Models and voices
 ├── Avatar
 ├── Scheduled tasks
 ├── Safety limits
 ├── Privacy and data
 └── About
```

## 4. Onboarding

The wizard must finish in under two minutes and never block the user:

1. Explain what Sarathi does and what it can access.
2. Optional personalization: assistant name, role, user preferred name; every field has a clear default and can be changed later.
3. Provider selection with a recommended preset and a "configure later" path.
4. Permission checklist with live status and a direct shortcut to each Android settings page.
5. Avatar choice, defaulting to the Orb.
6. Ready screen with a first suggested command.

Permissions are always optional at onboarding; the app remains usable in text-only, read-only mode.

## 5. Assistant bar

- Single pill anchored to the bottom, expandable to full conversation.
- Left: avatar thumbnail. Center: text field or listening indicator. Right: send or stop.
- Press and hold for push-to-talk; tap the microphone to toggle continuous mode.
- While acting, the bar collapses and the overlay shows progress.

## 6. Overlay

- Small floating bubble, draggable, snapped to an edge, hidden during secure screens.
- Tap to expand into a compact card with the current step and a stop button.
- The stop control is always visible and always works, even during an action.
- The overlay never covers the system navigation bar or the keyboard.

## 7. Avatar specification

### 7.1 Orb

| Property | Value |
| --- | --- |
| Rendering | Compose Canvas with radial gradients and a soft glow |
| Size | 96 dp inline, 180 dp live view, 56 dp bubble |
| States | Idle (slow pulse), listening (waveform ring), thinking (rotating arc), speaking (amplitude pulse), acting (orbiting dot), error (red flash and icon) |
| Performance | Under 3% CPU on a mid-range device; no bitmap assets |
| Accessibility | Described as "Assistant, idle/listening/working" |

### 7.2 2D Character

| Property | Value |
| --- | --- |
| Rendering | Vector or Rive animation, one rig with interchangeable parts |
| Customization | Skin tone, hair, outfit, background: four presets each |
| States | Same six states as the Orb |
| Lip-sync | Amplitude envelope from playback, mapped to mouth shapes at 30 fps |
| Size budget | Under 8 MB of assets |
| Fallback | If assets fail to load, fall back to the Orb without user-visible error |

### 7.3 Avatar picker

- Two large cards: Orb and Character.
- Character card opens a simple preset editor with a live preview.
- Switching is instant and persists across sessions.

## 8. Live conversation UI

- Full-screen sheet with the avatar at the top and transcript below.
- The user's speech appears as it is transcribed; the assistant's reply streams as text and audio.
- A persistent banner states that the microphone and screen may be shared.
- Stop ends the stream immediately and returns to idle.

## 9. Step log

Every task shows an ordered list of steps:

```
Thinking
Tapped search field
Typed "weather today"
Tapped the first result
Done
```

Each entry has a timestamp, a status icon, and an optional expandable detail. Failed steps show the reason and the recovery attempt.

## 10. Threads and side chat

- The chat top bar shows the active thread name and a thread switcher icon.
- Main chat is the default; side chats appear in a bottom sheet grouped by recent activity.
- Side chat is visually distinguished by a subtle accent border on the assistant bar and a "Side chat" label.
- A side chat can be renamed, searched, deleted, or merged into the main chat with an explicit confirmation dialog.
- New side chat is one tap from the thread switcher and starts with an empty composer.

## 11. Scheduled tasks and reminders

- Upcoming list groups tasks by Today, Tomorrow, and Later, each row showing time, title, and recurrence.
- Running tasks show a progress indicator in the list and a stop action in the notification.
- A missed or blocked run shows the reason in plain language and offers retry or edit.
- Creating a reminder by voice or text opens a confirmation card showing exact time, recurrence, and a cancel action.
- Lock-screen notifications show only the minimum content chosen by the user; sensitive details are hidden by default.

## 12. Empty, loading and error states

- Empty: suggested commands relevant to the current screen.
- Loading: skeleton with the avatar in thinking state.
- Error: plain language, one retry action, and a link to diagnostics that contains no sensitive content.

## 13. Accessibility and localization

- All interactive elements have content descriptions.
- Minimum touch target 48 dp.
- Contrast ratio at least 4.5:1 for text.
- Strings live in `res/values/strings.xml`; Hindi and English ship first.
- The avatar state is announced to screen readers.

## 14. Design deliverables per phase

| Phase | Deliverable |
| --- | --- |
| 2 | Design tokens, component library, onboarding (including personalization), settings shell |
| 5 | Live session layout and audio states |
| 6 | Overlay states and interaction spec |
| 7 | Orb and Character assets, state machine, picker |
| 8 | Persona profile, memory manager, thread switcher, side chat, scheduled tasks screens |
| 10 | Polish pass, accessibility audit, localization review |
