# Contributing to Sarathi

Thank you for considering a contribution. Sarathi is an Android-first open-source project and follows the rules in `AGENTS.md`.

## 1. Before you start

1. Read `README.md`, `AGENTS.md`, `docs/ARCHITECTURE.md`, and the task list for the current phase in `docs/phases/`.
2. Open or find an issue for the task you intend to work on. For new features, wait for scope agreement before writing code.
3. Keep changes aligned with the current phase unless maintainers agree otherwise.

## 2. Development setup

See `docs/DEVELOPMENT.md` for prerequisites, build commands, coding standards, and the definition of done. The reference environment is JDK 21, Android SDK Platform 36, and Gradle through the wrapper.

## 3. Workflow

1. Fork the repository and create a branch: `feature/phase-NN-short-name`, `fix/short-name`, or `docs/short-name`.
2. Make small, focused commits using Conventional Commits.
3. Add or update tests with every behavior change.
4. Run formatting, static analysis, unit tests, and a debug build before pushing.
5. Open a pull request describing the task, what changed, how it was verified, and what remains unverified.

Pull requests that include unrelated refactoring, undocumented permissions, new telemetry, or committed secrets will not be merged.

## 4. Reporting bugs

Use GitHub Issues and include:

- App version or commit.
- Device model, Android version, and OEM skin.
- Steps to reproduce and expected versus actual behavior.
- Whether accessibility, screen capture, and overlay were enabled.

Never attach real API keys, transcripts, or screenshots containing personal information. Redact or use synthetic examples.

## 5. Suggesting features

Open an issue describing the user problem first, not only the solution. Features that are out of scope for the current milestone may be accepted in the roadmap backlog.

## 6. Documentation and localization

- All documentation, code, comments, and commit messages are written in English.
- User-facing strings are added to `res/values/strings.xml` first and localized through resource files.
- Update documents when behavior, architecture, permissions, or data handling changes.

## 7. Licensing

By contributing, you agree that your contributions are licensed under the MIT License in `LICENSE`.
