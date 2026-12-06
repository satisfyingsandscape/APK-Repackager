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
