# ADR-0003: Modular Clean Architecture

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

The app combines UI, agent planning, provider networking, accessibility, capture, audio, memory, and avatar rendering. A single module would couple privileged services to UI code and make testing difficult.

## Decision

Use a modular clean architecture with `app`, `core-*`, `feature-*`, and `service-*` modules as defined in `docs/ARCHITECTURE.md`. Dependencies point inward: presentation to domain to data. Platform services are accessed through interfaces. Features never depend on other features.

## Consequences

- Privileged code is isolated and testable behind interfaces.
- Build times increase with module count, mitigated by Gradle configuration cache and parallel builds.
- Module boundaries must be reviewed in pull requests; violations are treated as defects.
- The agent loop lives in `:core-agent` and has no Android UI dependency.
