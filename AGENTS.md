# Project instructions for AI coding agents

Read this file at the start of every new conversation or coding session. This repository is the persistent source of truth for the project; do not rely only on chat history.

## Mandatory first steps

1. Read `README.md`, `docs/CONVERSATION_SUMMARY.md`, `docs/PROJECT_SPEC.md`, `docs/TECHNICAL_ARCHITECTURE.md`, `docs/KNOWN_ISSUES.md`, `docs/SECURITY.md` and `docs/ROADMAP.md`.
2. Inspect the current source tree and recent commits before editing. Do not assume the previous conversation's description still matches the code.
3. Check the latest GitHub Actions run and inspect the logs of failed builds before making changes.
4. Preserve working behavior. Make the smallest sensible change that satisfies the current request; do not perform unrelated refactors.
5. If important context is missing, inspect the repository or ask one focused question rather than inventing details.

## Required release workflow — every coding task

**The user explicitly requires a downloadable GitHub Release whenever a coding task/version is finished. This is mandatory, not optional.**

Before considering a coding task complete:

1. Finish the requested code and documentation changes.
2. Run the Android build/CI and wait for its final result. Fix build failures caused by the changes. Do not call a build successful while it is pending, cancelled, or failed.
3. Produce the installable Android APK from the successful build. Prefer a reproducible GitHub Actions artifact/release workflow; do not fabricate an APK or attach source-code archives as if they were the app.
4. Update the version consistently in Gradle, README/changelog and release notes.
5. Create a Git tag and a GitHub Release for that version.
6. Attach the actual built APK file to the GitHub Release. The release must have a clear, direct download asset that the user can install. A GitHub "Source code (zip)" archive is **not** a substitute.
7. Verify that the release exists and that its APK asset is present and downloadable.
8. Only then tell the user the work is finished, linking directly to the release/download page and stating exactly what was tested and what remains untested.

If the build cannot be completed, the APK artifact cannot be obtained, or the release cannot be published, say so plainly. Do not claim completion and do not invent a release link. Explain the blocker and continue working on it where possible.

For changes that are genuinely documentation-only and do not change the app, do not create a meaningless app version; explain that no new installable build is needed. If uncertain whether a change is coding work, default to the user's requirement and produce a release.

## Product and technical context

- Product: APK Repackager, an offline-first Android application for making a separately installable variant of a user-owned or authorized APK.
- Target workflow: select APK, inspect it, enter a new display name and distinct package/application ID, rebuild, sign, verify and export.
- A new package/application ID is required for side-by-side installation. A new signature alone is not enough.
- The original APK must remain unchanged. APK contents must be processed locally and never uploaded by the app.
- No root, no PC/CLI requirement for the end user, and no broad storage permission.
- Public-facing app UI, source comments intended for users, README and release notes should be in English.
- Prefer free/open-source dependencies and avoid paid or subscription-gated functionality.
- Keep the project documentation and this file synchronized with meaningful implementation changes.

## Compatibility and security boundaries

- Support only APKs the user owns or is authorized to modify.
- Do not implement impersonation, license bypass, anti-cheat defeat, Play Integrity evasion, signature-check bypass or other security-control circumvention.
- Do not claim universal compatibility. Package identifiers may be embedded in DEX, native libraries, assets, OAuth redirects or remote services. Only rewrite references when the transformation is understood and safe.
- Clearly document that changing package ID/signature may break login, push notifications, OAuth, provider authorities, licensing, integrity checks or backend allowlists.
- Treat input APKs as untrusted. Keep size/expansion limits, fail safely, preserve originals and remove incomplete output.
- Never store signing private keys in source control, logs or remote services. Clearly explain signing-key backup/recovery limitations to the user.

## Engineering and communication rules

- Inspect the actual source before editing; do not rely on assumed class names or stale code snippets.
- Keep changes focused, compile-safe and consistent with the project's Android/Kotlin/Compose architecture.
- Add or update tests where practical. CI compilation is not proof that a generated APK installs or runs.
- Distinguish clearly between static inspection, CI compilation, APK signature verification, installation tests and real app behavior tests.
- Never say that an APK was tested on a device unless that test actually happened.
- Never tell the user an APK is ready until a release containing the actual APK asset has been verified.
- Keep `docs/CONVERSATION_SUMMARY.md`, `docs/KNOWN_ISSUES.md`, `docs/ROADMAP.md` and release notes up to date.
- Communicate in French with the user, use informal `tu`, be direct and precise. Public-facing project content remains in English.
- Be honest about limitations and blockers. Do not hide failed or cancelled CI runs.

## Handoff for a new conversation

At the end of a substantial coding session, update `docs/CONVERSATION_SUMMARY.md` with:
- current version and latest commit;
- features completed;
- files/components changed;
- latest CI result and link/run ID if available;
- latest GitHub Release URL and APK asset status;
- tests actually performed;
- known bugs/blockers and the next concrete task.

A new assistant should begin by reading this file and then verify the live repository/CI state before continuing.


## Android runtime compatibility investigation (important — read before touching Apktool)

The current integration uses the desktop-oriented org.apktool:apktool-lib:3.0.3 inside an Android app. A successful Gradle build only proves compilation; it does not prove that Apktool's JVM runtime dependencies exist on Android. Do not assume desktop Java SE classes (especially java.awt.* or javax.imageio.*) are available on Android.

### Confirmed user-device failures and source-level findings

1. Initial resource/framework failure: the user saw brut.androlib.res.Framework. The screenshot only showed the exception class, not its cause. Do not assume this identifies a framework APK problem by itself.
2. Missing JVM system properties: the user then received ExceptionInInitializerError → NullPointerException from String.toLowerCase() on null. Inspection of Apktool 3.0.3 source brut.util.OSDetection confirmed static initializers call System.getProperty("os.name").toLowerCase() and System.getProperty("sun.arch.data.model").toLowerCase(). Android may not define these desktop JVM properties. The current app sets os.name=Linux, sun.arch.data.model from Process.is64Bit(), user.home to app-private files, and java.io.tmpdir to app cache before constructing/using Apktool. These settings address the observed null-property failure only; they do not make all of Apktool Android-compatible.
3. Current failure — missing ImageIO: the user reports NoClassDefFoundError: javax.imageio.ImageIO with nested ClassNotFoundException. This is a genuine Android platform API gap, not an APK size or Discord package-ID issue.
4. Exact Apktool 3.0.3 call site confirmed: upstream file brut.apktool/apktool-lib/src/main/java/brut/androlib/res/decoder/ResNinePatchStreamDecoder.java imports and uses javax.imageio.ImageIO, java.awt.image.BufferedImage, java.awt.image.Raster and java.awt.image.WritableRaster. It calls ImageIO.read(...), creates/manipulates BufferedImage and raster data, then calls ImageIO.write(..., "png", ...). This decoder handles Android nine-patch resource images. Android also lacks the desktop java.awt.image classes, so adding only an ImageIO class or a superficial dependency is not a sufficient fix.
5. Next technical task: replace/adapt the nine-patch stream decoder for Android using Android graphics APIs (e.g. BitmapFactory, Bitmap, Canvas, Paint, Bitmap.compress) while preserving Apktool's nine-patch chunk parsing, padding, stretch-div metadata, optical/layout bounds and pixel semantics. Alternatively, use a maintained Android-compatible Apktool fork/runtime that has already replaced all desktop-only APIs. Do not silently skip nine-patch decoding or drop metadata because that can corrupt resources.
6. Compatibility audit required: search the complete Apktool dependency graph and all reachable decode/build code for desktop-only APIs before claiming Android runtime compatibility. At minimum audit javax.imageio, java.awt, javax.swing, desktop filesystem/process assumptions, native binaries/ABIs, and any classes loaded reflectively. Test with APK fixtures containing ordinary PNGs, nine-patch PNGs, XML resources, and large resource tables on a real Android device.
7. Testing discipline: keep the full stack trace (including every Caused by and the first app/library frame) in diagnostics. Do not infer the failing class solely from the top-level wrapper. Add focused regression tests/fixtures for every discovered missing platform API. A green CI compile and a published APK are not runtime validation.

### Version/status at the time this note was added

- Version 0.2.3 is published as a GitHub pre-release with an installable debug APK: https://github.com/satisfyingsandscape/APK-Repackager/releases/tag/v0.2.3.
- Its CI build completed successfully, but the user's real-device test then exposed the missing javax.imageio.ImageIO dependency. Do not describe 0.2.3 as working or stable.
- The source commit for the 0.2.3 version bump was 8be8405eae32b21484b9d09b820298b306d2c3d0; the subsequent Android JVM property initialization commit was 2286fc3461469f42d20624b7d0e8ec23dda851ae.
- No fix for the ImageIO/java.awt incompatibility has been implemented or verified yet.


## Superseding migration decision — 2026-12-06

The user asked to proceed with the simpler Android APK cloning application, not to pause while waiting for a manually created fork. Do not ask the user to create a fork as a prerequisite.

- Upstream reference: https://github.com/miron404/app-cloner (public source, README reviewed on 2026-12-06).
- The upstream project uses REAndroid ARSCLib to rewrite binary manifests/resources in place; it does not decompile/recompile with desktop Apktool, so it avoids the known javax.imageio/java.awt runtime incompatibility in the current implementation.
- It already includes split APK/container handling, automatic APK signing, manifest/package rewriting, launcher icon rendering/badging that preserves adaptive icon layers and background, verification, install/export, and build lifecycle handling.
- User-facing signing identity/security screens and fields must be removed. Keep signing as an automatic internal step using a locally persisted key; do not expose key identity details (CN/O/OU/L/ST/C, serial, fingerprint, algorithm, etc.).
- Keep the user flow simple: choose installed app or APK source, edit app name/package ID, optionally configure the badge/icon, then build/install/export. The user asked for local processing and explicitly does not want arbitrary low file-size limits merely because the files are local. Do not add a fixed 300 MB cap; retain only justified safety/disk-space protections and explain them.
- Preserve original icon artwork/background; add the clone badge as an overlay/layer, not by replacing the source icon background.
- Working branch in the user's existing repository: `app-cloner-migration`. This is a migration branch in APK-Repackager because the GitHub integration does not expose a fork-creation action. Do not claim a fork was created.
- Before release: port/adapt the upstream code with attribution and compatible license, remove identity-management UI while retaining automatic signing internals, update project identity/branding to APK-Repackager, run tests/CI, produce a real installable APK, and publish/verify a GitHub Release per the mandatory release workflow.
- Do not claim the migration or app is complete until source code, build, and APK asset have all been verified.
