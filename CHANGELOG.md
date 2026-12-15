# Changelog

All notable changes to Sarathi are documented in this file.

The format follows Keep a Changelog and the project uses semantic versioning.

## [Unreleased]

### Added

- Repository documentation: product definition, architecture, design, roadmap, phase checklists, development guide, testing strategy, release guide, permission and policy notes.
- Architecture decision records for stack, modularity, accessibility control, screen capture, dual-brain model routing, key storage, avatar strategy, memory, licensing, action schema, and live audio transport.
- Repository policies: privacy policy, security policy, contributing guide, changelog, and agent rules.
- Phase 1: modular Gradle scaffold with 17 library modules and the application module, version catalog, Gradle 8.13 wrapper, Material 3 design tokens and previews, Hilt entry points, CI workflow, Spotless/ktlint, Detekt, and Android Lint configuration.
- Initial unit tests for core result types and design tokens.
- Phase 2: onboarding wizard (welcome, personalization, provider selection, permission checklist with deep links, avatar choice, ready), a DataStore-backed `SettingsRepository` with corruption recovery and enum fallbacks, the home shell with assistant bar, empty state and step log, a settings shell covering every designed section, an assistant identity editor with live preview, an About screen, root navigation with Home/Live/Memory/Settings and an onboarding gate, English and Hindi strings, `26` JVM unit tests, and Compose UI tests.
- Planning expansion for local persona, chat history, long-term memory, main and side chats, WorkManager-based scheduled reminders and user-approved tasks, and a local encrypted credential vault with brokered fill; added ADRs 0014–0017 and the `:service-scheduler` module scaffold.

[Unreleased]: https://github.com/Quraeshi99/Sarathi/commits/main
