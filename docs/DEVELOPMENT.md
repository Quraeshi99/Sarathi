# Development Guide

## 1. Prerequisites

| Tool | Version |
| --- | --- |
| JDK | 21 |
| Android SDK | Platform 36, Build Tools 36.x |
| Gradle | 8.7 or newer via wrapper |
| Kotlin | Latest stable supported by the Android Gradle Plugin |
| Android Studio | Latest stable |

The reference build environment is a headless Linux host with JDK 21, Android SDK, and Gradle. Builds must not depend on a specific IDE.

## 2. First-time setup

```bash
git clone https://github.com/Quraeshi99/Sarathi.git
cd Sarathi
cp local.properties.example local.properties   # set sdk.dir
./gradlew :app:assembleDebug
```

`local.properties`, keystores, and any file containing keys are ignored by Git and must never be committed.

## 3. Repository conventions

```
app/                     Application module, navigation host, DI entry points
core/common/             Result types, dispatchers, logging, extensions
core/model/              Domain models, action schema, provider interfaces
core/data/               Repositories, Room, DataStore, keystore access
core/network/            HTTP and WebSocket clients, provider adapters
core/designsystem/       Theme, tokens, shared composables
feature-*/               Screen-level modules with their own ViewModels
service-*/               Accessibility, capture, live session, and scheduling services
docs/                    Documentation and phase checklists
```

## 4. Branching and commits

- `main` is always buildable.
- Branch naming: `feature/phase-03-agent-core`, `fix/overlay-drag`, `docs/roadmap`.
- Commit format: Conventional Commits. Example: `feat(agent): add action schema validation`.
- One logical change per commit. No mixed refactor and feature commits.
- Pull requests reference the phase task they complete.

## 5. Coding standards

### Kotlin

- Official Kotlin style guide, four-space indentation, trailing commas in multi-line declarations.
- One public class or interface per file.
- Immutable models; `val` over `var`; explicit types for public APIs.
- Sealed interfaces for state and events.
- No `!!`. No silent `catch`. No `GlobalScope`.
- Coroutines: inject dispatchers, use `supervisorScope` where partial failure is acceptable.
- Logging through a project logger interface; never `println`.

### Compose

- Stateless composables take state and callbacks; stateful wrappers are separate.
- Previews for every screen and reusable component.
- No business logic in composables.
- Strings and dimensions from resources and design tokens.

### Services

- Accessibility, projection, and audio logic live behind interfaces in `service-*` modules.
- Services expose `StateFlow` for status and accept commands through bound interfaces.
- Every service handles process death and permission revocation gracefully.

## 6. Definition of done

A task is complete when:

1. Code compiles and the module's tests pass.
2. New behavior has unit tests; Android-framework behavior has instrumentation or Robolectric coverage.
3. Public APIs have KDoc.
4. No new lint errors, hardcoded strings, or unused resources.
5. The phase checklist entry is updated.
6. Documentation is updated if behavior or architecture changed.
7. The change is committed with a Conventional Commit message.

## 7. Checks before every commit

```bash
./gradlew spotlessCheck        # formatting
./gradlew detekt               # static analysis
./gradlew testDebugUnitTest    # unit tests
./gradlew :app:assembleDebug   # build
```

Phase completion additionally requires:

```bash
./gradlew connectedDebugAndroidTest   # on a connected device or emulator
./gradlew :app:assembleRelease        # release build without signing errors
```

## 8. CI

GitHub Actions runs on every push and pull request:

1. Formatting and static analysis
2. Unit tests
3. Debug build
4. Artifact upload for pull requests

Release workflows are described in `docs/RELEASE.md`.

## 9. Review checklist

- Does the change match the phase scope and architecture documents?
- Are permissions unchanged or documented?
- Are secrets, keys, or user data logged anywhere?
- Are error paths handled and visible to the user?
- Is the UI accessible and localized?
- Is the APK size impact justified?

## 10. Dependency policy

- Prefer AndroidX and platform APIs.
- Pin versions through the Gradle version catalog.
- New dependency requires a short justification in the pull request and, for significant additions, an ADR.
- Avoid on-device ML runtimes until a dedicated phase justifies them.
