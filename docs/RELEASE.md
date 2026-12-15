# Release Guide

## 1. Versioning

Semantic versioning with a pre-1.0 series during beta:

```
MAJOR.MINOR.PATCH
0.MINOR.PATCH
```

- `MINOR` increments for each public phase milestone.
- `PATCH` increments for fixes.
- `versionCode` increases monotonically and is derived from the version at build time.

## 2. Channels

| Channel | Audience | Distribution |
| --- | --- | --- |
| Debug | Developers | Local builds |
| Internal | Testers | Signed APK from GitHub Actions artifacts |
| Beta | Public testers | GitHub Releases |
| Stable | Everyone | GitHub Releases, then Play Store |

Play Store is considered only after the beta has been stable for at least two release cycles and the accessibility declaration has been reviewed. See `docs/POLICY_NOTES.md`.

## 3. Signing

- A dedicated upload keystore is generated once and stored outside the repository.
- CI receives the keystore and passwords through encrypted repository secrets.
- Debug builds use the default debug keystore.
- Keystores, passwords, and `keystore.properties` are never committed.

Required secrets:

```
ANDROID_KEYSTORE_BASE64
ANDROID_KEYSTORE_PASSWORD
ANDROID_KEY_ALIAS
ANDROID_KEY_PASSWORD
```

## 4. Release checklist

1. All phase tasks for the milestone are checked.
2. `main` is green in CI.
3. Version and changelog updated.
4. Manual test script from `docs/TESTING.md` executed on the device matrix.
5. Privacy policy and permission list reviewed.
6. Release build produced and installed on a clean device.
7. APK size within budget.
8. Tag created: `v0.MINOR.PATCH`.
9. GitHub Release published with APK, SHA-256 checksums, and changelog.
10. Announcement drafted with known limitations.

## 5. Changelog

Keep a `CHANGELOG.md` with sections `Added`, `Changed`, `Fixed`, `Removed`, and `Security`. Entries are written for users, not for developers.

## 6. Rollback

- A broken release is superseded by a patch release; published artifacts are never silently replaced.
- If a release introduces a data migration problem, the previous APK remains available and the issue is documented in the release notes.

## 7. Store submission notes

- Provide a clear accessibility service description and a demo video.
- Complete the Data Safety form accurately: no collection by the developer, data goes only to the provider chosen by the user.
- Declare foreground service types: microphone and media projection.
- Include the privacy policy URL and support contact.

## 8. Post-release

- Monitor GitHub issues for crash reports and permission problems.
- Record device-specific issues in `docs/TESTING.md`.
- Schedule the next phase kickoff after the release retrospective.
