# Phase 4 — Vision Loop

**Status:** Not started
**Depends on:** Phase 3
**Outcome:** The agent can capture the screen, send a downscaled frame to a vision model, and act on what it sees with accurate coordinates.

## Deliverables

- MediaProjection capture service with foreground notification and stop control.
- Frame pipeline with downscaling, compression, and secure-screen detection.
- Vision action provider that returns validated plans from a screenshot.
- Coordinate mapping from model space to device space.
- Token and cost controls for image requests.

## Tasks

### Capture service

- [ ] Declare the media projection foreground service with the correct service type.
- [ ] Implement the system consent flow and persist the projection token for the session only.
- [ ] Capture a single frame on demand through `ImageReader`.
- [ ] Detect `FLAG_SECURE` and protected windows and return a typed "screen protected" result.
- [ ] Stop capture automatically when the task ends, the screen locks, or the user stops.
- [ ] Show a persistent notification with the active app name and a stop action.
- [ ] Add instrumentation tests for start, stop, permission denial, and secure-screen handling.

### Frame pipeline

- [ ] Downscale frames to the configured maximum dimension while preserving aspect ratio.
- [ ] Compress to JPEG or WebP with a configurable quality and size ceiling.
- [ ] Record capture, downscale, and encode timings against the performance budget.
- [ ] Ensure frames are held in memory only and cleared after the request.
- [ ] Add unit tests for scaling math, aspect ratio, and size limits.

### Vision provider

- [ ] Define the vision request contract: instruction, frame, screen size, node summary, and history.
- [ ] Implement an OpenAI-compatible vision adapter with streaming disabled for planning.
- [ ] Implement a provider-agnostic prompt that requests a single JSON action.
- [ ] Parse and validate the response through the Phase 3 schema and safety guard.
- [ ] Map normalized or model coordinates to device pixels using the captured frame size and display metrics.
- [ ] Reject stale or out-of-bounds coordinates and request a new plan.
- [ ] Add MockWebServer tests for success, malformed response, auth failure, rate limit, and timeout.

### Integration

- [ ] Route vision tasks through the agent loop when a screen frame is required.
- [ ] Show the captured frame indicator and the current action in the step log.
- [ ] Add a per-task image request limit and a user-visible cost warning in settings.
- [ ] Add an integration test using synthetic screen fixtures and a mock vision provider.
- [ ] Run the manual script on a real device for search, scroll, and tap accuracy.

## Exit criteria

- The agent completes a multi-step task using vision alone with at least 85% success on the reference device matrix.
- Protected screens produce a clear message and no retry loop.
- Frame capture and downscale stay within the 120 ms budget on the reference device.
- No frame is written to disk by default.
- Vision request limits and cost warnings are enforced and documented.
