# ADR-0015: Local Scheduling with WorkManager

- **Status:** Accepted
- **Date:** 2026-12-15

## Context

Users want the assistant to schedule reminders and user-approved tasks, similar to a personal assistant. Android restricts background execution and exact alarms, and unattended automation carries safety and privacy risk.

## Decision

Implement scheduling locally in `:service-scheduler` using WorkManager for one-time and periodic work. Persist scheduled items in a local `scheduled_tasks` table. Do not request exact alarm access by default; reminders are best-effort within system power limits and must explain this.

Reminders post a notification and can open the related thread. Automations invoke the agent runtime only through a foreground-safe entry point, only when the device is unlocked and required permissions are present, and only for action classes approved for unattended use. Financial, destructive, and account-changing actions are blocked when unattended. Missed or blocked runs fail closed with a clear reason and user notification.

## Consequences

- No new exact-alarm permission; timing may drift under Doze and OEM battery management.
- `POST_NOTIFICATIONS` is required on Android 13 and later, requested before scheduling.
- WorkManager handles reboot persistence; the app reconciles schedules on time zone and clock changes.
- Scheduled automations have a narrower safety envelope than interactive sessions and need dedicated tests.
- WorkManager adds a small dependency to `:service-scheduler` only.
