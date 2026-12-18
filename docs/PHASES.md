# Phase Index

Sarathi is built phase by phase. Each phase has a dedicated checklist with small, independently completable tasks. A phase starts only when its dependencies in `docs/ROADMAP.md` are complete and ends with a review against the definition of done in `docs/DEVELOPMENT.md`.

## Status

| Phase | Name | Status | Checklist |
| --- | --- | --- | --- |
| 0 | Foundations | Complete | [phase-00-foundations.md](phases/phase-00-foundations.md) |
| 1 | Project scaffold and build | Complete | [phase-01-scaffold.md](phases/phase-01-scaffold.md) |
| 2 | Onboarding and shell UI | Complete (device smoke test pending) | [phase-02-onboarding.md](phases/phase-02-onboarding.md) |
| 3 | Agent core (text mode) | Code complete (device verification pending) | [phase-03-agent-core.md](phases/phase-03-agent-core.md) |
| 4 | Vision loop | Not started | [phase-04-vision.md](phases/phase-04-vision.md) |
| 5 | Live voice | Not started | [phase-05-live-voice.md](phases/phase-05-live-voice.md) |
| 6 | Overlay assistant | Not started | [phase-06-overlay.md](phases/phase-06-overlay.md) |
| 7 | Avatar system | Not started | [phase-07-avatar.md](phases/phase-07-avatar.md) |
| 8 | Persona, memory, threads and scheduling | In progress (local storage and chat history) | [phase-08-memory.md](phases/phase-08-memory.md) |
| 9 | Providers, BYOK and credential vault | In progress (registry, keys, routing UI, vault foundation; adapters and fill wiring open) | [phase-09-providers.md](phases/phase-09-providers.md) |
| 10 | Safety, privacy, polish | In progress (safety hardening and data-flow screen; device checks open) | [phase-10-safety-polish.md](phases/phase-10-safety-polish.md) |
| 11 | Beta and release | Not started | [phase-11-beta-release.md](phases/phase-11-beta-release.md) |

## Working a phase

1. Read the phase file and the linked architecture and design sections.
2. Pick the first unchecked task whose dependencies are satisfied.
3. Implement it with tests, update the checkbox, and commit.
4. At the end of the phase, run every exit criterion and record the result in the phase file.

## Task format

- `[ ]` not started
- `[x]` complete and verified

Every completed task must meet the definition of done in `docs/DEVELOPMENT.md`.
