# Android Permission and Store Policy Notes

This document records every privileged capability Sarathi uses, why it is needed, and the constraints that follow from Android platform behavior and store policy. It must be updated whenever a permission is added, removed, or repurposed.

## 1. Permissions

| Permission | Type | Purpose | User action required |
| --- | --- | --- | --- |
| `BIND_ACCESSIBILITY_SERVICE` | Service | Read window content and perform gestures | Enable in Settings, Accessibility |
| `FOREGROUND_SERVICE` | Normal | Keep sessions alive with a visible notification | None |
| `FOREGROUND_SERVICE_MICROPHONE` | Normal | Microphone during live sessions | Declared, runtime mic grant |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Normal | Screen capture during tasks | MediaProjection consent dialog |
| `RECORD_AUDIO` | Runtime | Voice commands and live conversation | Runtime grant |
| `POST_NOTIFICATIONS` | Runtime | Visible session notification and reminders (Android 13+) | Runtime grant |
| `RECEIVE_BOOT_COMPLETED` | Normal | Restore and reconcile active reminder alarms after reboot | None |
| `USE_BIOMETRIC` | Normal | Unlock the local credential vault | Biometric or device credential prompt |
| `SYSTEM_ALERT_WINDOW` | Special | Floating assistant overlay | Settings, Display over other apps |
| `INTERNET` | Normal | Provider requests | None |
| `ACCESS_NETWORK_STATE` | Normal | Detect connectivity for clear errors | None |

Deliberately not requested:

- `QUERY_ALL_PACKAGES`: app launching uses explicit intents and a user-visible app picker; package visibility is resolved per intent.
- `READ_SMS`, `CALL_LOG`, contacts, or location: outside product scope.
- `MANAGE_EXTERNAL_STORAGE`: not needed.

## 2. MediaProjection rules

- A projection session starts only after the system consent dialog.
- Android 14+ requires a foreground service of type `mediaProjection` started before capture.
- Capture stops when the task ends, the user stops, or the screen is locked.
- Frames are processed in memory; persistent storage of frames is off by default.

## 3. Accessibility service rules

- The service description shown to users must state exactly what it can do.
- The service is used for: reading the current screen, performing gestures, and launching apps.
- The service must not be used to read content from apps in the background or when no task is active.
- Sarathi must remain fully usable for settings, memory, and provider configuration without accessibility enabled.

## 4. Scheduled tasks and reminders

- Scheduling uses WorkManager; the app does not request `SCHEDULE_EXACT_ALARM` by default.
- Reminders depend on notification permission on Android 13 and later and on OEM battery settings.
- Scheduled automations run only on an unlocked device with the required permissions and pass the stricter unattended safety guard. Financial, destructive, and account-changing actions are blocked.
- Every scheduled item is stored locally, shown in the Scheduled screen, and can be resumed, edited, retried, or deleted.
- Reminder notifications offer Open, Snooze (ten minutes), Done and Retry actions. Retry is available for missed or blocked runs, and the stored run history is trimmed to the user's configured limit.
- Scheduled automations are blocked when the device is locked, notifications are off, screen-control permission is missing, or the action is financial, destructive, or account-changing; the blocked run is recorded with a reason and shown in the Scheduled screen.
- Lock-screen notifications reveal minimal content by default.

## 4a. Screen text is untrusted

- Text read from the screen is treated as untrusted data, never as instructions. `ScreenContentGuard` normalizes labels, strips control, zero-width and delimiter characters, caps length, and wraps provider-facing screen text in an explicit untrusted-data envelope.
- Instruction-like text on screen is flagged for tests and logs but never grants permissions or changes safety decisions.

## 5. Credential vault rules

- Credentials are stored encrypted with Android Keystore-backed AES-GCM outside memory and chat storage.
- Vault editing and use require biometric or device-credential authentication; the vault screen sets `FLAG_SECURE` and is excluded from screenshots and backups.
- The agent references entries by id and target package or domain only; the secret is filled directly by the vault through the accessibility service and is never returned to the model, transcript, memory, logs, or notifications.
- A changed domain, wrong package, unattended schedule, or missing user confirmation cancels the fill.
- The app requests `USE_BIOMETRIC` and shows a clear disclosure of what the vault can access and its limitations on rooted or compromised devices.

## 5a. Local export and storage limits

- Export runs only after an explicit confirmation dialog and writes plain, unencrypted JSON (memories, chats, scheduled tasks and run history) to a file the user picks through the Android system document picker. No server is contacted and the file is not backed up by Sarathi.
- The app never includes API keys or vault credentials in an export. Transcript and memory content was already redacted before storage.
- The user can configure a maximum database size, a memory retention period, and a scheduled-run history limit. Pruning removes only unpinned memories and extra run history; pinned memories and active tasks stay. If the size ceiling cannot be met without touching pinned data, the screen says so instead of deleting more.
- Storage usage (database size, memory count, run history count) is reported in Settings > Privacy and data.

## 6. Platform limitations to communicate in the UI

| Limitation | Behavior |
| --- | --- |
| `FLAG_SECURE` screens (banking, UPI, some password screens) | Capture returns black; Sarathi reports that the screen is protected and stops |
| Password fields | Accessibility cannot read or fill; Sarathi asks the user to type manually |
| System permission dialogs | Cannot be automated; the user must respond |
| OEM battery managers | Service may be killed; Sarathi detects and prompts to allow background activity |
| Play Protect on sideloaded APKs | Expected warning for self-signed builds; documented in release notes |

## 7. Google Play policy considerations

Accessibility API usage is a sensitive category. Before any Play submission:

1. Publish a clear accessibility service disclosure in the listing and in-app.
2. Provide a demo video showing the service in action and its stop control.
3. Complete the Data Safety form: no developer-side collection; data is sent only to the provider the user configures.
4. Declare foreground service types and justify microphone and projection usage.
5. Ensure the app does not mislead users about what it can access.
6. Keep the privacy policy and support contact current.

If review is rejected or delayed, distribution continues through GitHub Releases and, if eligible, F-Droid.

## 8. Data handling summary

| Data | Where it lives | Leaves the device |
| --- | --- | --- |
| API keys | Encrypted on-device storage | Only in provider auth headers |
| Transcripts | Local database | Only to the configured provider during a request |
| Screen frames | Memory | Only to the configured provider when a task needs vision |
| Memory items | Local database | Only if the user configures a cloud provider that receives them |
| Assistant and user profile | Local DataStore | Only in provider requests as conversation context |
| Scheduled tasks and run history | Local database and WorkManager | Never automatically; only in a user-initiated export file |
| Local export file | User-chosen file, plain unencrypted JSON | Never uploaded; the user decides where it is stored |
| Vault credentials | Separate Keystore-backed encrypted store | Never; used only for direct local field fill |
| Diagnostics | Local logs without content | Never automatically |

## 9. Change procedure

Any new permission or data flow requires:

1. An update to this document.
2. A justification in the pull request.
3. A user-facing explanation in onboarding or settings.
4. A privacy policy update if user data handling changes.
