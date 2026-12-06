# Known issues

## Experimental 0.2.5 — ARSCLib, icon badge and split sets not device-validated

- The previous Apktool 3.0.3 implementation failed on Android because its nine-patch decoder depended on desktop-only javax.imageio and java.awt.image APIs. That runtime path has been replaced by ARSCLib 1.4.0.
- GitHub Actions compiles the ARSCLib, launcher badge and split-set code and runs package-ID unit tests, but no real-device APK transformation has yet been confirmed.
- A successful ARSCLib write and apksig verification do not prove the output installs or runs.
- Split sets require selecting the raw base APK and every matching split APK together. APKS, XAPK and APKM archive containers are not parsed.
- Split output is a ZIP containing signed APKs, not a bundletool APKS archive with toc.pb. Users must extract all APKs and install them together through a split-APK installer; direct in-app installation is not implemented.
- The current transformer updates the binary manifest/resource package mapping and selected manifest attributes. It does not rewrite package strings in DEX, native libraries, assets or server-side configuration.
- LauncherIconBadger renders the source Drawable through PackageManager and flattens it to a new PNG. This keeps the original visual art/background but not separate adaptive icon layers. Test actual rendering on Android 8+.
- If the original icon resource cannot be resolved, the app keeps the original icon and reports a warning. Some unusual icon configurations may therefore not receive a badge.

## Current functional limitations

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
