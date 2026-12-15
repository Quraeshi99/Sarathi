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
4. **Personal.** Live voice, a chosen avatar, a named persona, local memory that persists across sessions, and scheduled reminders and tasks.
5. **Safe by default.** Explicit consent per capability, visible foreground service, stop control, confirmation for risky actions, and fail-closed scheduling.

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

### 5.6 Persona and identity

The user defines who the assistant is, not the other way around:

- **Assistant identity:** name, role (for example personal assistant, study partner, coach), tone or style, and optional custom instructions. Editable at any time in Settings.
- **User profile:** the user's preferred name, language, and other identity facts the user chooses to share.
- **Relationship context:** the role or relationship the user assigns to the assistant is stored as part of the persona and injected into conversation and action prompts.
- Identity settings are stored locally and are never sent to the developer. They are included in provider requests only as required for the conversation.

### 5.7 Local memory and chat history

All memory and chat history is local to the device by default. There is no cloud sync or developer backend.

- **Chat history:** every session is saved with its transcript, step log, timestamps, and provider metadata, searchable and deletable by the user.
- **Memory categories:** identity and profile, preferences, relationships, routines, recurring tasks, and explicit "remember this" items.
- **Automatic memory:** after a session, a bounded summary extracts durable facts and preferences. The user can review, edit, pin, or delete any item.
- **Explicit memory:** commands such as "remember that..." create or update a memory item with a visible confirmation.
- **Retrieval:** recency, keyword, category, and pinned status build a bounded context. Semantic retrieval is a later enhancement.
- **Controls:** disable automatic memory, clear all memory, export memory and chat history to a user-chosen file, and inspect what is stored.

### 5.8 Conversation threads: main chat and side chat

- **Main chat** is the continuing conversation with the assistant and carries the primary context.
- **Side chat** is a parallel thread for questions or notes that should not interrupt or pollute the main thread.
- Side chats are listed in a thread switcher beside the main chat and can be searched with chat history.
- The user can merge selected side chat messages into the main chat with explicit confirmation; memory extraction can run on both.
- Thread type is stored with each session so the agent and avatar remain aware of which conversation is active.

### 5.9 Scheduled tasks and reminders

- **Reminders:** one-time and recurring notifications such as "remind me at 8 PM" or "every Monday at 9 AM".
- **Scheduled tasks:** user-approved actions the assistant runs at a scheduled time, such as opening a routine checklist or sending a prepared message.
- Scheduling uses Android's local work APIs. Reminders are best-effort within system power limits; exact-time guarantees require user-granted special access and are not assumed.
- Scheduled actions run only on an unlocked device, never perform financial or destructive actions unattended, and fail closed with a notification when conditions are not met.
- Every scheduled item is visible, editable, pausable, and deletable in a scheduler screen.

### 5.10 Local credential vault

- **Purpose:** store login credentials (app, website, and service IDs and passwords) locally so the assistant can sign in when the user asks, without the secret ever reaching the AI provider or chat history.
- **Isolation:** the vault is separate from memory and chat. Secrets are never written to prompts, transcripts, notifications, logs, analytics, or exports.
- **Encryption:** entries are encrypted at rest with Android Keystore-backed AES-GCM; the vault screen is protected from screenshots and backups and can require biometric or device-credential authentication.
- **Brokered use:** the model can request a credential only by entry ID and target app or domain. A user confirmation or biometric check is required before each use unless the user explicitly grants a limited per-session approval.
- **Fill path:** the vault injects the secret directly into the focused field through the accessibility service or Android autofill, then clears sensitive buffers; the secret is never returned to the planner, transcript, or screen capture pipeline.
- **Domain and package binding:** each credential is bound to the package and website domain it was created for. Navigation to a different domain cancels the fill.
- **Safety:** prompt-injected or unattended scheduled requests cannot trigger a vault fill without user approval. The user can view, edit, delete, lock, and clear the vault at any time.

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
- Scheduled reminders and unattended tasks depend on device power state, notification permission, and an unlocked screen for UI actions; the product must state these limits clearly.
- Android requires the user to enable accessibility and screen capture manually; the app cannot do this itself.
- Play Store review of accessibility-based apps is strict; distribution starts with GitHub releases.

## 8. Success metrics

| Metric | Target for first public beta |
| --- | --- |
| First-run completion (permissions + provider setup) | 70% of installs |
| Simple task success rate (open app, search, type) | 85% on the reference device matrix |
| Memory recall precision on user-stated facts | 95% on the evaluation set |
| Scheduled reminder delivery on an unlocked, permitted device | 98% within the system work window |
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
