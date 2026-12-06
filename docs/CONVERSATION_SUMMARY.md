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

## Current development state — experimental 0.2.5

- Repository: satisfyingsandscape/APK-Repackager.
- Main branch latest functional release commit: ffe528cf5c0b36f802922c64db7371bc6d4491d1 (PR #6 squash merge).
- Follow-up CI reliability commit: 9f7aafd972acbe7d9e71fd4ec40106b091fb50ce.
- ARSCLib migration was merged via PR #2. Main merge commit: e76732ed4eddc4372a0a4a19d25733b04a5680a6.
- CI/release workflow and project test coverage were updated via PR #3 and PR #4. PR #4 merge commit: 7d2b8f4e8d90eb2f0b481ccd12e520a6e00b6deb.
- Launcher icon badge support was merged via PR #5. Main merge commit: 0165472a74d8f037e3e4ec3505b8752412b637ca.
- Split APK set import/rebuild support was merged via PR #6: https://github.com/satisfyingsandscape/APK-Repackager/pull/6.
- Engine: ARSCLib 1.4.0 replaces Apktool 3.0.3 because Apktool's nine-patch decoder depended on desktop-only javax.imageio/java.awt APIs absent on Android.
- Current implementation rewrites the binary manifest/resource package mapping, updates the application label and selected package-prefixed manifest attributes, then signs locally with the existing Android Keystore key using apksig v1/v2/v3 and verifies the signature.
- Removed the arbitrary APK file-size cap. The inspector retains a 100,000 ZIP-entry safety limit. Device storage and memory remain practical limits.
- Simplified UI copy: signing happens automatically on-device; no manual signing identity fields are exposed.
- LauncherIconBadger renders the source APK's Drawable through Android PackageManager, overlays a clone badge, adds a mipmap-nodpi PNG resource and updates manifest icon/roundIcon references. Original visible artwork/background are retained, but adaptive layers are flattened.
- Unit tests cover package ID suggestion and validation.
- Split-set UI accepts one base APK plus all matching raw split APKs. Inspector validates exactly one base APK, matching package IDs and unique split names.
- Rebuilds every selected module with the same new package ID and same local signing identity. Updates app label and icon badge only on the base module. Signs and verifies every output APK.
- Split-set output is a ZIP containing base.apk, split APKs and an install note. This is not a bundletool APKS archive; users must extract all APKs and install them together with a split-APK installer.
- Split archive filenames include an index to avoid collisions when distinct split names sanitize to the same filename.
- No arbitrary APK file-size cap; device storage/memory remain practical constraints.
- Added Google's Maven Central mirror before Maven Central in Gradle dependency resolution to reduce transient HTTP 429 failures; Maven Central remains as fallback.

## CI and release status

- PR CI run 93: 47671966656 passed unit tests and assembleDebug for the final 0.2.5 branch commit.
- The post-merge CI run initially failed because Maven Central returned HTTP 429 while resolving junit:junit:4.13.2; this was a remote rate-limit failure, not a Kotlin compilation error.
- After adding the Google Cloud Storage Maven Central mirror, push CI run 96: 47672290165 passed unit tests and assembleDebug, uploaded the APK, and successfully published the release.
- GitHub Release v0.2.5: https://github.com/satisfyingsandscape/APK-Repackager/releases/tag/v0.2.5
- Direct APK asset: https://github.com/satisfyingsandscape/APK-Repackager/releases/download/v0.2.5/APK-Repackager-0.2.5-debug.apk
- Asset size: 13,215,242 bytes. SHA-256: 1a8ade974b706a70fa49ef34b36d360e51d2c3120abab0ac3abd7f7f80f528a8.
- This is a debug-signed experimental APK. CI compilation/signature of the app package is verified; the app's APK-repackaging behavior has not been tested on a physical Android device.

## Current limitations / next work

1. Install APK Repackager 0.2.5 on a physical Android device and test a harmless single APK, plus a real base+split APK set.
2. Implement direct split installation through Android PackageInstaller sessions, while keeping system user confirmation and permission requirements.
3. Consider APKS/XAPK/APKM archive support. For APKS, correctly select device-compatible splits from toc.pb; do not blindly merge every APK in the archive.
4. Analyze package-bound references; do not blindly rewrite arbitrary DEX/native/assets strings.
5. Add signing-key backup/import and recovery.
6. Add device-level fixtures/tests for ordinary resources, nine-patch resources, adaptive icons and obfuscated resource tables.
7. Consider updating GitHub Actions actions/setup-java to v5 and other Node 20 actions to currently supported versions.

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
