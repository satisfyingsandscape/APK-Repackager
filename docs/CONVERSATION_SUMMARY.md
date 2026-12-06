# Conversation summary and product decisions

## User goal
Create an Android app that accepts an APK, asks for a new displayed name, and automatically creates a separately installable app variant. The original app must remain installed and untouched.

## Desired experience
1. Pick a local APK or a complete split APK set.
2. Enter a new displayed name.
3. Generate or suggest a different Android application ID.
4. Change manifest/resource/package-bound references where safe.
5. Sign the rebuilt APK(s) with a new signing key automatically in the background.
6. Export the output and install it through Android's installer.
7. No root, computer or command line required.
8. Keep APK processing on-device; never upload private APKs.
9. Eventually support APK, APKS, XAPK and split APK packages.
10. Retain signing-key continuity for updates to repackaged variants.

## Current development state — experimental 0.2.4

- Repository: satisfyingsandscape/APK-Repackager.
- ARSCLib migration was merged to main via PR #2. Main merge commit: e76732ed4eddc4372a0a4a19d25733b04a5680a6.
- CI/release workflow and project test coverage were updated via PR #3 and PR #4. PR #4 merge commit: 7d2b8f4e8d90eb2f0b481ccd12e520a6e00b6deb.
- Launcher icon badge support was merged via PR #5. Main merge commit: 0165472a74d8f037e3e4ec3505b8752412b637ca.
- Engine: ARSCLib 1.4.0 replaces Apktool 3.0.3 because Apktool's nine-patch decoder depended on desktop-only javax.imageio/java.awt APIs absent on Android.
- Current implementation rewrites the binary manifest/resource package mapping, updates the application label and selected package-prefixed manifest attributes, then signs locally with the existing Android Keystore key using apksig v1/v2/v3 and verifies the signature.
- Removed the arbitrary APK file-size cap. The inspector retains a 100,000 ZIP-entry safety limit. Device storage and memory remain practical limits.
- Simplified UI copy: signing happens automatically on-device; no manual signing identity fields are exposed.
- LauncherIconBadger renders the source APK's Drawable through Android PackageManager, overlays a clone badge, adds a mipmap-nodpi PNG resource and updates manifest icon/roundIcon references. Original visible artwork/background are retained, but adaptive layers are flattened.
- Unit tests cover package ID suggestion and validation.
- Release workflow includes a 15-minute scheduled fallback that checks for a missing version tag and publishes the APK only if no release exists.

## Split APK set work — PR #6

- Branch: split-apk-set.
- PR: https://github.com/satisfyingsandscape/APK-Repackager/pull/6.
- Latest branch commit at this handoff: bf1fefc530cc61d36761023016c7b953e99c5061.
- Multi-select UI accepts one base APK plus all matching raw split APKs.
- Inspector reads split names from the binary manifest using ARSCLib, then validates exactly one base APK, matching package IDs and unique split names.
- Rebuilds every selected module with the same new package ID and same local signing identity. Updates app label and icon badge only on the base module.
- Signs and verifies each output APK, then exports a ZIP containing base.apk, split APKs and an install note.
- CI run 81: 47670380419, completed successfully for commit 2d4065e02d8b82bad4ae36569cf81e32448e17bb. Unit tests and assembleDebug passed. This run was before documentation-only follow-up commits; the latest code logic is unchanged.
- Limitations: this is a ZIP of raw APKs, not a bundletool APKS archive with toc.pb. User must extract all APKs and install them together with a split-APK installer. APKS/XAPK/APKM archive parsing and direct in-app installation are not implemented.
- No physical Android device test has been performed.

## CI artifacts and releases

- CI run 74: 47669628932 passed after icon badge changes; artifact ID 15996192344 was downloaded and the APK archive integrity check passed.
- CI run 81: 47670380419 passed for split-set logic.
- No GitHub Release URL or APK release asset has been verified at this handoff. The scheduled release fallback is enabled; verify that v0.2.4 is actually published before reporting a release as available.

## Current limitations / next work

1. Finish PR #6 documentation/CI validation, merge it and verify GitHub Release v0.2.4 contains the actual APK asset.
2. Test the APK on a physical Android device: single APK rebuild, standard PNG icon, adaptive icon, vector icon and a genuine base+split APK set.
3. Consider direct in-app split installation through Android PackageInstaller sessions or a standards-compliant bundletool APKS archive.
4. Add APKS/XAPK/APKM archive-container support where feasible.
5. Analyze package-bound references; do not blindly rewrite arbitrary DEX/native/assets strings.
6. Add signing-key backup/import and recovery.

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
