# APK Repackager

An offline-first Android project for creating separately installable variants of APKs you own or are authorized to modify.

> **Development status:** early prototype. The current app can select and inspect a single APK and prepare a proposed display name/package ID. It does **not yet rebuild or sign APKs**.

## Goals
- Run locally on Android; no root and no upload of APK contents.
- Select an APK with Android's Storage Access Framework.
- Inspect package metadata and validate user input.
- Eventually rebuild compatible APKs with a new application ID, display name and signing certificate.
- Clearly report unsupported formats rather than producing a broken APK.

## Build
Open in Android Studio (JDK 17, Android SDK 35). GitHub Actions builds a debug APK on pushes and pull requests.

## Current limitations
- Only a single `.apk` input is accepted.
- `.apks`, `.xapk`, split APK sets and APKM are not implemented.
- Manifest/resource rewriting, APK rebuilding and APK signing are not implemented.
- Hard-coded package references, OAuth redirects, provider authorities, integrity checks and backend allowlists may prevent an app from working after repackaging.

Use only APKs you are legally allowed to modify. Never use this project to impersonate apps, bypass licensing, defeat anti-cheat, or evade security controls.

See the `docs/` directory for requirements, architecture, risks, security and roadmap.