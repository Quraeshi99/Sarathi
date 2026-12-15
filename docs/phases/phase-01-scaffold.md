# Phase 1 — Project Scaffold and Build

**Status:** Not started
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

- [ ] Create `settings.gradle.kts` with plugin and dependency resolution management.
- [ ] Create root `build.gradle.kts` and `gradle.properties` with consistent JVM and Kotlin settings.
- [ ] Add Gradle wrapper pinned to the agreed Gradle version.
- [ ] Create `gradle/libs.versions.toml` with Android Gradle Plugin, Kotlin, Compose, Hilt, Coroutines, Room, OkHttp, and test libraries.
- [ ] Set package namespace root to `com.quraeshi.sarathi` and application ID `com.quraeshi.sarathi`.
- [ ] Configure `minSdk 26`, `targetSdk 36`, and `compileSdk 36`.
- [ ] Add `local.properties.example` and confirm `local.properties` is ignored.
- [ ] Add baseline `.editorconfig` for Kotlin, XML, and Markdown formatting.

### Modules

- [ ] Create `:app` application module with `Application` class, Hilt entry point, and `MainActivity`.
- [ ] Create `:core-common` with `Result` types, dispatcher qualifiers, and logger interface.
- [ ] Create `:core-model` with domain model placeholders and the shared action schema package.
- [ ] Create `:core-agent` module depending only on `:core-model` and `:core-common`.
- [ ] Create `:core-data` with repository interfaces and storage placeholders.
- [ ] Create `:core-network` with HTTP client and provider interface placeholders.
- [ ] Create `:core-designsystem` with Material 3 theme and tokens from `docs/DESIGN.md`.
- [ ] Create `feature-*` modules: onboarding, chat, live, overlay, avatar, memory, settings.
- [ ] Create `service-*` modules: accessibility, capture, live.
- [ ] Add module dependency rules to the build and verify no feature depends on another feature.

### Quality gates

- [ ] Configure Spotless or ktlint for Kotlin and XML formatting.
- [ ] Configure Detekt with a project baseline and fail on new issues.
- [ ] Configure Android Lint with abort-on-error for release builds.
- [ ] Add JUnit 5, Turbine, Robolectric, MockWebServer, and Compose UI test dependencies.
- [ ] Add a first unit test for `:core-common` and a first Compose preview test for `:core-designsystem`.
- [ ] Add GitHub Actions workflow running format check, Detekt, unit tests, and debug build.
- [ ] Upload debug APK as a workflow artifact for pull requests.
- [ ] Confirm `./gradlew :app:assembleDebug` succeeds from a clean checkout.
- [ ] Record the build environment and commands in `docs/DEVELOPMENT.md` if anything differs.

## Exit criteria

- CI is green on `main`.
- All modules compile and the app installs and launches an empty home screen.
- Formatting, Detekt, and lint pass with no suppressions beyond documented baseline entries.
- Design tokens match `docs/DESIGN.md` and are covered by previews.
- No secrets, keystores, or `local.properties` are committed.
