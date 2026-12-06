# APK Repackager

An offline-first Android app for creating separately installable variants of APKs you own or are authorized to modify.

> **Development status: experimental 0.2.2.** The app now has an end-to-end decode → manifest edit → rebuild → sign → verify → export pipeline. It still needs real-device testing across APK families and Android versions. Do not treat this as a stable universal APK cloner yet.

## Current implementation
- Pick one APK through Android's Storage Access Framework.
- Inspect package name, label, version and file size locally.
- Validate a new display name and application/package ID.
- Decode and rebuild the APK with Apktool 3.0.3, using Android-specific temporary-directory configuration for its runtime.
- Change the manifest package ID and launcher label; update selected package-prefixed manifest attributes such as provider authorities and custom permissions.
- Sign with a persistent RSA key stored in Android Keystore.
- Verify the resulting APK signature and confirm the rebuilt package ID before export.
- Save the new APK using Android's document picker.
- Keep the original APK unchanged. APK contents are not uploaded.

## Current limits and compatibility warnings
- Input is limited to one APK, at most 1 GB, with a 1.5 GB uncompressed ZIP-content limit. APKs are copied and processed locally; they are never uploaded. The 1 GB cap is a local safety limit, not a network-transfer limit.
- APKS, XAPK, APKM and split APK sets are not implemented.
- The current transformer does **not** rewrite arbitrary package-name strings embedded in DEX bytecode, native libraries, assets or server configuration. Apps that hard-code their original package ID may fail or behave incorrectly.
- OAuth redirects, provider authorities, signature permissions, Play Integrity, licensing, anti-tamper checks and backend allowlists can prevent a repackaged app from working.
- Shared-user-ID APKs are rejected.
- The signing key currently lives in Android Keystore. It survives ordinary app updates, but uninstalling APK Repackager or losing the device may make future updates to already-created variants impossible. Key export/import is not implemented yet.
- A successful rebuild and signature verification do not prove that the app will launch or that its login/network features will work.

## Build
Open the project in Android Studio with JDK 17 and Android SDK 35. The first build downloads the Android-compatible aapt2 binary, verifies its published SHA-256 checksum, and resolves Maven dependencies. No root access is required. The app itself does not request network permission.

GitHub Actions builds a debug APK on pushes and pull requests. On pushes to `main`, it also creates or updates a versioned GitHub pre-release (`v<versionName>`) and attaches the installable debug-signed APK. Bump `versionName` in `app/build.gradle.kts` before publishing a new version. A green CI build checks compilation only; it is not a substitute for installing and testing repackaged apps on real devices. The attached APK is debug-signed and intended for testing, not a production Play Store release.

## Safety
Use only APKs you own or are legally authorized to modify. This project is not intended to impersonate apps, bypass licensing, defeat anti-cheat, or evade security controls.

See the docs directory for the project specification, architecture, known issues and security notes. AI coding agents must read [AGENTS.md](AGENTS.md) before working; it includes the mandatory build-and-release workflow.
