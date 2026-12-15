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
| `POST_NOTIFICATIONS` | Runtime | Visible session notification (Android 13+) | Runtime grant |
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

## 4. Platform limitations to communicate in the UI

| Limitation | Behavior |
| --- | --- |
| `FLAG_SECURE` screens (banking, UPI, some password screens) | Capture returns black; Sarathi reports that the screen is protected and stops |
| Password fields | Accessibility cannot read or fill; Sarathi asks the user to type manually |
| System permission dialogs | Cannot be automated; the user must respond |
| OEM battery managers | Service may be killed; Sarathi detects and prompts to allow background activity |
| Play Protect on sideloaded APKs | Expected warning for self-signed builds; documented in release notes |

## 5. Google Play policy considerations

Accessibility API usage is a sensitive category. Before any Play submission:

1. Publish a clear accessibility service disclosure in the listing and in-app.
2. Provide a demo video showing the service in action and its stop control.
3. Complete the Data Safety form: no developer-side collection; data is sent only to the provider the user configures.
4. Declare foreground service types and justify microphone and projection usage.
5. Ensure the app does not mislead users about what it can access.
6. Keep the privacy policy and support contact current.

If review is rejected or delayed, distribution continues through GitHub Releases and, if eligible, F-Droid.

## 6. Data handling summary

| Data | Where it lives | Leaves the device |
| --- | --- | --- |
| API keys | Encrypted on-device storage | Only in provider auth headers |
| Transcripts | Local database | Only to the configured provider during a request |
| Screen frames | Memory | Only to the configured provider when a task needs vision |
| Memory items | Local database | Only if the user configures a cloud provider that receives them |
| Diagnostics | Local logs without content | Never automatically |

## 7. Change procedure

Any new permission or data flow requires:

1. An update to this document.
2. A justification in the pull request.
3. A user-facing explanation in onboarding or settings.
4. A privacy policy update if user data handling changes.
