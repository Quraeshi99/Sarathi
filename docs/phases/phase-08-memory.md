# Phase 8 — Persona, Memory, Threads and Scheduling

**Status:** In progress — storage foundation, chat history, explicit memory, automatic extraction, conflict resolution, retrieval, session summaries, soul rules, permissions, prompt context assembly, user profile editor, threads, scheduling, export and storage limits landed; device-side UI and WorkManager instrumentation checks pending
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

- [x] Define Room entities for sessions, messages, agent steps, memory items and soul notes with indices and foreign keys.
- [x] Define the scheduled tasks entity with its indices and foreign keys (`scheduled_tasks` and `scheduled_task_runs`, database version 4).
- [x] Add `threadType` (`MAIN` or `SIDE`), title, and summary to sessions.
- [x] Add category, pinned flag, source session, timestamps, and optional expiry to memory items.
- [ ] Implement DAOs with paging for session lists, messages, memory lists, and scheduled tasks (the session and memory lists are limited, not paged yet).
- [x] Implement migrations from version 1 onward and export the schema directory (version 2 adds `memory_items`, version 3 adds `soul_notes`, version 4 adds `scheduled_tasks` and `scheduled_task_runs`, with JVM migration tests on real SQLite).
- [x] Implement repository interfaces in `:core-data` and Room implementations with injected dispatchers.
- [x] Add unit tests for CRUD, ordering, cascade delete and migration (conversation, memory, soul and both migrations are covered on the JVM).
- [ ] Add unit tests for paging boundaries (lists are bounded, not paged yet) and for the scheduled task store (`RoomScheduledTaskRepositoryTest` and `ScheduledTaskMigrationTest` cover CRUD, validation, recurrence, run history, snooze, duplicate and invalid input, and the 3 -> 4 migration).
- [x] Verify Room databases and DataStore files are excluded from cloud backup (`android:allowBackup="false"`).

### Persona and context

- [x] Wire `AssistantProfile` from Phase 2 into a `PersonaRepository` with default fallback.
- [x] Build a prompt context assembler combining assistant persona, soul rules, pinned memory and recent active-thread messages.
- [x] Enforce a fixed context token budget with deterministic truncation order.
- [x] Add unit tests proving assistant name, role, tone, custom instructions, user preferred name and soul rules reach the assembled prompt.
- [ ] Add unit tests proving side-thread messages do not leak into main-thread context (lands with the thread slice).

### Memory

- [x] Parse explicit memory commands such as "remember that..." and create or update a memory item with visible confirmation (creates a new item and confirms in the chat reply; updating an existing item is not implemented yet).
- [x] Redact API keys, passwords and secret-shaped values before any memory, soul or transcript write (screen snapshots already drop protected field text).
- [x] Generate a bounded session summary after a session ends (deterministic local summarizer stored on the session row; it is also the fallback for the provider-written summary planned for the provider phase).
- [x] Extract durable memory items by category: identity, preference, relationship, routine, task, fact (conservative offline pattern extractor wired into the chat send path, skipping commands, questions, greetings and long paragraphs).
- [x] Resolve memory conflicts using pinned priority and recency; add tests for update and conflict cases (single-valued fact slots replace unpinned older values, pinned values win and are reported as a conflict, and exact duplicates are skipped).
- [x] Implement retrieval by pinned status, category, recency, and keyword within a token budget (`MemoryRetriever`, shared `TokenEstimator` with the prompt assembler, and `MemoryRepository.retrieve`).
- [x] Add a setting to disable automatic memory while keeping explicit memory available (Settings > Memory switch; explicit "remember ..." notes bypass the switch).
- [x] Build the memory manager grouped by category with search, pin, delete and a confirmed delete-all.
- [x] Add in-place editing of an existing memory (same redaction and length rules as new memories; rejected edits keep the old text).
- [x] Build the assistant identity editor with live preview and a Soul rules list backed by local storage.
- [x] Build a separate user profile editor (Settings > Memory opens a dedicated screen for preferred name, city, languages and a short about note; saves keep the latest assistant identity and the prompt receives a user profile block).
- [x] Route explicit "remember" notes automatically: rules about the assistant itself go to the Soul store and facts about the user go to memory, each with its own confirmation reply.
- [x] Add a Settings > Permissions screen with live status and one-tap in-app request or exact system page for screen control, microphone, notifications and display over other apps.
- [x] Implement memory delete-all with confirmation and verified removal.
- [x] Verify delete-all removes related rows from every table that references memory or conversations (`StorageAuditTest` runs the version 4 schema on real SQLite: session delete cascades messages and steps and nulls source links, memory delete-all removes only memories, task delete cascades runs).
- [x] Implement export of memory and chat history to a user-chosen file after explicit confirmation (Settings > Privacy and data, system document picker, plain JSON including scheduled tasks and runs).
- [x] Add unit and UI tests for extraction, retrieval ranking, redaction, and deletion (extractor, retriever, repository and view model JVM tests plus a memory screen instrumentation test covering list rendering, the automatic memory switch, delete actions and rejected edits).
- [x] Add unit and UI tests for export (`RoomLocalDataExporterTest`, `PrivacyViewModelTest`, and the `PrivacyScreenTest` Compose test that compiles; device run pending).

### Chat history and threads

- [x] Record every session with provider and model metadata, thread type, start and end time, and outcome (provider and model stay null until Phase 9).
- [x] Record messages with role, content, timestamp, and available metadata.
- [x] Record agent steps with action, result, and failure reason, excluding sensitive content.
- [x] List stored conversations in a History tab with previews, resume and two-step delete, and keep persona memory under Settings > Memory.
- [x] Build searchable chat history with date grouping and thread filter.
- [x] Build the thread switcher showing main chat and side chats.
- [x] Implement side chat creation, rename, deletion, and search.
- [x] Keep side-chat context isolated from the main thread while sharing persona and memory retrieval (per-session message queries and merge filtering; repository and history tests cover isolation).
- [x] Implement merge of selected side-chat messages into the main chat with explicit confirmation and audit record.
- [x] Add unit tests for thread isolation, search, merge, deletion, and history grouping (`RoomConversationRepositoryTest`, `HistoryGroupingTest`, `HistoryViewModelTest`).
- [ ] Add ViewModel/UI tests for the chat thread switcher, rename and merge dialogs on a device (`HomeViewModel` thread flow has no JVM test yet; `HistoryScreenTest` compiles only).

### Scheduled tasks and reminders

- [x] Define `ScheduledTask` model and `TaskScheduler` interface in `:core-model`.
- [x] Implement parsing of reminder intents from text and voice with date, time, and recurrence validation (text parser covers English and Hinglish dates, times, relative offsets, weekdays and recurrences; voice routing arrives with the voice provider phase).
- [x] Show a confirmation card with exact trigger time, recurrence, and cancel before saving a scheduled item.
- [x] Add the scheduled tasks table and repository methods to create, edit, pause, resume, and delete tasks.
- [x] Implement `service-scheduler` with WorkManager one-time and periodic work (unique one-time work per task, re-armed on each occurrence or snooze).
- [x] Create a notification channel and request `POST_NOTIFICATIONS` where required before scheduling (channel `sarathi_scheduled`; permission status is already shown in Settings > Permissions and denied notifications block worker delivery with a recorded reason).
- [x] Implement reminder notifications with actions to open the thread, snooze, or mark done.
- [x] Restore and reconcile schedules after reboot, time zone change, or clock change.
- [x] Implement scheduled automations that invoke the agent runtime only through a foreground-safe entry point.
- [x] Enforce unlocked-device and permission checks before any automation action.
- [x] Block financial, destructive, and account-changing actions in unattended runs through the safety guard.
- [x] Record missed or blocked runs with a reason and notify the user with retry and edit options.
- [x] Build the Scheduled screen with Upcoming (Today, Later, Paused, Needs attention) and History tabs and edit, pause, resume, retry and delete controls.
- [x] Add unit tests for recurrence calculations, time zone handling, pause and resume, and invalid dates (`RecurrenceCalculatorTest`, `ReminderParserTest`, `ScheduledAutomationGateTest`, `RoomScheduledTaskRepositoryTest`, `ScheduledGroupingTest`, `ScheduledViewModelTest`).
- [ ] Add and run WorkManager instrumentation tests for reminder delivery, cancellation, and blocked automation (a test harness compiles with `work-testing`, but device/emulator verification is still pending).

### Limits and privacy

- [x] Enforce a maximum database size and prune oldest non-pinned items when exceeded (`RoomLocalStorageManager` batches oldest unpinned memories with compaction and reports when pinned data keeps the ceiling unreachable).
- [x] Enforce a configurable memory retention period and scheduled-task history limit.
- [x] Report storage usage in settings (Settings > Privacy and data shows database size, memory count and run-history count).
- [x] Confirm no memory, chat history, or scheduled task is sent anywhere except the configured provider when required for a user-initiated or scheduled request (no network code exists outside provider modules; export is local and user-initiated).
- [x] Update `PRIVACY.md`, `docs/POLICY_NOTES.md`, and `docs/ARCHITECTURE.md` for any behavior change.

## Exit criteria

- Persona name, role, user profile, and memory persist across restart and are injected into prompts.
- Every chat, memory item, and scheduled task is local-only and deletable by the user.
- Main and side chats remain isolated and merge works with explicit confirmation.
- Reminders deliver on the reference device and missed or blocked automations fail closed with a clear reason.
- No secret or protected field value is stored in any transcript, memory item, or notification.
- Unit, instrumentation, and manual tests for this phase pass.
