# Technical architecture

## Current implementation

- MainActivity: Compose UI, Storage Access Framework import/export, background coroutine orchestration and progress/error status.
- ApkInspector: copies one APK to app-private cache, checks the ZIP structure/entry count, validates the manifest entry and reads package metadata through PackageManager. No arbitrary input-size cap is applied.
- PackageIdGenerator: proposes a distinct reverse-domain package ID and validates Android-compatible ASCII syntax.
- ApkRepackager: uses ARSCLib 1.4.0 to read and rewrite the binary manifest/resource table; edits the package ID, launcher label and a limited set of package-prefixed manifest attributes.
- LauncherIconBadger: asks Android PackageManager to load the source archive's Drawable, renders it to a 432px PNG, overlays a clone badge, adds a new mipmap-nodpi resource through ARSCLib and updates manifest icon/roundIcon references. This preserves the source artwork and rendered background, but flattens adaptive layers and vector resources into a raster image.
- ApkSigningKey: creates and reuses an RSA signing key in Android Keystore.
- apksig: signs with v1/v2/v3 and verifies the output before it can be exported.

## Current transformation boundary

The current migration changes the manifest package ID and selected manifest attributes. It does not perform a whole-program package rename. DEX strings, native libraries, assets, OAuth redirect registrations and remote backend configuration may still contain the original identity. Such references are not blindly replaced because arbitrary string replacement can corrupt unrelated application data or behavior.

## Pipeline

1. SAF URI to app-private cache; validate ZIP structure and manifest.
2. Inspect package metadata and validate the requested new identity.
3. Load APK resources and manifest with ARSCLib.
4. Reject shared-user-ID manifests; update package ID, launcher label and selected package-prefixed attributes.
5. Render and badge the original launcher Drawable where Android can resolve it; add a mipmap-nodpi PNG resource and update manifest icon references. If this fails, keep the original icon and report a warning.
6. Write an unsigned APK with ARSCLib.
7. Sign using the persistent Android Keystore RSA identity and apksig v1/v2/v3.
8. Verify signature and re-read the package ID with PackageManager.
9. Export through SAF. The original source file is never overwritten.

## Major risks / next work

- Add split APK set handling with consistent base/config split semantics and coherent signing/install/export.
- Add DEX/native/assets package-reference analysis and a conservative compatibility report.
- Test ARSCLib and LauncherIconBadger on Android API 26+ devices with diverse APK fixtures, including nine-patch resources, adaptive icons, vector icons and obfuscated resource tables.
- Add robust output cleanup, cancellation, progress reporting and free-space checks.
- Add a user-controlled signing-key backup/import workflow. Android Keystore keys are not portable by default; uninstalling the app/device loss can strand previously signed variants.
- Add instrumentation tests with redistributable test APK fixtures.
- Test actual installation, launch and update behavior on real devices. CI compilation alone is insufficient.

## Security / compatibility boundaries

- No root, no APK upload, and no broad storage permission.
- Do not rewrite unknown DEX/native references or bypass licensing, Play Integrity, anti-cheat, signature checks or remote access controls.
- A new package ID permits side-by-side installation only when the app does not depend on incompatible package/signature assumptions.
