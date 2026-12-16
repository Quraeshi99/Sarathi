# Sarathi

> **Your phone, by voice.** An open-source Android agent that understands what you say, sees your screen, and operates your device for you.

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Status](https://img.shields.io/badge/status-planning-orange.svg)](docs/ROADMAP.md)

Sarathi is a free and open-source Android application that lets users control their phone with voice or text. It combines live conversation with an action agent that can look at the screen and perform taps, scrolls, typing, and app launches using Android's public accessibility APIs.

The project is inspired by the idea of desktop agent tools such as Opensky and OpenAI Skydive, reimagined as a native, mobile-first product. No code is shared with those projects; the Android implementation is written from scratch.

## Why Sarathi

- **Mobile first.** Desktop agents focus on macOS, Windows and Linux. Sarathi is built for Android from day one.
- **Bring your own key.** Choose any model provider, or a custom OpenAI-compatible endpoint. No vendor lock-in.
- **Private by design.** No backend, no analytics, no telemetry. API keys are stored on-device in encrypted storage. Memory stays on the phone unless the user explicitly configures a cloud provider.
- **User in control.** Every capability is granted explicitly, a persistent stop control is always reachable, and risky actions require confirmation.

## Planned highlights

- Live voice conversation and text commands
- Screen-aware action planning with a structured action schema
- Full control surface: tap, long-press, swipe, scroll, type, back/home, open app, wait, ask user
- Two-brain model routing: a realtime voice model for conversation and a vision model for precise actions
- Selectable voice and model providers, with a setup wizard and no forced defaults
- Avatar system with two options: a lightweight **Orb** and an animated **2D Character** with lip-sync
- Named assistant persona and user profile with configurable role, tone, and instructions
- Local-only chat history and long-term memory with review, export, and deletion controls
- Main chat plus parallel side chats with explicit merge
- Local scheduled reminders and user-approved tasks with fail-closed safety
- Local encrypted credential vault with biometric lock and brokered fill so passwords never reach the model or provider
- Floating assistant overlay

## Platform requirements

| Requirement | Minimum | Recommended |
| --- | --- | --- |
| Android | 8.0 (API 26) | 11+ (API 30), best on 13+ |
| RAM | 4 GB | 6 GB+ |
| Storage | 2 GB free | — |
| Chip | Any modern mid-range | Snapdragon 695 / Dimensity 700 class or better |

AI inference runs in the cloud through a provider chosen by the user, so processor performance is not a primary constraint. Battery and data usage matter more in live mode.

## Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3
- **Architecture:** Modular clean architecture with unidirectional data flow
- **Concurrency:** Kotlin Coroutines and Flow
- **DI:** Hilt
- **Storage:** Room, DataStore, Android Keystore-backed encrypted storage
- **Networking:** OkHttp / Ktor client, WebSocket streaming for live voice
- **Testing:** JUnit, Turbine, Robolectric, Compose UI tests, manual device matrix

## Repository layout

```text
app/            Application module, Hilt entry point and composition root
core-*/         Shared foundation modules (common, model, agent, data, network, design system)
feature-*/      Screen-level modules for onboarding, chat, live, overlay, avatar, memory, settings
service-*/      Accessibility, screen capture and live session services
docs/           Product, architecture, design, development and release documentation
docs/phases/    Phase-by-phase task checklists
docs/adr/       Architecture decision records
```

Application source code follows the module boundaries defined in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Phase 1 provides the buildable scaffold; features are implemented phase by phase.

## Documentation

| Document | Purpose |
| --- | --- |
| [docs/PRODUCT.md](docs/PRODUCT.md) | Vision, users, features, constraints and success metrics |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | System design, modules, components and data flows |
| [docs/DESIGN.md](docs/DESIGN.md) | Brand, UI flows, overlay and avatar specification |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Phase overview and milestones |
| [docs/PHASES.md](docs/PHASES.md) | Phase index with links to task checklists |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | Workflow, conventions and definition of done |
| [docs/TESTING.md](docs/TESTING.md) | Test strategy and device matrix |
| [docs/RELEASE.md](docs/RELEASE.md) | Versioning, signing and distribution |
| [docs/POLICY_NOTES.md](docs/POLICY_NOTES.md) | Android permission and store policy notes |
| [PRIVACY.md](PRIVACY.md) | Privacy policy |
| [SECURITY.md](SECURITY.md) | Vulnerability reporting and security model |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to contribute |
| [AGENTS.md](AGENTS.md) | Operating rules for AI agents working in this repository |

## Status

**Phase 3 code complete, Phase 8 storage slice landed.** A text command now goes through a strict action schema, a deterministic planner, a safety guard and the accessibility service, and the home screen shows a live step log with an approval dialog for risky steps. The planner covers a small command grammar (`open`, `tap`, `type`, `search`, `back`, `home`, `recents`, `scroll`, `wait`, `stop`) because model-backed planning needs a configured provider (Phase 9). `221` JVM unit tests pass and Detekt, Spotless, Android Lint and the debug build are green; conversation history is stored on the phone (Room) and the History tab lists, resumes and deletes conversations, while Memory and Appearance live inside Settings, where light, dark and system mode plus every Material 3 palette can be chosen and persist, a "remember that ..." message is saved locally through a redacting repository and confirmed in the chat, while Settings > Memory lists, searches, pins and deletes saved memories; the device run and the Compose instrumentation tests are still pending because the build host has no emulator.

## License

Licensed under the [MIT License](LICENSE).

## Disclaimer

Sarathi is an independent project. It is not affiliated with, endorsed by, or connected to OpenAI, Google, or any other model provider. "Skydive", "Opensky", and other names are property of their respective owners. Sarathi uses public Android APIs and requires the user to explicitly grant accessibility, screen capture, and microphone permissions.
