# Product Definition

## 1. Summary

Sarathi is an open-source Android application that turns natural language into device actions. The user speaks or types an intent; Sarathi understands it, inspects the current screen, and performs the required steps with the user's explicit permission.

The product is positioned as the mobile counterpart of desktop agent tools, with two additions that matter on a phone: live conversation and a personal avatar.

## 2. Problem

Desktop agent products are maturing quickly. Mobile is largely unserved:

- Phone automation is fragmented across accessibility macros, automation apps, and voice assistants that cannot reason about the screen.
- Existing voice assistants answer questions but cannot reliably complete multi-step tasks inside third-party apps.
- Users who want AI control must accept closed ecosystems with no provider choice and no transparency.

## 3. Target users

| Persona | Need |
| --- | --- |
| Power user | Complete repetitive flows quickly: open an app, search, fill a field, navigate menus |
| Accessibility user | Operate the phone with voice when touch interaction is difficult |
| Developer and tinkerer | Own the stack, plug in any model, inspect and modify the source |
| Privacy-conscious user | Keep data local where possible and choose which provider receives requests |

## 4. Value proposition

1. **Mobile-first agent.** Built for Android, not ported from desktop.
2. **Provider freedom.** Any supported provider or a custom OpenAI-compatible endpoint, with no forced default.
3. **Transparent and auditable.** Open source, no backend, no telemetry.
4. **Personal.** Live voice, a chosen avatar, and memory that persists across sessions.
5. **Safe by default.** Explicit consent per capability, visible foreground service, stop control, confirmation for risky actions.

## 5. Core features

### 5.1 Input modes

- Push-to-talk voice command
- Continuous live conversation mode
- Text command bar
- Floating overlay invocation from any app

### 5.2 Understanding and acting

- Screen capture on demand or per step
- Structured action planning with a validated action schema
- Action execution through Android accessibility APIs
- Recovery loop: verify result, re-capture, retry or ask the user
- Multi-step tasks with a visible step log

### 5.3 Action set (initial)

| Action | Description |
| --- | --- |
| `tap` | Tap a coordinate or a resolved node |
| `long_press` | Long press at a coordinate |
| `swipe` | Directional swipe with distance |
| `scroll` | Scroll a container up, down, left, right |
| `type` | Enter text into the focused field |
| `key` | Back, home, enter, delete, recents |
| `open_app` | Launch an installed app by name or package |
| `wait` | Pause for a bounded duration |
| `ask_user` | Request clarification or confirmation |
| `done` | Finish the task and report the outcome |

### 5.4 Voice and model selection

- The user chooses the conversation provider and voice independently from the action provider.
- Two routing modes:
  - **Dual brain (default):** a realtime voice model for conversation, a vision model for actions.
  - **Single model:** one model handles conversation and actions.
- Presets are offered during onboarding but never enforced.

### 5.5 Avatar

Two options, switchable at any time:

1. **Orb.** A lightweight animated sphere with idle, listening, thinking, speaking, acting, and error states.
2. **2D Character.** An animated character with amplitude-driven lip-sync, blinking, and expressions, with simple appearance presets.

A photo-based or AI-generated avatar is planned after the initial release.

### 5.6 Memory

- Session history with transcript, actions, and outcomes
- Long-term memory of user preferences and recurring tasks
- User-visible memory manager with delete and export controls

## 6. Non-goals

- Replacing the system assistant for calls, alarms, and OS-level settings that Android restricts.
- Bypassing security controls such as FLAG_SECURE, password fields, or device administration policies.
- Running large language models on device in the initial release.
- Providing a hosted backend, accounts, or cloud sync.
- Supporting iOS or desktop in this repository.

## 7. Constraints and platform limitations

- Screen content of apps that set `FLAG_SECURE` cannot be captured.
- Accessibility cannot read or fill some password and payment fields.
- Aggressive OEM battery managers may stop background services; the app must guide users to allow background activity.
- Android requires the user to enable accessibility and screen capture manually; the app cannot do this itself.
- Play Store review of accessibility-based apps is strict; distribution starts with GitHub releases.

## 8. Success metrics

| Metric | Target for first public beta |
| --- | --- |
| First-run completion (permissions + provider setup) | 70% of installs |
| Simple task success rate (open app, search, type) | 85% on the reference device matrix |
| Median time from end of speech to first action | Under 2 seconds on a mid-range device |
| Crash-free sessions | 99% |
| APK size | Under 40 MB without avatar packs |

## 9. Competitive notes

| Product | Platform | Open source | Provider choice | Mobile control |
| --- | --- | --- | --- | --- |
| Opensky | Desktop | Yes | Yes | No |
| OpenAI Skydive | Desktop | No | No | No |
| Sarathi | Android | Yes | Yes | Yes |

## 10. Licensing and community

- MIT license.
- Public roadmap and phase checklists in this repository.
- Contributions follow `CONTRIBUTING.md` and `AGENTS.md`.
