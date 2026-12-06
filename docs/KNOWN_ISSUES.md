# Known issues

## Experimental 0.2.4 — ARSCLib migration not yet device-validated

- The previous Apktool 3.0.3 implementation failed on Android because its nine-patch decoder depended on desktop-only javax.imageio and java.awt.image APIs. That runtime path has been replaced by ARSCLib 1.4.0 in the current development branch.
- The ARSCLib implementation has not yet been confirmed to build successfully in CI or to process representative APKs on a physical Android device. Do not describe the migration as working until those checks pass.
- A successful ARSCLib write and apksig verification do not prove the output installs or runs.
- The current transformer updates the binary manifest/resource package mapping and selected manifest attributes. It does not rewrite package strings in DEX, native libraries, assets or server-side configuration.
- Adaptive icon and icon-badge preservation is not implemented yet.

## Current functional limitations

- Single APK only; APKS, XAPK, APKM and split sets are not implemented.
- No arbitrary APK file-size cap is applied. Device storage and memory are still finite.
- Shared-user-ID manifests are rejected.
- Successful signature verification does not guarantee app launch, login, OAuth or backend compatibility.
- The signing key is stored in Android Keystore and has no export/import flow yet. Uninstalling the app or losing the device can prevent future updates to variants signed with that key.
- Real-device testing has not yet been completed. CI compilation is not runtime validation.
- Temporary files may remain in cache after process interruption until Android clears the cache.

## Compatibility risks

Hard-coded package strings; provider authorities; permissions; deep links and OAuth; backend allowlists; signature checks; Play Integrity/licensing/anti-tamper; shared UID; dynamic features and split APKs; native libraries; ABI and resource qualifiers; signing-block/alignment requirements; OEM installer behavior; large files and low storage.

## Failure policy

Fail closed. Preserve the source, remove incomplete outputs, explain the error, and never label a partial transformation as successful.
