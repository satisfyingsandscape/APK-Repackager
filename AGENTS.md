# Project instructions for AI coding agents

Read this file at the start of every new conversation or coding session. The repository is the source of truth; verify live code and CI rather than relying on chat history.

## Mandatory first steps

1. Read README.md, docs/CONVERSATION_SUMMARY.md, docs/PROJECT_SPEC.md, docs/TECHNICAL_ARCHITECTURE.md, docs/KNOWN_ISSUES.md, docs/SECURITY.md and docs/ROADMAP.md.
2. Inspect the current source and recent commits before editing.
3. Check the latest GitHub Actions run and inspect failed job logs.
4. Preserve working behavior and make focused changes.
5. Ask one focused question only if an essential detail cannot be recovered from the repository or prior context.

## Required release workflow — every coding task

**The user requires a GitHub Release with the actual installable APK whenever a coding task/version is finished.**

1. Finish code and documentation changes.
2. Run Android CI and wait for its final result. Fix failures caused by the changes.
3. Produce the real APK from the successful build. Do not fabricate an APK or substitute a source archive.
4. Keep Gradle version, README/changelog and release notes consistent.
5. Create a version tag and GitHub Release.
6. Attach the built APK as a direct downloadable release asset.
7. Verify the release and APK asset exist.
8. Only then call the coding task finished and give the release link, stating what was and was not tested.

If CI, artifact download or release publication fails, say so plainly and continue working on the blocker. Never invent a release URL.

The Android CI workflow builds on pushes and pull requests. It publishes a prerelease on direct pushes to main or on a merged pull-request closed event. A scheduled fallback runs every 15 minutes, checks whether the current version already has a GitHub Release, and builds/publishes the APK only if that tag is still missing. This fallback handles integration-driven commits that do not start push/PR-close workflows. Release publication is conditional on successful unit tests and APK compilation.

## Product and technical context

- Product: APK Repackager, an offline-first Android app for creating a separately installable variant of a user-owned or authorized APK.
- Target flow: select an APK or raw split set, inspect it, enter a new display name and distinct package/application ID, rebuild, sign automatically, verify and export.
- A distinct package/application ID is required for side-by-side installation; a new signature alone is not enough.
- The original APKs must remain unchanged. APK contents are processed locally and are never uploaded by the app.
- No root, PC/CLI or broad storage permission should be required for the end user.
- Public-facing UI, README and release notes should be in English. Communicate with the user in French and use informal tu.
- Prefer free/open-source dependencies.

## Current implementation facts

- Android app: Kotlin, Jetpack Compose, minSdk 26, compile/target SDK 35, JDK 17.
- APK binary manifest/resource-table engine: ARSCLib 1.4.0 (Apache-2.0), not Apktool.
- Signing: persistent RSA key in Android Keystore; apksig v1/v2/v3 signing and verification.
- Current transformation updates package/resource mapping, app label and selected package-prefixed manifest attributes.
- LauncherIconBadger renders the source APK's Drawable through Android PackageManager, adds a clone badge, writes a new mipmap-nodpi PNG resource and updates manifest icon references. This preserves the visible artwork/background but flattens adaptive icon layers and vectors. Unsupported icon resolution should leave the original icon unchanged and show a warning.
- Raw split-set support: user selects exactly one base APK plus all matching raw split APKs. The app validates common package ID and unique split names, rebuilds every module with the same package ID and signing key, then exports a ZIP containing the base and split APKs. This is not a bundletool APKS archive and is not directly installable from the ZIP; extract all APKs and install them together with a split-APK installer.
- APKS/XAPK/APKM archive containers and direct in-app split installation are not implemented.
- DEX/native-library/assets package strings are not generally rewritten.
- There is intentionally no arbitrary APK file-size cap at the user's request. Do not reintroduce a hard size limit without explicit discussion. Keep safe ZIP structure validation (currently a 100,000-entry limit), fail safely and preserve the original.
- Device storage and memory remain practical constraints.
- Signing key export/import is not implemented; uninstalling the app or losing the device may strand existing repackaged variants.

## Compatibility and security boundaries

- Support only APKs the user owns or is authorized to modify.
- Do not implement impersonation, license bypass, anti-cheat defeat, Play Integrity evasion, signature-check bypass or other security-control circumvention.
- Do not claim universal compatibility. Package identifiers may be embedded in DEX, native libraries, assets, OAuth redirects or remote services. Only rewrite references when the transformation is understood and safe.
- Clearly document that package ID/signature changes may break login, push notifications, OAuth, provider authorities, licensing, integrity checks or backend allowlists.
- Treat APKs as untrusted. Never execute selected APK code. Preserve source files and remove incomplete output.
- Never store signing private keys in source control, logs or remote services.
- A green CI compile is not proof that generated APKs install or run. Distinguish compilation, signature verification, installation and app behavior tests.

## Handoff requirements

At the end of a substantial coding session, update docs/CONVERSATION_SUMMARY.md with:
- current version and latest commit;
- features and files changed;
- latest CI result and run ID;
- latest GitHub Release URL and APK asset status;
- tests actually performed;
- known blockers and the next concrete task.

Never claim that an APK was tested on a device unless that test actually happened. Never tell the user a coding task is finished until the GitHub Release containing the APK asset has been verified.
