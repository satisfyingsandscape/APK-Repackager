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
- ARSCLib migration was merged to `main` via PR #2. Main merge commit: `e76732ed4eddc4372a0a4a19d25733b04a5680a6`.
- CI/release workflow and project test coverage were updated via PR #3 and PR #4. PR #4 merge commit: `7d2b8f4e8d90eb2f0b481ccd12e520a6e00b6deb`.
- Engine: ARSCLib 1.4.0 replaces Apktool 3.0.3 because Apktool's nine-patch decoder depended on desktop-only javax.imageio/java.awt APIs absent on Android.
- Current implementation rewrites the binary manifest/resource package mapping, updates the application label and selected package-prefixed manifest attributes, then signs locally with the existing Android Keystore key using apksig v1/v2/v3 and verifies the signature.
- Removed the arbitrary APK file-size cap. The inspector retains a 100,000 ZIP-entry safety limit. Device storage and memory remain practical limits.
- Simplified UI copy: signing happens automatically on-device; no manual signing identity fields are exposed.
- Unit tests cover package ID suggestion and validation.
- Release workflow includes a 15-minute scheduled fallback that checks for a missing version tag and publishes the APK only if no release exists.

## Launcher icon badge work — PR #5

- Branch: `icon-badge`.
- PR: https://github.com/satisfyingsandscape/APK-Repackager/pull/5.
- Latest branch commit at this handoff: `049ebeaa566203f3e3902fa5fc6fa01b70cf82ad`.
- LauncherIconBadger renders the original archive Drawable through Android PackageManager, overlays a small clone badge, adds a new `mipmap-nodpi` PNG resource with ARSCLib and updates the manifest icon/roundIcon references.
- Original visible artwork/background are preserved. Adaptive foreground/background layers and vector editability are flattened into one PNG. If icon rendering/resource insertion fails, the original icon remains and the app reports a warning.
- CI run 74: `47669628932`, completed successfully for commit `049ebeaa566203f3e3902fa5fc6fa01b70cf82ad`. Unit tests and `assembleDebug` both passed. The run uploaded artifact ID `15996192344` (`apk-repackager-debug`).
- The artifact ZIP was downloaded and extracted in the working environment. The APK is `/mnt/data/apk-repackager-0.2.4-icon-badge/app-debug.apk` (about 13 MB); `unzip -t` passed. This is a debug-signed test build.
- The PR branch has not been merged yet. The workflow checkout was corrected to use the event commit (`github.sha`) rather than the possibly stale `pull_request.merge_commit_sha` on synchronize events.
- No physical Android device test has been performed. The PackageManager icon rendering and resource insertion still require real-device validation.

## Current limitations / next work

1. Finish PR #5 documentation/CI validation, merge it, and verify GitHub Release v0.2.4 contains the actual APK asset.
2. User should install the experimental APK on their Android phone and test selecting/rebuilding a harmless test APK. Capture the full error chain if it fails.
3. Implement APKS/XAPK/APKM and split APK support, including coherent signing and installation/export.
4. Analyze package-bound references; do not blindly rewrite arbitrary DEX/native/assets strings.
5. Add signing-key backup/import and recovery.
6. Add device-level fixtures/tests for ordinary resources, nine-patch resources, adaptive icons and obfuscated resource tables.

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
