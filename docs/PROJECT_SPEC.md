# Product specification

## Current experimental MVP (0.2.1)

- Native Android app in Kotlin/Jetpack Compose.
- Storage Access Framework picker for one APK.
- Local package metadata inspection, a 1 GB input limit and a 1.5 GB ZIP expansion limit.
- Editable display name and distinct package ID.
- Apktool decode/edit/rebuild pipeline.
- Manifest package ID and application label changes; selected package-prefixed authorities/permissions/task affinity are updated.
- Persistent RSA signing identity stored in Android Keystore.
- APK signature generation (v1/v2/v3) and verification with apksig.
- Re-read package ID before allowing export through SAF.
- No network permission and no APK upload.
- Clear errors for unsupported input and shared-user-ID manifests.

## Current limitations

- No split APK, APKS, XAPK or APKM support.
- No general DEX/native library/assets package-name rewrite.
- No guarantee that app login, licensing, integrity, OAuth or backend behavior survives.
- Signing key export/import and recovery are not implemented.
- No real-device compatibility matrix yet; CI compile success does not prove runtime success.

## Full target

- Support split-package containers and keep all split APKs consistent.
- Analyze DEX/resources/native payloads for package-bound references.
- Provide a conservative compatibility report before rebuilding.
- Add explicit signing-key backup/import and multiple signing profiles.
- Verify installability and test launch behavior across Android versions.
- Preserve original APK and export a complete, verified result.
- Add cleanup, cancellation, progress reporting and disk-space checks.

## Release acceptance criteria

- Original APK hash unchanged.
- Output package ID is distinct and valid.
- Output label matches user input.
- Output signature verification succeeds.
- Output installs beside original on documented devices.
- Repackaged app launches and key flows are tested.
- Repeated builds with the same signing identity can update the existing repackaged variant.
- Unsupported inputs fail safely; no false success state.
