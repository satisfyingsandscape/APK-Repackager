# APK Repackager

An offline-first Android app for creating separately installable variants of APKs you own or are authorized to modify.

> **Development status: experimental 0.2.4.** The current implementation uses ARSCLib instead of Apktool because Apktool's desktop-oriented AWT/ImageIO dependencies are not compatible with Android's runtime. The ARSCLib pipeline compiles in GitHub Actions, but has not yet been validated on a physical Android device. Do not treat this as a stable universal APK cloner.

## Current implementation

- Pick one APK through Android's Storage Access Framework.
- Inspect package name, label, version and file size locally.
- Validate a new display name and application/package ID.
- Read and rewrite the binary Android manifest and resource table with ARSCLib 1.4.0.
- Change the manifest package ID and launcher label; update selected package-prefixed manifest attributes such as provider authorities and custom permissions.
- Sign with a persistent RSA key stored in Android Keystore.
- Verify the resulting APK signature and confirm the rebuilt package ID before export.
- Save the new APK using Android's document picker.
- Keep the original APK unchanged. APK contents are processed locally and are never uploaded.

## Current limits and compatibility warnings

- One APK is processed at a time. APKS, XAPK, APKM and split APK sets are not implemented.
- There is no arbitrary APK file-size cap in the app. Actual limits depend on available device storage and memory.
- The current transformer does **not** rewrite arbitrary package-name strings embedded in DEX bytecode, native libraries, assets or server configuration. Apps that hard-code their original package ID may fail or behave incorrectly.
- OAuth redirects, provider authorities, signature permissions, Play Integrity, licensing, anti-tamper checks and backend allowlists can prevent a repackaged app from working.
- Shared-user-ID APKs are rejected.
- Automatic icon-badge editing is not implemented in this ARSCLib migration yet. The goal is to preserve the original icon artwork and background when it is added.
- The signing key currently lives in Android Keystore. It survives ordinary app updates, but uninstalling APK Repackager or losing the device may make future updates to already-created variants impossible. Key export/import is not implemented yet.
- A successful rebuild and signature verification do not prove that the app will launch or that its login/network features will work.

## Build and test

Open the project in Android Studio with JDK 17 and Android SDK 35. The first build resolves Maven dependencies. No root access is required. The app itself does not request network permission.

GitHub Actions run 59 successfully compiled the Android debug APK for this migration. Every push to `main` triggers another build and creates a versioned GitHub pre-release with the actual debug APK asset. CI compilation is not a substitute for installing the app and testing APK reconstruction on a real Android device. Releases are experimental, debug-signed test builds, not production Play Store releases.

## Dependency and license

The binary-resource editing engine is [ARSCLib](https://github.com/REAndroid/ARSCLib), version 1.4.0, distributed under the Apache License 2.0. See the upstream project for its license and notices.

## Safety

Use only APKs you own or are legally authorized to modify. This project is not intended to impersonate apps, bypass licensing, defeat anti-cheat, or evade security controls.

See the docs directory for the project specification, architecture, known issues and security notes. AI coding agents must read [AGENTS.md](AGENTS.md) before working; it includes the mandatory build-and-release workflow.
