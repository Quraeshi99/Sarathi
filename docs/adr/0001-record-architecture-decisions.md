# ADR-0001: Record Architecture Decisions

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Sarathi is a multi-phase project with an evolving architecture. Decisions about permissions, model routing, storage, and distribution carry long-term consequences and are easy to forget or accidentally reverse.

## Decision

Record every significant architectural decision as a numbered ADR in `docs/adr/`. A decision that changes a previous one creates a new record and marks the old one as superseded. Implementation must not diverge from an accepted ADR without a new record.

## Consequences

- Reviewers and future contributors can understand why the system is built this way.
- Changes require a short written proposal, which slows down risky decisions deliberately.
- The ADR set becomes part of the definition of done for architecture-affecting tasks.
