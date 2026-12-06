# Conversation summary and product decisions

## User goal
Create an Android app that accepts an APK, asks for a new displayed name, and automatically creates a separately installable app variant. The original official app must remain installed and untouched. The motivating example was a separately packaged Discord-based APK alongside official Discord.

## Desired experience
1. Pick a local APK.
2. Enter a new displayed name.
3. Generate or suggest a different Android application ID.
4. Change manifest/resource/package-bound references where safe.
5. Sign the rebuilt APK with a new signing key.
6. Export the output and install it through Android's installer.
7. No root, computer or command line required.
8. Keep APK processing on-device; never upload private APKs.
9. Eventually support APK, APKS, XAPK and split APK packages.
10. Retain signing-key continuity for updates to repackaged variants.

## Current implementation state (experimental 0.2.3)
- Android Compose interface with local APK picker and metadata inspection.
- One-APK import with a 1 GB file-size limit and a 1.5 GB ZIP expansion limit. APK contents stay on-device and are never uploaded; the input cap is a local safety bound.
- Apktool decode/rebuild pipeline wired into the app.
- Manifest package ID and launcher label rewrite, plus selected package-prefixed attributes.
- Persistent RSA signing key created in Android Keystore.
- apksig v1/v2/v3 signing and output signature verification.
- Output package ID is checked before SAF export.
- Original APK remains unchanged.
- 0.2.1 passed CI compilation and was published as a GitHub pre-release with an installable APK. Real-device runtime tests are still pending. It is not a stable universal APK cloner.
- 0.2.3 initializes the desktop JVM properties that Apktool 3.0.3's OSDetection static initializer assumes are present: os.name, sun.arch.data.model, user.home and java.io.tmpdir. This resolved the earlier null-property startup error sufficiently for execution to proceed further, but does not make the desktop-oriented Apktool library Android-compatible.
- Real-device testing of 0.2.3 exposed NoClassDefFoundError for javax.imageio.ImageIO. Upstream Apktool 3.0.3 ResNinePatchStreamDecoder also depends on java.awt.image BufferedImage/Raster/WritableRaster, which Android lacks. The next task is to port/replace nine-patch decoding with Android graphics APIs while preserving nine-patch metadata, or migrate to a maintained Android-compatible Apktool fork. See AGENTS.md and KNOWN_ISSUES.md for exact source findings.
- 0.2.3 CI build succeeded and the pre-release contains APK-Repackager-0.2.3-debug.apk, but the user's real-device runtime test failed. It is not a working/stable release.

## Current limitations
- No APKS/XAPK/APKM or split APK support.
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


## Migration decision (2026-12-06)

The previous assistant incorrectly stopped and asked the user to create a fork. The user explicitly said to continue. Work is now proceeding on the `app-cloner-migration` branch in this existing repository; no fork has been created.

The chosen upstream reference is https://github.com/miron404/app-cloner. Its README and key source files were inspected. Its ARSCLib-based in-place binary manifest/resource rewriting avoids the current project's desktop Apktool dependency and its confirmed Android runtime failure on `javax.imageio.ImageIO` / `java.awt`.

User requirements for the migration:
- Keep APK processing local on the phone.
- No user-facing Signing Identity or security/certificate metadata screens. Signing must happen automatically in the background using a local persistent key.
- Keep the workflow simple: choose source APK/app, change app name and package ID, optionally choose icon badge, then build/install/export.
- Preserve the original icon art and background when adding the badge.
- Do not impose an arbitrary 300 MB limit on local APK files; use only justified resource/disk protections.
- Preserve split APK/container support where feasible.

Next implementation steps: port upstream pipeline and supporting files, simplify UI to remove identity-management surfaces, retain automatic signing internally, adapt app branding/package, then run tests/CI and publish a verified APK GitHub Release. No code migration, runtime test, or new APK release has been completed yet.
