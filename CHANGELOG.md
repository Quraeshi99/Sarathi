# Changelog

All notable changes to Sarathi are documented in this file.

The format follows Keep a Changelog and the project uses semantic versioning.

## [Unreleased]

### Added

- Memory editing: any saved memory can be edited in place from Settings > Memory; edits pass through the same redaction and length rules, rejected or secret-only edits keep the old text with an inline reason, and a failed write keeps the draft open. `281` JVM unit tests.
- Session summaries: finishing a conversation writes a bounded local summary of the user's distinct requests (maximum `180` characters, three requests listed, extras counted) onto the session row; the summarizer is an interface so a provider-written summary can replace it later and fall back to this local one. `273` JVM unit tests.
- Transcript redaction: every user and assistant message passes through a shared secret masker before it is stored, so passwords, OTPs, API keys, tokens and card numbers never reach the conversation table or the conversation title; short replies and long messages are kept intact because the memory length and rejection rules do not apply to chat. `263` JVM unit tests.
- Context assembly: `PersonaRepository` exposes the assistant profile with the default fallback, and `ContextAssembler` builds each prompt from the persona, soul rules, pinned memory, recent conversation turns and remaining memory inside a fixed `1200`-token budget with deterministic truncation, reporting what was left out. Settings > Soul shows a live preview of the exact prompt and its token count. `254` JVM unit tests.
- Appearance settings: light, dark and system mode plus seven Material 3 palettes (wallpaper, Sarathi indigo, violet, ocean, forest, sunset, rose) generated from seed colours, applied live across the app, persisted in DataStore, and verified for WCAG AA contrast in unit tests.
- Settings now hosts a Memory section for persona and saved facts, and the bottom navigation shows History instead of Memory.
- Memory store schema: `memory_items` with category, pinned flag, source session, timestamps and optional expiry, a `MemoryDao`, database version 2 with a `1 -> 2` migration, the exported `2.json` schema, and a JVM migration test that runs the same SQL on real SQLite.
- Memory repository with a conservative redactor: passwords, OTPs, keys, tokens and card numbers are masked with readable placeholders before any write, and text that carries nothing usable is rejected; expiry, pinning, search and delete-all are covered by unit tests.
- App identity: an adaptive launcher icon, round icon, themed (monochrome) icon and in-app brand mark drawn from one vector source, plus `docs/brand/logo.md` describing the geometry, colours and usage rules.
- Explicit memory: a "remember that ..." message is recognised by a deterministic parser (English and Hinglish triggers, connector stripping, category hints), stored through the redacting repository and confirmed only by the assistant reply in the transcript, with no extra pop-up. Memory works even while screen control is off, because it is a local write.
- Settings > Memory lists saved memories grouped by category, with search, pin, delete and a confirmed delete-all, backed by the live local store.
- Soul: standing rules about the assistant itself (its name, tone, language, behaviour) live in their own `soul_notes` table (database version 3 with a `2 -> 3` migration and JVM migration test) and are redacted before writing. The remember parser routes each note automatically, so "remember you always reply in Hindi" becomes a soul rule and "remember that I like filter coffee" becomes a memory, each confirmed in the chat reply. Settings > Soul lists the saved rules with one-tap delete.
- Settings > Permissions shows the live status of screen control, microphone, notifications and display-over-other-apps, with one button each that requests the permission in-app or opens the exact system page for granting or revoking it; status refreshes on return. `237` JVM unit tests.
- Repository documentation: product definition, architecture, design, roadmap, phase checklists, development guide, testing strategy, release guide, permission and policy notes.
- Architecture decision records for stack, modularity, accessibility control, screen capture, dual-brain model routing, key storage, avatar strategy, memory, licensing, action schema, and live audio transport.
- Repository policies: privacy policy, security policy, contributing guide, changelog, and agent rules.
- Phase 1: modular Gradle scaffold with 17 library modules and the application module, version catalog, Gradle 8.13 wrapper, Material 3 design tokens and previews, Hilt entry points, CI workflow, Spotless/ktlint, Detekt, and Android Lint configuration.
- Initial unit tests for core result types and design tokens.
- Phase 2: onboarding wizard (welcome, personalization, provider selection, permission checklist with deep links, avatar choice, ready), a DataStore-backed `SettingsRepository` with corruption recovery and enum fallbacks, the home shell with assistant bar, empty state and step log, a settings shell covering every designed section, an assistant identity editor with live preview, an About screen, root navigation with Home/Live/Settings and an onboarding gate, English and Hindi strings, `26` JVM unit tests, and Compose UI tests.
- Phase 3: strict action schema with kotlinx-serialization parsing and bounds validation in `:core-model`, a deterministic `RuleBasedPlanner` with an app catalog, a `ScriptedPlanner` for tests, the `DefaultSafetyGuard` (secure screens, password fields, risky intents, delete key), the `AgentRunner` loop with step budget, retry, consecutive-failure limit, kill switch and step records, the accessibility service with a bounded node snapshot that drops password text, gesture dispatch, key actions and app launch, a state-driven home screen with live step log, confirmation dialog and accessibility banner, Hilt wiring for the runtime, English and Hindi strings, a "What Sarathi sees" debug screen, a search-button fallback before typing, chained commands ("open settings and search battery"), text entry that finds a visible text box when nothing is focused, partial-label tap fallback, app-name matching that accepts singular and plural forms ("open setting"), short typos with a visible correction, and clearer unknown-app guidance, a 3-step in-app accessibility setup guide that deep-links to the system screen, and `132` JVM unit tests plus Compose UI tests for the chat surface.
- Phase 8 storage slice: Room schema for sessions, messages and steps with cascade deletes, exported schema and an `allowBackup="false"` guarantee that the database never leaves the phone; `ConversationRepository` with room implementations on an injected IO dispatcher, an `ActiveSessionStore` that resumes the latest conversation, a home screen that reads the stored conversation as its single source of truth with a "new chat" action, and a History screen listing conversations with previews, resume and two-step delete; `221` JVM unit tests.
- Planning expansion for local persona, chat history, long-term memory, main and side chats, WorkManager-based scheduled reminders and user-approved tasks, and a local encrypted credential vault with brokered fill; added ADRs 0014–0017 and the `:service-scheduler` module scaffold.

### Fixed

- The memory search no longer returns items whose expiry has passed.
- The selected theme now reaches every Material 3 role: surface containers, outline variants, inverse and tertiary colours were left on the baseline palette, so chat bubbles, the assistant orb and other surfaces kept their default tint. A unit test now fails if any theme leaves a hue-carrying role on the baseline.
- Chat bubbles use `surfaceContainerHighest` with an outline, and the assistant orb takes its core and rings from the active scheme instead of hardcoded white.
- Screen transitions dropped from the Navigation Compose default of 700 ms to 160 ms, and the window background follows the chosen surface so no wrong colour flashes behind the app.
- The new-chat button now clears the conversation immediately, closes the previous session without blocking the screen, and can no longer be overwritten by the cold-start restore of the last conversation.

[Unreleased]: https://github.com/Quraeshi99/Sarathi/commits/main
