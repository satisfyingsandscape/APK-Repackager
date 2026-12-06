# Conversation summary and product decisions

## User goal
Create an Android app that accepts an APK, asks for a new displayed name, and automatically creates a separately installable app variant. The original official app must remain installed and untouched.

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

## Current development branch (experimental 0.2.4)
- Repository: satisfyingsandscape/APK-Repackager.
- Development branch: `arsclib-implementation`.
- Draft PR: https://github.com/satisfyingsandscape/APK-Repackager/pull/2.
- Latest branch commit at this handoff: `1720236af4869cae18ff6eea7ac95f06d352a14d`.
- Replaced Apktool 3.0.3 with ARSCLib 1.4.0 for binary manifest/resource-table rewriting because Apktool's nine-patch decoder depends on desktop-only javax.imageio/java.awt APIs absent on Android.
- The current implementation rewrites the binary manifest/resource package mapping, updates the application label and selected package-prefixed manifest attributes, then signs locally with the existing Android Keystore key using apksig v1/v2/v3 and verifies the signature.
- Removed the arbitrary APK file-size cap. The inspector retains a 100,000 ZIP-entry safety limit. Device storage and memory remain practical limits.
- Simplified UI copy: signing happens automatically on-device; no signing identity fields are exposed.
- Updated README, project specification, architecture, known issues, security notes, roadmap and this handoff to reflect the migration.
- Draft PR #2 has been reopened/updated with the migration summary and remaining work.
- GitHub Actions Android CI run 47667923491 (run 58) for PR #2 was in progress at the time of this handoff. Do not claim compilation succeeded until the run has a final successful conclusion.
- The branch has not been tested on a physical Android device. Do not call it working/stable or publish a release yet.

## Current limitations / next work
- First priority: wait for CI run 47667923491. If it fails, inspect job logs, fix the actual compiler error, push and rerun CI.
- Then test ARSCLib processing on a real Android device with APK fixtures covering ordinary resources, nine-patch resources, adaptive icons and obfuscated resource tables.
- Add icon badge editing while preserving the original art/background and adaptive icon layers.
- Add APKS/XAPK/APKM and split APK support.
- No arbitrary package-name rewrite inside DEX, native libraries or assets.
- Login/OAuth, integrity, licensing and backend behavior may still depend on the original package or signature.
- Signing key backup/import is not implemented. Uninstalling the app or losing the device can prevent updates to previously generated variants.
- A green compilation build alone does not prove a generated APK will install or launch.

## Technical clarification
A new signature alone does not permit parallel installation. A distinct package/application ID is required. A changed signing certificate also prevents updating the original app under its original identity. Even with a new ID, hard-coded package references and server-side checks can break functionality.

## Preferences
- Be direct and honest about what works; never claim an APK was rebuilt if it was not.
- English source code, UI and public documentation.
- Public GitHub repository and GitHub Releases for published versions.
- Mandatory user requirement: whenever a coding task/version is finished, create a GitHub Release containing the actual built, installable APK as a downloadable release asset. A source-code ZIP is not enough. Verify the release and APK asset before telling the user it is ready. If build/release fails, report the blocker honestly and do not claim completion.
- At the start of every new coding conversation, read the root `AGENTS.md` file and verify the live repository/CI state.
- No paid or subscription-gated functionality.
- Document edge cases and limitations.

## Boundaries
For APKs the user owns or is authorized to modify. Not for impersonation, license bypass, anti-cheat defeat or evasion of integrity/security controls.
