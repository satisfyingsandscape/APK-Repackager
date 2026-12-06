# Conversation summary and product decisions

## User goal
Create an Android app that accepts an APK, asks for a new displayed name, and automatically creates a separately installable app variant. The original app must remain installed and untouched.

## Desired experience
1. Pick a local APK.
2. Enter a new displayed name.
3. Generate or suggest a different Android application ID.
4. Change manifest/resource/package-bound references where safe.
5. Sign the rebuilt APK with a new signing key automatically in the background.
6. Export the output and install it through Android's installer.
7. No root, computer or command line required.
8. Keep APK processing on-device; never upload private APKs.
9. Eventually support APK, APKS, XAPK and split APK packages.
10. Retain signing-key continuity for updates to repackaged variants.

## Current development state — experimental 0.2.4

- Repository: `satisfyingsandscape/APK-Repackager`.
- ARSCLib migration was merged to `main` via PR #2.
- Main merge commit: `e76732ed4eddc4372a0a4a19d25733b04a5680a6`.
- A subsequent README update on main documents the successful CI compile: `847c74ce543714469bbe7244ce07d8a4a2f6385b`.
- Engine: ARSCLib 1.4.0 replaces Apktool 3.0.3 because Apktool's nine-patch decoder depended on desktop-only javax.imageio/java.awt APIs absent on Android.
- Current implementation rewrites the binary manifest/resource package mapping, updates the application label and selected package-prefixed manifest attributes, then signs locally with the existing Android Keystore key using apksig v1/v2/v3 and verifies the signature.
- Removed the arbitrary APK file-size cap. The inspector retains a 100,000 ZIP-entry safety limit. Device storage and memory remain practical limits.
- Simplified UI copy: signing happens automatically on-device; no manual signing identity fields are exposed.
- Updated README, project specification, architecture, known issues, security notes, roadmap and handoff documentation.

## CI and APK artifact

- GitHub Actions Android CI run 59: `47667974285`, completed successfully for commit `4d0a9d35101cb899e4cfc4612f4c06fa1e971dea`.
- The build step `assembleDebug` succeeded and uploaded artifact `apk-repackager-debug` (artifact ID `15995013793`).
- The artifact ZIP was downloaded and extracted in the working environment. The APK is `/mnt/data/apk-repackager-0.2.4/app-debug.apk` (13,198,858 bytes). `unzip -t` passed with no archive errors.
- This is a debug-signed test build. CI compile and ZIP integrity are verified; real-device installation, APK processing, installability of outputs and app behavior are not yet tested.
- No GitHub Release v0.2.4 has been verified yet. Push-triggered release creation did not start after integration-driven commits, so a workflow correction is in progress.

## Release workflow correction

- Branch: `release-on-merge`.
- PR #3: https://github.com/satisfyingsandscape/APK-Repackager/pull/3.
- Head commit: `ed98234a516824d7083d01bf79bafc2bde3cb3ad`.
- It updates `.github/workflows/android-ci.yml` to publish a prerelease on a merged pull-request closed event, as well as direct pushes to main. It still builds and uploads the APK before publishing.
- No CI run was returned for PR #3 at the time of this handoff. Do not merge until the workflow is validated if a run becomes available; otherwise carefully inspect the workflow and verify the merged-PR event creates a successful build and release.

## Current limitations / next work

1. Complete and verify the release workflow, then publish v0.2.4 with the actual APK asset.
2. User should install the experimental APK on their Android phone and test selecting/rebuilding a harmless test APK. Capture the full error chain if it fails.
3. Add icon badge editing while preserving original icon art, background and adaptive icon layers.
4. Add APKS/XAPK/APKM and split APK support, including coherent signing and installation/export.
5. Analyze package-bound references; do not blindly rewrite arbitrary DEX/native/assets strings.
6. Add signing-key backup/import and recovery.
7. Add device-level fixtures/tests for ordinary resources, nine-patch resources, adaptive icons and obfuscated resource tables.

## Technical clarification

A new signature alone does not permit parallel installation. A distinct package/application ID is required. A changed signing certificate also prevents updating the original app under its original identity. Even with a new ID, hard-coded package references and server-side checks can break functionality.

## Preferences

- Be direct and honest about what works; never claim an APK was rebuilt if it was not.
- English source code, UI and public documentation.
- Public GitHub repository and GitHub Releases for published versions.
- Mandatory requirement: every completed coding version must have a GitHub Release with the actual installable APK asset, not only source code.
- No paid or subscription-gated functionality.
- Document edge cases and limitations.

## Boundaries

For APKs the user owns or is authorized to modify. Not for impersonation, license bypass, anti-cheat defeat or evasion of integrity/security controls.
