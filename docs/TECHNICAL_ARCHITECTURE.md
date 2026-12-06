# Technical architecture

## Current implementation

- MainActivity: Compose UI, Storage Access Framework import/export, background coroutine orchestration and progress/error status.
- ApkInspector: copies one APK to app-private cache, enforces a 1 GB input limit and a 1.5 GB ZIP expansion limit, validates the manifest entry and reads package metadata through PackageManager.
- PackageIdGenerator: proposes a distinct reverse-domain package ID and validates Android-compatible ASCII syntax.
- ApkRepackager: uses Apktool to decode and rebuild resources/manifest; edits the package ID, launcher label and a limited set of package-prefixed manifest attributes.
- ApkSigningKey: creates and reuses an RSA signing key in Android Keystore.
- apksig: signs with v1/v2/v3 and verifies the output before it can be exported.
- Android-compatible aapt2 is extracted from the apktool-android v1.0.0 AAR at build time. Apktool 3.0.3 is resolved from Maven. `java.io.tmpdir` is pointed at the app cache directory before Apktool creates temporary files, because Apktool 3.0.3 uses `File.createTempFile()` for this path.

## Current transformation boundary

The current release changes the manifest package ID and selected manifest attributes. It does not perform a whole-program package rename. DEX strings, native libraries, assets, OAuth redirect registrations and remote backend configuration may still contain the original identity. Such references are not blindly replaced because arbitrary string replacement can corrupt unrelated application data or behavior.

## Pipeline

1. SAF URI to app-private cache; enforce size and ZIP expansion limits.
2. Inspect package metadata and validate the requested new identity.
3. Decode APK resources and manifest with Apktool.
4. Reject shared-user-ID manifests; update package ID, launcher label and selected package-prefixed attributes.
5. Rebuild an unsigned APK with Apktool/aapt2.
6. Sign using the persistent Android Keystore RSA identity and apksig v1/v2/v3.
7. Verify signature and re-read the package ID with PackageManager.
8. Export through SAF. The original source file is never overwritten.

## Major risks / next work

- Add DEX/native/assets package-reference analysis and a conservative compatibility report.
- Test temp-file behavior and aapt2 execution on API 26+ devices and all supported ABIs.
- Test large and vendor-specific APKs; Apktool cannot rebuild every APK.
- Add split APK set handling with consistent base/config split semantics.
- Add a user-controlled signing-key backup/import workflow. Android Keystore keys are not portable by default; uninstalling the app/device loss can strand previously signed variants.
- Add output cleanup, persisted job state, cancellation and free-space checks.
- Add instrumentation tests with redistributable test APK fixtures.
- Test actual installation, launch and update behavior on real devices. CI compilation alone is insufficient.

## Security / compatibility boundaries

- No root, no APK upload, and no broad storage permission.
- Do not rewrite unknown DEX/native references or bypass licensing, Play Integrity, anti-cheat, signature checks or remote access controls.
- A new package ID permits side-by-side installation only when the app does not depend on incompatible package/signature assumptions.
