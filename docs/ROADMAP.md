# Roadmap

## Phase 0 — foundation
- [x] Kotlin Android project structure.
- [x] Local APK picker and metadata inspection.
- [x] Editable display name and package ID.
- [x] Requirements and risk documentation.
- [ ] Verify first CI build.

## Phase 1 — analysis
- [ ] File-size/free-space checks and cache cleanup.
- [ ] APK ZIP structure and manifest parser tests.
- [ ] Signature inspection and certificate report.
- [ ] Package ID validation and installed-package collision warnings.
- [ ] Tests on Android 10–16.

## Phase 2 — transformation research
- [ ] Select Android-compatible manifest/resource toolchain.
- [ ] Prototype binary manifest and resource table edits.
- [ ] Detect package-bound references and generate risk report.
- [ ] Reproducible test APK fixtures.

## Phase 3 — build and signing
- [ ] Rebuild APK while preserving unrelated resources.
- [ ] Integrate apksig and keystore management.
- [ ] Verify output metadata and signature.
- [ ] Export and install output.

## Phase 4 — formats and releases
- [ ] APKS split-set support.
- [ ] XAPK/APKM support where feasible.
- [ ] Automated GitHub Releases.
- [ ] Compatibility matrix and stable release.
