# ADR-0014: Local-First Persona and Memory Model

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Sarathi is a personal assistant. Users expect it to remember who it is (name, role, tone), who they are, preferences, relationships, routines, and past conversations, in the spirit of memory-first assistants. Chat history and memory are among the most sensitive data on a phone, and the project has no backend.

## Decision

Keep persona, chat history, and long-term memory local to the device by default, with no cloud sync or account system.

- Assistant identity (name, role, tone, custom instructions) and user preferred name live in DataStore as `AssistantProfile`.
- Chat history lives in Room (`sessions` with thread type, `messages`, `actions`).
- Long-term memory lives in Room `memory_items` with category, pinned flag, source session, timestamps, and optional expiry.
- Memory is written through explicit "remember this" commands or bounded post-session summaries after redaction.
- Retrieval uses pinned priority, category, recency, and keyword matching within a fixed token budget. Semantic retrieval is deferred.
- Users can view, edit, pin, delete, export, disable, and clear memory at any time.

## Consequences

- No developer-side data collection and no account requirement.
- Memory does not sync across devices unless a future opt-in ADR adds it.
- Redaction, size limits, retention, migrations, and backup exclusion are mandatory from the first implementation.
- Prompt context must be deterministic and bounded to control cost and latency.
- Provider requests still receive persona and retrieved memory when required for a user-initiated interaction, as disclosed in the privacy policy.

## Alternatives considered

- **Cloud memory service:** better sync and retrieval, but violates the no-backend and privacy-first principles.
- **On-device embeddings from day one:** better semantic recall, but adds model size, battery cost, and complexity; deferred behind the repository interface.
- **Vector database dependency:** unnecessary for the first release; Room with indexed keyword retrieval covers the initial scale.
