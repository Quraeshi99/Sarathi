# ADR-0013: Custom Endpoint Policy

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Users may want to use a self-hosted model, a LAN inference server, or an OpenAI-compatible aggregator. Allowing arbitrary HTTP endpoints would expose API keys and screen data to interception.

## Decision

Allow custom OpenAI-compatible endpoints over HTTPS only. Permit cleartext HTTP solely for loopback and explicitly confirmed private LAN addresses, with a visible warning. Custom headers and keys use the same encrypted storage. The app validates the URL, rejects non-HTTP schemes, and shows the exact host that will receive data.

## Consequences

- Users gain provider freedom without weakening transport security by default.
- Local inference on a LAN remains possible for advanced users.
- A misconfigured endpoint can still receive screen content; the confirmation screen makes this explicit.
- Endpoint validation and warning behavior require tests.
