# Phase 1 — Project Scaffold and Build

**Status:** Complete
**Depends on:** Phase 0
**Outcome:** A clean, modular Android project that builds on CI and locally, with design tokens, dependency injection, and quality gates in place.

## Deliverables

- Gradle project with version catalog and wrapper.
- All modules listed in `docs/ARCHITECTURE.md`.
- CI workflow that builds and tests on every push and pull request.
- Design system module with theme, color, type, spacing, and shape tokens.
- Baseline static analysis and formatting configuration.

## Tasks

### Repository and Gradle

- [x] Create `settings.gradle.kts` with plugin and dependency resolution management.
- [x] Create root `build.gradle.kts` and `gradle.properties` with consistent JVM and Kotlin settings.
- [x] Add Gradle wrapper pinned to the agreed Gradle version.
- [x] Create `gradle/libs.versions.toml` with Android Gradle Plugin, Kotlin, Compose, Hilt, Coroutines, Room, OkHttp, and test libraries.
- [x] Set package namespace root to `com.quraeshi.sarathi` and application ID `com.quraeshi.sarathi`.
- [x] Configure `minSdk 26`, `targetSdk 36`, and `compileSdk 36`.
- [x] Add `local.properties.example` and confirm `local.properties` is ignored.
- [x] Add baseline `.editorconfig` for Kotlin, XML, and Markdown formatting.

### Modules

- [x] Create `:app` application module with `Application` class, Hilt entry point, and `MainActivity`.
- [x] Create `:core-common` with `Result` types, dispatcher qualifiers, and logger interface.
- [x] Create `:core-model` with domain model placeholders and the shared action schema package.
- [x] Create `:core-agent` module depending only on `:core-model` and `:core-common`.
- [x] Create `:core-data` with repository interfaces and storage placeholders.
- [x] Create `:core-network` with HTTP client and provider interface placeholders.
- [x] Create `:core-designsystem` with Material 3 theme and tokens from `docs/DESIGN.md`.
- [x] Create `feature-*` modules: onboarding, chat, live, overlay, avatar, memory, settings.
- [x] Create `service-*` modules: accessibility, capture, live, scheduler.
- [x] Add module dependency rules to the build and verify no feature depends on another feature.

### Quality gates

- [x] Configure Spotless or ktlint for Kotlin and XML formatting.
- [x] Configure Detekt with a project baseline and fail on new issues.
- [x] Configure Android Lint with abort-on-error for release builds.
- [x] Add JUnit 5, Turbine, Robolectric, MockWebServer, and Compose UI test dependencies.
- [x] Add a first unit test for `:core-common` and a first Compose preview test for `:core-designsystem`.
- [x] Add GitHub Actions workflow running format check, Detekt, unit tests, and debug build.
- [x] Upload debug APK as a workflow artifact for pull requests.
- [x] Confirm `./gradlew :app:assembleDebug` succeeds from a clean checkout.
- [x] Record the build environment and commands in `docs/DEVELOPMENT.md` if anything differs.

## Verification

- Date: 2026-12-15
- Environment: Ubuntu 22.04, JDK 21, Android SDK Platform 36, Build Tools 36.0.0, Gradle 8.13.
- `./gradlew spotlessCheck detekt testDebugUnitTest :app:assembleDebug` passed on the build host.
- Unit tests: 7 passed (4 in `:core-common`, 3 in `:core-designsystem`).
- Debug APK produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Exit criteria

- CI is green on `main`.
- All modules compile and the app installs and launches an empty home screen.
- Formatting, Detekt, and lint pass with no suppressions beyond documented baseline entries.
- Design tokens match `docs/DESIGN.md` and are covered by previews.
- No secrets, keystores, or `local.properties` are committed.
