# Phase 8 — Persona, Memory, Threads and Scheduling

**Status:** In progress — storage foundation, chat history and explicit memory landed; persona, automatic extraction, threads and scheduling pending
**Depends on:** Phase 7
**Outcome:** A persistent, local-only personal assistant: named persona, chat history, main and side threads, long-term memory, and scheduled reminders and tasks.

## Deliverables

- Room schema for sessions (with thread type), messages, actions, memory items, and scheduled tasks.
- Persona and user-profile context builder injected into conversation and action prompts.
- Memory extraction, explicit "remember this" handling, retrieval, management UI, export, and deletion.
- Main chat and side chat threads with switcher, isolation, and explicit merge.
- WorkManager-based scheduler for reminders and user-approved automations with fail-closed safety.

## Tasks

### Storage foundation

- [ ] Define Room entities for sessions, messages, actions, memory items, and scheduled tasks with indices and foreign keys.
- [x] Add `threadType` (`MAIN` or `SIDE`), title, and summary to sessions.
- [x] Add category, pinned flag, source session, timestamps, and optional expiry to memory items.
- [ ] Implement DAOs with paging for session lists, messages, memory lists, and scheduled tasks (the session and memory lists are limited, not paged yet).
- [x] Implement migrations from version 1 onward and export the schema directory (version 2 adds `memory_items`, version 3 adds `soul_notes`, with JVM migration tests on real SQLite).
- [x] Implement repository interfaces in `:core-data` and Room implementations with injected dispatchers.
- [ ] Add unit tests for CRUD, ordering, paging boundaries, cascade delete, and migration.
- [x] Verify Room databases and DataStore files are excluded from cloud backup (`android:allowBackup="false"`).

### Persona and context

- [ ] Wire `AssistantProfile` from Phase 2 into a `PersonaRepository` with default fallback.
- [ ] Build a prompt context assembler combining assistant persona, user profile, retrieved memory, and recent active-thread messages.
- [ ] Enforce a fixed context token budget with deterministic truncation order.
- [ ] Add unit tests proving assistant name, role, tone, custom instructions, and user preferred name reach conversation and action prompts.
- [ ] Add unit tests proving side-thread messages do not leak into main-thread context.

### Memory

- [x] Parse explicit memory commands such as "remember that..." and create or update a memory item with visible confirmation (creates a new item and confirms in the chat reply; updating an existing item is not implemented yet).
- [ ] Redact API keys, passwords, and protected field values before any memory or transcript write (memory writes are redacted; transcript writes are not yet).
- [ ] Generate a bounded session summary after a session ends, with a local fallback on provider failure.
- [ ] Extract durable memory items by category: identity, preference, relationship, routine, task, fact.
- [ ] Resolve memory conflicts using pinned priority and recency; add tests for update and conflict cases.
- [ ] Implement retrieval by pinned status, category, recency, and keyword within a token budget.
- [ ] Add a setting to disable automatic memory while keeping explicit memory available.
- [ ] Build the memory manager grouped by category with search, edit, pin, and delete (list, search, pin, delete and delete-all are built; in-place edit is not).
- [ ] Build assistant and user profile screens backed by local storage (the assistant identity editor and a Soul rules list are in place; a separate user profile editor is pending).
- [x] Route explicit "remember" notes automatically: rules about the assistant itself go to the Soul store and facts about the user go to memory, each with its own confirmation reply.
- [x] Add a Settings > Permissions screen with live status and one-tap in-app request or exact system page for screen control, microphone, notifications and display over other apps.
- [ ] Implement delete-all with confirmation and verified removal from all related tables.
- [ ] Implement export of memory and chat history to a user-chosen file after explicit confirmation.
- [ ] Add unit and UI tests for extraction, retrieval ranking, redaction, deletion, and export (the intent parser and the redactor have JVM tests; the memory screen, ranking and export do not yet).

### Chat history and threads

- [x] Record every session with provider and model metadata, thread type, start and end time, and outcome (provider and model stay null until Phase 9).
- [x] Record messages with role, content, timestamp, and available metadata.
- [x] Record agent steps with action, result, and failure reason, excluding sensitive content.
- [x] List stored conversations in a History tab with previews, resume and two-step delete, and keep persona memory under Settings > Memory.
- [ ] Build searchable chat history with date grouping and thread filter.
- [ ] Build the thread switcher showing main chat and side chats.
- [ ] Implement side chat creation, rename, deletion, and search.
- [ ] Keep side-chat context isolated from the main thread while sharing persona and memory retrieval.
- [ ] Implement merge of selected side-chat messages into the main chat with explicit confirmation and audit record.
- [ ] Add unit and UI tests for thread isolation, switching, search, merge, and deletion.

### Scheduled tasks and reminders

- [ ] Define `ScheduledTask` model and `TaskScheduler` interface in `:core-model`.
- [ ] Implement parsing of reminder intents from text and voice with date, time, and recurrence validation.
- [ ] Show a confirmation card with exact trigger time, recurrence, and cancel before saving a scheduled item.
- [ ] Add the scheduled tasks table and repository methods to create, edit, pause, resume, and delete tasks.
- [ ] Implement `service-scheduler` with WorkManager one-time and periodic work.
- [ ] Create a notification channel and request `POST_NOTIFICATIONS` where required before scheduling.
- [ ] Implement reminder notifications with actions to open the thread, snooze, or mark done.
- [ ] Restore and reconcile schedules after reboot, time zone change, or clock change.
- [ ] Implement scheduled automations that invoke the agent runtime only through a foreground-safe entry point.
- [ ] Enforce unlocked-device and permission checks before any automation action.
- [ ] Block financial, destructive, and account-changing actions in unattended runs through the safety guard.
- [ ] Record missed or blocked runs with a reason and notify the user with retry and edit options.
- [ ] Build the Scheduled screen with Upcoming, Today, Later, and History views and edit controls.
- [ ] Add unit tests for recurrence calculations, time zone handling, pause and resume, and invalid dates.
- [ ] Add WorkManager instrumentation tests for reminder delivery, cancellation, and blocked automation.

### Limits and privacy

- [ ] Enforce a maximum database size and prune oldest non-pinned items when exceeded.
- [ ] Enforce a configurable memory retention period and scheduled-task history limit.
- [ ] Report storage usage in settings.
- [ ] Confirm no memory, chat history, or scheduled task is sent anywhere except the configured provider when required for a user-initiated or scheduled request.
- [ ] Update `PRIVACY.md`, `docs/POLICY_NOTES.md`, and `docs/ARCHITECTURE.md` for any behavior change.

## Exit criteria

- Persona name, role, user profile, and memory persist across restart and are injected into prompts.
- Every chat, memory item, and scheduled task is local-only and deletable by the user.
- Main and side chats remain isolated and merge works with explicit confirmation.
- Reminders deliver on the reference device and missed or blocked automations fail closed with a clear reason.
- No secret or protected field value is stored in any transcript, memory item, or notification.
- Unit, instrumentation, and manual tests for this phase pass.
