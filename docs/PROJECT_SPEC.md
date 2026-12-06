# Product specification

## Current experimental MVP (0.2.4)

- Native Android app in Kotlin/Jetpack Compose.
- Storage Access Framework picker for one APK or a multi-selection of raw split APK files.
- Split-set validation: exactly one base APK, matching package IDs and unique split names.
- Local package metadata inspection with no arbitrary file-size cap; device storage and memory remain practical constraints.
- Editable display name and distinct package ID.
- ARSCLib 1.4.0 binary manifest/resource-table rewrite pipeline.
- Manifest package ID and application label changes; selected package-prefixed authorities, permissions and task-affinity attributes are updated.
- Launcher icon badge: render the source archive icon through Android PackageManager, draw a clone marker, add a new mipmap-nodpi PNG resource and point manifest icon references to it. Original artwork and visible background are retained; adaptive layers are flattened.
- Persistent RSA signing identity stored in Android Keystore.
- APK signature generation (v1/v2/v3) and verification with apksig.
- Rebuild every selected split with the same new package ID and signing identity.
- Export a single APK or a ZIP containing the signed base and split APKs.
- Re-read package ID before allowing export through SAF.
- No network permission and no APK upload.
- Clear errors for unsupported input and shared-user-ID manifests.

## Current limitations

- APKS, XAPK and APKM archive containers are not parsed directly.
- Split sets are exported as a ZIP of APK files, not a bundletool APKS archive with toc.pb; direct in-app installation is not implemented.
- No general DEX/native library/assets package-name rewrite.
- Unusual or unresolved launcher icon resources may retain the original icon without a badge; the app reports a warning.
- Badge output is a flattened PNG, not a fully editable adaptive icon layer set.
- No guarantee that app login, licensing, integrity, OAuth or backend behavior survives.
- Signing key export/import and recovery are not implemented.
- No real-device compatibility matrix yet; CI compile success does not prove runtime success.

## Full target

- Support APKS/XAPK/APKM containers and update their metadata safely where feasible.
- Install split APK sets directly through Android PackageInstaller sessions, or export a standards-compliant bundletool archive.
- Analyze DEX/resources/native payloads for package-bound references.
- Provide a conservative compatibility report before rebuilding.
- Add explicit signing-key backup/import and multiple signing profiles.
- Preserve original icon artwork/background and, where possible, adaptive layers when applying the badge.
- Verify installability and test launch behavior across Android versions.
- Preserve original APKs and export a complete, verified result.
- Add cleanup, cancellation, progress reporting and disk-space checks.

## Release acceptance criteria

- Original APK hashes unchanged.
- Output package ID is distinct and valid.
- Output label matches user input.
- Output signature verification succeeds for every APK in a split set.
- Output installs beside original on documented devices.
- Repackaged app launches and key flows are tested.
- Repeated builds with the same signing identity can update the existing repackaged variant.
- Unsupported inputs fail safely; no false success state.
