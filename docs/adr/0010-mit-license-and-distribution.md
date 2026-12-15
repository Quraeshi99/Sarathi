# ADR-0010: MIT License and Distribution Strategy

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

The project is intended to be free, open source, and easy for others to learn from and extend. At the same time, accessibility-based automation faces strict store review.

## Decision

License the project under MIT. Distribute builds through GitHub Releases first, with F-Droid as a possible second channel. Consider Google Play only after the beta is stable and the accessibility declaration, demo video, and Data Safety form are ready. The app remains fully functional without any paid service; users pay providers directly for model usage.

## Consequences

- Anyone can fork, modify, and redistribute, including commercially, with attribution.
- The project cannot rely on store distribution for growth at the start.
- Self-signed APKs trigger Play Protect warnings that must be documented.
- Store rejection does not block users from obtaining builds.
- The privacy policy and permission disclosures must be ready before any store submission.
