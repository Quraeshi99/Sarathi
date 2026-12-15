# Phase 5 — Live Voice

**Status:** Not started
**Depends on:** Phase 4
**Outcome:** A realtime voice conversation that can hand off intents to the agent while audio streams to and from the selected provider.

## Deliverables

- Live session foreground service owning microphone and playback.
- WebSocket audio transport with reconnect and backoff.
- Provider adapter for at least one realtime provider and one speech-to-text plus text-to-speech path.
- Barge-in and stop handling.
- Live session UI with transcript and status.

## Tasks

### Audio capture and playback

- [ ] Implement 16 kHz mono microphone capture with a bounded ring buffer.
- [ ] Implement playback through `AudioTrack` with a jitter buffer and volume control.
- [ ] Handle audio focus loss, route changes, and Bluetooth headset connection.
- [ ] Release the microphone and audio track on session end, app kill, or permission revocation.
- [ ] Add unit tests for buffer boundaries and instrumentation tests for start and stop.

### Transport

- [ ] Define the realtime session contract: audio in, audio out, transcript events, tool or action events, errors.
- [ ] Implement WebSocket transport with TLS, ping, reconnect, and exponential backoff.
- [ ] Enforce a maximum reconnect count and surface a terminal error to the UI.
- [ ] Add MockWebServer tests for streaming, partial frames, disconnects, and error payloads.
- [ ] Ensure the API key is read from encrypted storage and never logged.

### Provider adapters

- [ ] Implement the selected realtime provider adapter behind the conversation interface.
- [ ] Implement a fallback path: speech-to-text, text model, text-to-speech for providers without realtime audio.
- [ ] Normalize transcripts and assistant replies into shared conversation events.
- [ ] Detect provider capability gaps and explain them in settings instead of failing silently.
- [ ] Add contract tests with recorded synthetic audio fixtures.

### Session behavior

- [ ] Implement session start, pause, resume, and stop with a single owner of the microphone.
- [ ] Implement barge-in when supported and a local mute that stops uplink immediately.
- [ ] Route explicit commands to the agent runtime and speak the outcome.
- [ ] Handle screen-off, rotation, and process death without leaking audio.
- [ ] Add a session time limit and a data usage estimate in settings.

### Live UI

- [ ] Build the live session screen with avatar placeholder, status, transcript, and stop control.
- [ ] Show a persistent banner that microphone and optionally screen are shared.
- [ ] Show connection state, reconnecting state, and terminal errors.
- [ ] Add Compose UI tests for state transitions and stop behavior.

## Exit criteria

- A live conversation works end to end on the reference device with the configured provider.
- Stop and mute take effect immediately and release audio resources.
- Reconnect recovers from a transient network drop without duplicating audio.
- No audio is persisted by default and no key appears in logs.
- Session cost and duration limits are visible to the user.
