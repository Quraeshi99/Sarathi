# ADR-0012: Live Audio over WebSocket

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Live conversation requires bidirectional, low-latency audio and event streaming. HTTP request-response is unsuitable, and vendor-specific SDKs would couple the app to one provider.

## Decision

Use WebSocket as the transport for realtime sessions, with a provider-neutral event contract for audio input, audio output, transcripts, tool or action events, and errors. Implement reconnect with exponential backoff and a bounded retry count. Provide a fallback path using speech-to-text, a text model, and text-to-speech for providers without realtime audio.

## Consequences

- One transport abstraction supports multiple providers.
- Audio must be buffered carefully to avoid drift and duplicated playback after reconnect.
- TLS is mandatory; keys travel only in headers or the initial handshake.
- Provider-specific quirks live in adapters, not in the session service.
- Testing uses MockWebServer with synthetic audio frames and disconnect scenarios.
