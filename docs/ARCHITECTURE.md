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

### 5.8 Memory

- Room tables: `sessions`, `messages`, `actions`, `memory_items`.
- Summaries generated after each session and stored as memory items.
- Retrieval in phase 1 is keyword and recency based; embeddings are a later phase.
- All memory is deletable and exportable by the user.

### 5.9 Avatar engine

- `AvatarRenderer` interface with two implementations: `OrbRenderer` and `CharacterRenderer`.
- State comes from the session: idle, listening, thinking, speaking, acting, error.
- Lip-sync uses the amplitude envelope of the audio being played.
- Rendered in Compose; the overlay uses the same renderer at a smaller size.

## 6. Data flow: voice command to action

```
Mic -> Live provider -> transcript -> Agent runtime
     -> screen capture -> action provider -> action JSON
     -> safety guard -> accessibility executor -> result
     -> memory log -> avatar state -> user feedback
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
| Screen frames | In memory only; optional on-disk cache disabled by default |
| Transcripts | Local database; export requires explicit user action |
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
└── service.live
```

## 11. Related decisions

See `docs/adr/` for the rationale behind the stack, permissions, model routing, key storage, avatar strategy, and licensing.
