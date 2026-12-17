# Architecture

## 1. Principles

1. **Modular.** Features are isolated behind interfaces; services never depend on UI.
2. **Unidirectional.** UI renders state and emits events; no business logic in composables.
3. **Consent-gated.** Every privileged capability is reachable only through an explicit, revocable grant.
4. **Observable.** Every agent step is logged locally and visible to the user.
5. **Provider-agnostic.** Model access is abstracted behind a small provider interface.
6. **Fail closed.** When in doubt, stop and ask the user rather than guess an action.

## 2. System context

```
+-------------------+        +--------------------------+
|  User (voice or   |        |  Android device          |
|  text command)    |        |                          |
+---------+---------+        |  +--------------------+  |
          |                  |  |  Sarathi app       |  |
          v                  |  |                    |  |
+-------------------+        |  |  UI (Compose)      |  |
|  Live session     |<------>|  |  Agent runtime     |  |
|  (audio in/out)   |        |  |  Action executor   |  |
+---------+---------+        |  |  Memory store      |  |
          |                  |  |  Avatar engine     |  |
          v                  |  +---------+----------+  |
+-------------------+        |            |             |
|  Model providers  |        |  +---------v----------+  |
|  (BYOK, HTTPS)    |        |  | Accessibility svc  |  |
+-------------------+        |  | MediaProjection    |  |
                             |  | Overlay service    |  |
                             |  +--------------------+  |
                             +--------------------------+
```

There is no Sarathi backend. All requests go directly from the device to the provider the user configured.

## 3. Layers

| Layer | Responsibility |
| --- | --- |
| Presentation | Compose screens, overlay UI, avatar rendering, state holders |
| Domain | Use cases: plan action, execute action, manage session, recall memory |
| Data | Repositories: settings, providers, sessions, memory, installed apps |
| Platform services | Accessibility, media projection, audio capture and playback, notifications |
| Infrastructure | DI, logging, storage primitives, keystore access |

Dependencies point inward: presentation to domain to data. Platform services are accessed through domain interfaces.

## 4. Module graph

```
:app
 ├── :feature-onboarding
 ├── :feature-chat
 ├── :feature-live
 ├── :feature-overlay
 ├── :feature-avatar
 ├── :feature-memory
 ├── :feature-settings
 ├── :service-accessibility
 ├── :service-capture
 ├── :service-live
 ├── :service-scheduler
 ├── :core-agent
 ├── :core-data
 ├── :core-network
 ├── :core-model
 ├── :core-designsystem
 └── :core-common
```

Rules:

- `feature-*` depends on `core-*` and `service-*` interfaces, never on another feature.
- `service-*` modules expose interfaces through `core-model` or their own `api` package.
- `core-agent` owns the agent loop, safety guard, and prompt construction; it depends on `core-model` and provider interfaces, never on Android UI.
- `service-scheduler` owns WorkManager integration, notification dispatch, and rescheduling after reboot; it depends on `core-data`, `core-model`, and `core-agent` interfaces.
- `core-common` has no Android UI dependency.

## 5. Core components

### 5.1 Agent runtime

Orchestrates a task:

1. Build a task request from the user intent.
2. Capture screen state.
3. Ask the action planner for the next action.
4. Validate the action through the safety guard.
5. Execute through the action executor.
6. Observe the result and repeat until `done`, a limit is reached, or the user stops.

Limits: maximum steps per task, maximum duration, maximum consecutive failures. All configurable, all enforced.

### 5.2 Action schema

Actions are strongly typed and validated before execution:

```json
{
  "action": "tap",
  "target": { "x": 540, "y": 1180 },
  "reason": "Tap the search field"
}
```

The schema is defined once in `core-model` and shared by providers, the validator, the executor, and the logger. Unknown actions are rejected.

### 5.3 Safety guard

- Blocks actions that would interact with password fields, payment sheets, or system dialogs marked as protected.
- Requires explicit confirmation for destructive or financial actions.
- Scheduled automations must pass the same guard with stricter unattended rules and must stop if the device is locked.
- Enforces a per-task step budget and a global kill switch.
- Never fabricates coordinates: out-of-bounds or stale targets are rejected and re-planned.

### 5.4 Accessibility service

- Exposes the current window hierarchy as a compact node tree.
- Resolves semantic targets (text, content description, view id) before falling back to coordinates.
- Performs gestures through `dispatchGesture`.
- Reports failures so the planner can retry with new information.

### 5.5 Screen capture

- `MediaProjection` session started by the user, with a persistent notification.
- Captures a single frame on demand; optionally a low-rate frame stream in live mode.
- Downscales and compresses frames before upload to control latency and cost.
- Automatically stops when the task ends or the user stops the session.

### 5.6 Live voice session

- Audio capture at 16 kHz mono, streamed over WebSocket to the selected realtime provider.
- Provider responses stream back as text and audio; audio is played through `AudioTrack`.
- A single session owns the microphone; starting a new session releases the previous one.
- Voice activity detection and barge-in are handled by the provider when supported.

### 5.7 Provider adapters

```kotlin
interface ConversationProvider { suspend fun stream(...): Flow<ConversationEvent> }
interface ActionProvider { suspend fun plan(request: ActionRequest): ActionPlan }
interface SpeechSynthesizer { suspend fun speak(text: String): Flow<AudioChunk> }
```

Adapters: Gemini Live, OpenAI Realtime, OpenRouter, OpenAI-compatible custom endpoint, optional local endpoint on the LAN.

### 5.8 Persona and memory

- **Assistant profile:** name, role, tone, and custom instructions stored in DataStore and exposed as `Flow<AssistantProfile>`. Injected into every conversation and action prompt.
- **User profile and memory:** Room tables `memory_items` with category, content, source session, pinned flag, timestamps, and optional expiry. Categories: identity, preference, relationship, routine, task, and fact.
- **Chat history:** `sessions` has a `threadType` (`MAIN` or `SIDE`), title, timestamps, and summary; `messages` stores role, content, and timestamp; `actions` stores step outcome. All tables are local-only and excluded from cloud backup.
- **Write path:** explicit "remember this" commands and post-session summaries create or update items after redaction; conflicts are resolved by recency and pinned priority.
- **Read path:** retrieval selects pinned items first, then category and recency matches, then keyword matches, trimmed to a fixed token budget and injected into prompts.
- **Controls:** list, search, edit, pin, delete, export, disable automatic memory, and clear all. Memory is never uploaded unless it is part of a provider request context the user initiated or a scheduled task the user created.
- **Export:** `LocalDataExporter` in `:core-data` serialises memories, conversations with messages, and scheduled tasks with their runs as plain JSON. Settings > Privacy and data asks for explicit confirmation, then writes the file through the Android system document picker; nothing is uploaded.
- **Storage limits:** `StorageLimits` in `:core-model` (database ceiling, unpinned memory retention, run history limit) is persisted in DataStore. `LocalStorageManager` applies retention and trims run history, then removes the oldest unpinned memories in batches with database compaction until the ceiling is met; pinned memories and active tasks are never pruned. Usage is reported in Settings > Privacy and data.

### 5.9 Scheduled task runner

- `ScheduledTask` model: id, title, trigger time or recurrence rule, task kind (`REMINDER` or `AUTOMATION`), optional payload, status, and last run result.
- `TaskScheduler` interface in `core-model`; `service-scheduler` implements it with WorkManager one-time and periodic work.
- Reminders post a notification and open the relevant thread when tapped. Automations invoke the agent runtime through a foreground-safe entry point.
- Automations run only when the device is unlocked, the required permissions are present, and the safety guard approves the action class. Financial, destructive, and account-changing actions are blocked when unattended.
- Missed work is reported to the user with the reason; exact alarm access is not requested by default. Notifications offer Open, Snooze (ten minutes), Done and Retry actions, and blocked or missed runs keep their reason for the Scheduled screen.
- `ScheduledTaskRepository` in `:core-data` validates and stores tasks (Room version 4: `scheduled_tasks` and `scheduled_task_runs`), advances recurring tasks through `RecurrenceCalculator`, and keeps `WorkManagerTaskScheduler` in sync. `TaskWorker` handles reminders and automations; `BootReceiver` reconciles alarms after boot, package replacement, time, and time-zone changes.
- The Scheduled screen groups tasks into Today, Later, Paused and Needs attention, supports edit, pause, resume, retry in ten minutes, confirmed delete, and a run History tab bounded by the configured history limit.

### 5.10 Conversation threads

- Each session belongs to exactly one `threadType`: `MAIN` or `SIDE`.
- The main thread is the default destination for assistant replies and memory summaries.
- Side threads are independent contexts with their own messages, actions, and provider metadata.
- Merging copies selected side-chat messages into the main thread after explicit confirmation, re-redacts them, and writes a `SYSTEM` audit line recording how many messages came from which side chat; the side chat itself is left unchanged.
- History search matches titles and message text case-insensitively, filters by All/Main/Side, and groups conversations by date (Today, Yesterday, Last 7 days, Older).

### 5.11 Avatar engine

- `AvatarRenderer` interface with two implementations: `OrbRenderer` and `CharacterRenderer`.
- State comes from the session: idle, listening, thinking, speaking, acting, error.
- Lip-sync uses the amplitude envelope of the audio being played.
- Rendered in Compose; the overlay uses the same renderer at a smaller size.

### 5.12 Credential vault

- Implemented now: `CredentialEntry`, `CredentialPolicy`, `CredentialBroker`, `CredentialFillRequestCodec`, and `VaultLockoutPolicy` in `core-model`; `EncryptedCredentialVault` in `core-data` stores one encrypted `vault.dat` under `noBackupFilesDir/secrets` with atomic writes and fail-closed corruption handling; Settings > Credential vault uses `BiometricPrompt` (biometric or device credential) with local failure limits, `FLAG_SECURE`, and add/edit/delete/lock/clear-all. The accessibility executor does not yet call the broker.
- Design target: `CredentialVault` interface in `core-model`; implementation in `core-data` uses Android Keystore-backed AES-GCM storage separate from Room memory and DataStore settings.
- Entry metadata: id, label, username or identifier, package name, website domain or origin, notes, timestamps. Secret field is stored encrypted and never exposed to UI state or logs.
- `VaultGate` requires biometric or device credential authentication before secret retrieval or vault editing; the vault screen sets `FLAG_SECURE`.
- The planner can emit only a `use_credential` intent with entry id, target package or domain, and field role. The safety guard verifies target binding and user approval, then the executor asks the vault to fill the focused field without returning the secret to the caller.
- Secrets never enter prompts, memory, transcripts, step logs, notifications, crash reports, backups, or exports.
- Clipboard fallback is disabled by default; when enabled it clears after a short timeout and is never readable by the agent runtime.

## 6. Data flows

### 6.1 Voice command to action

```
Mic -> Live provider -> transcript -> Agent runtime
     -> screen capture -> action provider -> action JSON
     -> safety guard -> accessibility executor -> result
     -> memory log -> avatar state -> user feedback
```

### 6.2 Scheduled task to notification or action

```
User command -> scheduled task parser -> confirmation -> ScheduledTask saved
WorkManager trigger -> unlock + permission + safety check
     -> reminder notification OR agent runtime (unattended-safe actions only)
     -> result saved -> notification -> chat history updated
```

### 6.3 Memory write and recall

```
User message / session end -> redaction -> extraction -> memory_items
Next prompt -> pinned + recency + category + keyword retrieval -> token budget
     -> persona profile + retrieved memory + recent thread messages -> provider
```

## 7. Threading and lifecycle

- All I/O on `Dispatchers.IO`; planning and execution in a dedicated `AgentScope`.
- Foreground service owns long-running sessions; UI observes through `StateFlow`.
- Process death must not leave the microphone or projection active.
- Session state is persisted so a restart can inform the user that a task was interrupted.

## 8. Security model

| Asset | Protection |
| --- | --- |
| API keys | Android Keystore-backed encrypted storage; never logged |
| Vault credentials | Separate Keystore-backed encrypted store outside Room/DataStore; never sent to providers, prompts, memory, logs, backups, or exports |
| Screen frames | In memory only; optional on-disk cache disabled by default |
| Memory and persona | Local Room/DataStore only; excluded from cloud backup; plain JSON export only after explicit confirmation to a user-picked file |
| Exported file | Plain unencrypted JSON written by the user through the system picker; never uploaded and not managed by the app |
| Scheduled tasks | Local room storage and WorkManager; notifications contain minimal content on the lock screen; run history bounded by user limit |
| Provider traffic | TLS only; custom endpoints must use HTTPS unless explicitly allowed for localhost |

## 9. Performance budgets

| Metric | Budget |
| --- | --- |
| Cold start to ready UI | 1.5 s on reference device |
| Frame capture and downscale | 120 ms |
| Action planning round trip (provider excluded) | 50 ms |
| Overlay show latency | 150 ms |
| Memory per live session | Under 120 MB |
| APK size | Under 40 MB |

## 10. Package structure

```
com.quraeshi.sarathi
├── app
├── core.common
├── core.model
├── core.agent
├── core.data
├── core.network
├── core.designsystem
├── feature.onboarding
├── feature.chat
├── feature.live
├── feature.overlay
├── feature.avatar
├── feature.memory
├── feature.settings
├── service.accessibility
├── service.capture
├── service.live
└── service.scheduler
```

## 11. Related decisions

See `docs/adr/` for the rationale behind the stack, permissions, model routing, key storage, avatar strategy, persona and memory, scheduling, conversation threads, and licensing.
