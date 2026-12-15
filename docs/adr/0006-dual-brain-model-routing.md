# ADR-0006: Dual-Brain Model Routing

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

A realtime voice model is optimized for low-latency conversation but is weaker at precise screen understanding and structured action output. A vision model is better at planning actions but unsuitable for natural live conversation. Using one model for both produces either poor conversation or unreliable actions.

## Decision

Default to dual-brain routing: a conversation provider handles live audio and dialogue, and an action provider handles screen-aware planning with a structured action schema. Users may select single-model mode, but the app explains the accuracy trade-off. Both providers are configured independently and may use different vendors.

## Consequences

- Better conversation quality and better action accuracy than a single model.
- Two API keys or endpoints may be required, and cost is split across providers.
- The agent runtime depends only on the `ConversationProvider` and `ActionProvider` interfaces, so adapters are replaceable.
- Onboarding must explain the distinction without overwhelming the user.
- Single-model mode remains available for simplicity and offline or local endpoints.
