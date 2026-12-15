# ADR-0009: Local-First Memory with Room

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Memory improves assistance but is sensitive: it can contain transcripts, app usage, and personal preferences. The project has no backend and does not want to operate one.

## Decision

Store sessions, messages, actions, and memory items in a local Room database. Summaries are generated after a session and stored as memory items. Retrieval in the first release uses recency and keyword matching with a token budget; embeddings are deferred. Users can inspect, edit, delete, and export memory, and can disable memory entirely.

## Consequences

- No developer-side data collection and no account system.
- Memory does not sync across devices.
- Database migrations and size limits are required from the first release.
- Redaction must run before persistence to avoid storing secrets or protected field values.
- Semantic retrieval can be added later behind the same repository interface.
