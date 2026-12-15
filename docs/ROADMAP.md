# Roadmap

Sarathi is delivered in phases. Each phase has a checklist in `docs/phases/` and ends with a review against the definition of done in `docs/DEVELOPMENT.md`.

## Phase overview

| Phase | Name | Outcome | Depends on |
| --- | --- | --- | --- |
| 0 | Foundations | Repository, documentation, conventions, ADRs | — |
| 1 | Project scaffold and build | Buildable modular Android app, CI, design tokens | 0 |
| 2 | Onboarding and shell UI | Setup wizard, permissions checklist, settings shell | 1 |
| 3 | Agent core (text mode) | Text command to validated action to execution | 2 |
| 4 | Vision loop | Screen capture, vision planning, coordinate scaling | 3 |
| 5 | Live voice | Realtime audio streaming, TTS, live session service | 4 |
| 6 | Overlay assistant | Floating bubble, stop control, cross-app invocation | 5 |
| 7 | Avatar system | Orb and 2D Character with state machine and lip-sync | 6 |
| 8 | Persona, memory, threads and scheduling | Local persona, chat history, memory, side chats, reminders and scheduled tasks | 7 |
| 9 | Providers, BYOK and credential vault | Provider manager, encrypted keys, local vault with brokered fill, custom endpoints | 8 |
| 10 | Safety, privacy, polish | Guard rails, redaction, localization, accessibility audit | 9 |
| 11 | Beta and release | Signed beta, GitHub release, store preparation | 10 |

## Milestones

| Milestone | Included phases | Definition |
| --- | --- | --- |
| M0 Planning complete | 0 | Documentation approved |
| M1 Walking skeleton | 1-2 | App installs, onboarding completes, settings persist |
| M2 Text agent | 3 | Text command performs a real action on screen |
| M3 Seeing agent | 4 | Agent taps what it sees with coordinate accuracy |
| M4 Talking agent | 5-6 | Live voice conversation and overlay control |
| M5 Personal agent | 7-8 | Avatar, named persona, local memory, chat history, side chats, scheduled tasks |
| M6 Public beta | 9-11 | Signed release on GitHub |

## Sequencing rules

- Do not start a phase before its dependency is complete.
- A phase may ship internal improvements early, but its deliverables must be complete before the next phase begins.
- Scope changes require an ADR update and a roadmap update in the same pull request.

## Estimated effort

Estimates assume one developer and the reference build environment. They are planning aids, not commitments.

| Phase | Estimate |
| --- | --- |
| 0 | 1 day |
| 1 | 2-3 days |
| 2 | 3-4 days |
| 3 | 4-6 days |
| 4 | 3-5 days |
| 5 | 5-7 days |
| 6 | 2-3 days |
| 7 | 4-6 days |
| 8 | 8-10 days |
| 9 | 2-3 days |
| 10 | 3-4 days |
| 11 | 2-3 days |

## Out of scope for the first public beta

- On-device language models
- iOS and desktop clients
- Cloud sync and user accounts
- Photo or AI-generated avatar
- Vector memory and semantic retrieval
- Multi-device orchestration
