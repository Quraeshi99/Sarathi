# ADR-0011: Single Shared Action Schema

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Actions are produced by model providers, validated by the safety guard, executed by the accessibility service, and rendered in the step log. If each layer defines its own format, mismatches cause silent failures and unsafe execution.

## Decision

Define one strongly typed action schema in `:core-model`, with strict JSON parsing at the provider boundary. The same types flow through validation, execution, logging, and UI. Unknown actions, missing fields, wrong types, and out-of-bounds values are rejected before execution.

## Consequences

- One place to add or change an action, with compiler and test coverage.
- Providers must conform to the schema; prompts include the schema and examples.
- Schema evolution requires a versioned migration and updates to prompts and tests.
- The safety guard can reason about a closed set of actions rather than free-form text.
