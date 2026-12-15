# Phase 8 — Memory and Sessions

**Status:** Not started
**Depends on:** Phase 7
**Outcome:** Sessions, transcripts, actions, and long-term memory persist locally, can be reviewed, and can be deleted or exported by the user.

## Deliverables

- Room schema for sessions, messages, actions, and memory items.
- Session repository and summarization pipeline.
- Memory retrieval by recency and keyword for planning context.
- Memory manager UI with delete and export.
- Retention and size limits.

## Tasks

### Storage

- [ ] Define Room entities for sessions, messages, actions, and memory items with indices and foreign keys.
- [ ] Implement DAOs with paging for session lists and messages.
- [ ] Implement migrations from version 1 onward and a schema export directory.
- [ ] Add repository interfaces in `:core-data` and implementations with dispatcher injection.
- [ ] Add unit tests for CRUD, ordering, paging boundaries, and migration.

### Session recording

- [ ] Record session start, end, provider, model, and outcome.
- [ ] Record messages with role, content, timestamp, and token or duration metadata where available.
- [ ] Record agent steps with action, result, and failure reason, excluding sensitive content.
- [ ] Redact API keys, passwords, and protected field values before storage.
- [ ] Add tests for redaction and for storage failure recovery.

### Memory

- [ ] Generate a session summary after the session ends, with a bounded prompt and fallback to a local summary.
- [ ] Extract memory items for preferences, recurring tasks, and explicit user requests to remember.
- [ ] Implement retrieval by recency and keyword with a token budget.
- [ ] Add user controls to add, edit, and delete memory items.
- [ ] Add a setting to disable memory entirely and to clear all memory.
- [ ] Add unit tests for extraction rules, retrieval ranking, and budget trimming.

### Memory UI

- [ ] Build the session list with search and date grouping.
- [ ] Build session detail with transcript and step log.
- [ ] Build the memory items list with edit and delete.
- [ ] Implement export to a user-chosen file with explicit confirmation.
- [ ] Implement delete-all with a confirmation dialog and verified removal.
- [ ] Add Compose UI tests for list, detail, export confirmation, and deletion.

### Limits

- [ ] Enforce a maximum database size and prune oldest sessions when exceeded.
- [ ] Enforce a retention period configured by the user.
- [ ] Report storage usage in settings.

## Exit criteria

- Sessions and memory survive restart and app update.
- Deletion removes all related rows and is verified by a test.
- No secret or protected field value is stored in the database.
- Export produces a readable file only after explicit user action.
- Memory retrieval stays within the configured token budget.
