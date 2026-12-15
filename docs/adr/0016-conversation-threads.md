# ADR-0016: Main and Side Conversation Threads

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Users ask side questions and keep notes without wanting to derail the main assistant conversation. Memory-first assistants offer parallel chats alongside the primary thread. Mixing everything into one transcript increases prompt cost and leaks irrelevant context.

## Decision

Model every session with a `threadType` of `MAIN` or `SIDE`. The main thread is the default destination for replies and session summaries. Side threads have independent message and action history, visible in a thread switcher. Persona and long-term memory retrieval are shared across threads, but recent messages are isolated per thread. Merging selected side-chat messages into the main chat requires explicit confirmation and writes an audit record.

## Consequences

- Side chats stay focused and do not inflate the main thread context.
- The active thread must be tracked by the session service and shown in the UI.
- Memory extraction can run on both thread types, with source session recorded for traceability.
- Merge and deletion need careful tests to avoid orphaning messages or duplicating them.
- Future multi-assistant or group threads would require a new ADR.
