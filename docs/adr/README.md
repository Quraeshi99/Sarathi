# Architecture Decision Records

This directory records significant technical decisions for Sarathi. Each record states the context, the decision, and its consequences. Records are immutable once accepted; a later record supersedes an earlier one when a decision changes.

## Index

| ADR | Title | Status |
| --- | --- | --- |
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions | Accepted |
| [0002](0002-native-android-kotlin-compose.md) | Native Android with Kotlin and Jetpack Compose | Accepted |
| [0003](0003-modular-clean-architecture.md) | Modular clean architecture | Accepted |
| [0004](0004-accessibility-service-for-control.md) | Accessibility service for device control | Accepted |
| [0005](0005-mediaprojection-for-capture.md) | MediaProjection for screen capture | Accepted |
| [0006](0006-dual-brain-model-routing.md) | Dual-brain model routing | Accepted |
| [0007](0007-keystore-byok-storage.md) | Keystore-backed BYOK key storage | Accepted |
| [0008](0008-avatar-orb-and-character.md) | Avatar strategy: Orb and 2D Character | Accepted |
| [0009](0009-local-first-memory.md) | Local-first memory with Room | Accepted |
| [0010](0010-mit-license-and-distribution.md) | MIT license and distribution strategy | Accepted |
| [0011](0011-single-action-schema.md) | Single shared action schema | Accepted |
| [0012](0012-live-audio-websocket.md) | Live audio over WebSocket | Accepted |
| [0013](0013-custom-endpoint-policy.md) | Custom endpoint policy | Accepted |
| [0014](0014-local-first-persona-memory.md) | Local-first persona and memory model | Accepted |
| [0015](0015-local-scheduling-workmanager.md) | Local scheduling with WorkManager | Accepted |
| [0016](0016-conversation-threads.md) | Main and side conversation threads | Accepted |
| [0017](0017-local-credential-vault.md) | Local credential vault with brokered fill | Accepted |

## Creating a record

Copy `template.md`, assign the next number, and open a pull request. A record is accepted when it is merged. Do not edit accepted records to change a decision; add a new record and mark the old one as superseded.
