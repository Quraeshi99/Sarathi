# Phase 11 — Beta and Release

**Status:** Not started
**Depends on:** Phase 10
**Outcome:** A signed, documented public beta published on GitHub Releases, with store preparation notes and a support process.

## Deliverables

- Signed release APK and SHA-256 checksums.
- GitHub Release with changelog and known limitations.
- Versioning and signing automation.
- Store preparation package.
- Support and triage process.

## Tasks

### Release engineering

- [ ] Generate the upload keystore outside the repository and store it securely.
- [ ] Add the four signing secrets to GitHub Actions encrypted secrets.
- [ ] Implement the release workflow: tag, build, sign, checksum, upload.
- [ ] Verify the release build installs over the previous beta without data loss.
- [ ] Add a reproducible build check for the release variant.
- [ ] Confirm `versionCode` and `versionName` are derived consistently.

### Release content

- [ ] Finalize `CHANGELOG.md` for the release.
- [ ] Write release notes with features, known limitations, and permission explanation.
- [ ] Generate SHA-256 checksums and attach them to the release.
- [ ] Update `README.md` status, screenshots, and download link.
- [ ] Publish the privacy policy at a stable URL and link it in the app and release.

### Store preparation

- [ ] Complete the accessibility service declaration and demo video.
- [ ] Complete the Data Safety form draft with no developer-side collection.
- [ ] Prepare store listing text, screenshots, and feature graphic.
- [ ] Review foreground service type declarations.
- [ ] Decide whether to submit to Play Store now or continue with GitHub and F-Droid.

### Support

- [ ] Create issue templates for bug reports and feature requests.
- [ ] Publish a troubleshooting guide for permissions, OEM battery managers, and provider errors.
- [ ] Define a triage rotation and response expectation.
- [ ] Set up a beta feedback channel.

### Verification

- [ ] Install the signed APK on a clean device and complete the manual test script.
- [ ] Verify the release works with a fresh key and a fresh install.
- [ ] Verify upgrade from the previous beta preserves settings and memory.
- [ ] Confirm the release contains no debug logging or test endpoints.
- [ ] Tag `v0.1.0` and publish the GitHub Release.

## Exit criteria

- A signed beta is publicly downloadable with checksums and release notes.
- The manual test script passes on the device matrix.
- No secrets, debug builds, or test endpoints are present in the release.
- Support channels and troubleshooting documentation are live.
- The next milestone is agreed and recorded in `docs/ROADMAP.md`.
