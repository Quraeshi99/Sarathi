# Privacy Policy

Effective date: 2026-12-15

Sarathi is an open-source Android application. It has no developer-operated backend, no user accounts, no analytics, and no telemetry. This policy explains what data the app handles on the device and what leaves it.

## 1. Data the app handles

| Data | Purpose | Storage |
| --- | --- | --- |
| Voice recordings and transcripts | Understand commands and hold live conversations | Local database; audio is not stored by default |
| Screen frames | Let the action model see the current screen | Processed in memory; not stored by default |
| Task steps and action log | Show what the assistant did and support recovery | Local database |
| Memory items | Remember user preferences, relationships, routines, and recurring tasks | Local database |
| Scheduled tasks and reminders | Deliver local reminders and user-approved automations | Local database and WorkManager |
| Local export file | Copy memories, chats and scheduled tasks to a file the user chooses | Plain JSON at a user-picked location; never uploaded |
| Provider API keys and settings | Authenticate requests to the provider chosen by the user | Android Keystore-backed encrypted storage |
| Vault credentials | Sign in to apps and websites on user request | Separate Android Keystore-backed encrypted store; never sent to the developer or AI provider |
| Diagnostics | Help the user troubleshoot failures | Local only; no content or secrets |

The app does not request location, contacts, SMS, call logs, or external storage access.

## 2. Data sent to third parties

Sarathi does not send data to the developer. When the user configures a model provider, the app sends only what is needed for that request directly to that provider over HTTPS:

- The user's voice or the live audio stream, when live or voice mode is active.
- The current command, recent conversation context, and relevant memory items.
- Screen frames, when the action model needs vision to plan a step.
- The provider API key, in the request authentication header.

The provider's own privacy policy governs how it handles that data. Users choose their provider and can switch at any time. Custom OpenAI-compatible endpoints must use HTTPS, except for localhost addresses explicitly allowed by the user.

## 3. Permissions

- **Microphone:** voice commands and live conversation. Active only during a session, with a visible foreground notification.
- **Accessibility service:** reads the current screen and performs gestures only while a task is active. It does not read background apps.
- **Screen capture:** starts only after the system consent dialog, with a persistent notification, and stops when the task or session ends.
- **Display over other apps:** shows the floating assistant and stop control.
- **Notifications:** shows the foreground session notification on Android 13 and later.
- **Biometric:** unlocks the local credential vault with a fingerprint, face, or the device screen lock; no biometric data is stored by Sarathi.
- **Internet:** communicates with the provider chosen by the user.

Settings > What leaves your phone shows the same data-flow summary inside the app. Full details are in `docs/POLICY_NOTES.md`.

## 4. User control

- Every capability can be revoked in Android settings; the app degrades gracefully when a permission is missing.
- Sessions, transcripts, memory items, assistant and user profiles, scheduled tasks, and vault entries can be deleted in the app.
- Vault credentials are never included in provider requests, chat history, memory, logs, notifications, or exports.
- No chat history, memory, or scheduled task is synced to a cloud service by the developer; all of it stays on the device unless included in a provider request.
- Settings > Privacy and data can export memories, chat history, and scheduled tasks to a user-chosen file after an explicit confirmation dialog. The export is plain, unencrypted JSON written through the Android system file picker; Sarathi sends nothing to a server and the user is responsible for keeping the file safe.
- The user can set a maximum local database size, a retention period for unpinned memories, and a scheduled-run history limit. Limits are enforced on the device; pinned memories and active tasks are never pruned automatically.
- Uninstalling the app removes its local database. Keystore entries are removed by the operating system.
- No data is retained by the developer because none is received.

## 5. Platform limitations

The credential vault is stored in the app's no-backup encrypted directory and is protected by a biometric or device-credential prompt plus local retry limits; screenshots are blocked on the vault screen. Anyone who knows the device unlock code can open the vault, and the vault does not protect against a rooted or compromised device.

Android prevents capture of protected screens (for example banking and payment apps) and blocks accessibility on some password fields and system dialogs. Sarathi stops and informs the user when it encounters a protected screen. It does not attempt to bypass these restrictions.

## 6. Children

Sarathi is not directed at children under 13. It does not knowingly collect personal information from anyone, including children.

## 7. Changes

Material changes to this policy will be recorded in `CHANGELOG.md` and reflected in the effective date above.

## 8. Contact

Report privacy questions through GitHub Issues at https://github.com/Quraeshi99/Sarathi/issues. Do not include personal data or API keys in reports.
