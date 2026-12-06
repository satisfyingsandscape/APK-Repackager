# Roadmap

## Phase 0 — foundation
- [x] Kotlin Android project structure.
- [x] Local APK picker and metadata inspection.
- [x] Editable display name and package ID.
- [x] Requirements and risk documentation.

## Phase 1 — Android-compatible APK transformation
- [x] Replace desktop-oriented Apktool runtime with ARSCLib for binary manifest/resource-table edits.
- [x] Keep signing local with Android Keystore and verify output using apksig.
- [x] Remove arbitrary input file-size cap.
- [x] Add unit tests for package ID suggestion and validation.
- [ ] Run the migration on a physical Android device with representative APK fixtures.

## Phase 2 — icons and compatibility
- [x] Add launcher icon badge using Android's archive Drawable renderer; preserve the visible original artwork/background.
- [ ] Test standard PNG, adaptive icon and vector icon behavior on physical Android devices.
- [ ] Preserve separate adaptive foreground/background layers instead of flattening them, if feasible.
- [ ] Analyze package-bound references and generate a conservative compatibility report.
- [ ] Add installed-package collision warnings.
- [ ] Add signing-key backup/import and recovery.

## Phase 3 — split formats and robustness
- [x] Select raw base APK plus all matching split APKs.
- [x] Rewrite and sign every selected split with one shared signing identity.
- [x] Export a ZIP containing the rebuilt base and split APKs.
- [ ] Parse APKS/XAPK/APKM archive containers and update their metadata safely.
- [ ] Add direct split installation with Android PackageInstaller sessions or standards-compliant bundletool archive export.
- [ ] Add cleanup, cancellation, progress reporting and free-space checks.
- [ ] Add reproducible fixtures and instrumentation tests across Android versions.

## Phase 4 — releases
- [ ] Verify installation, launch and update behavior on real devices.
- [ ] Publish versioned GitHub Releases with actual installable APK assets for every completed coding version.
- [ ] Build a documented compatibility matrix before calling the app stable.
