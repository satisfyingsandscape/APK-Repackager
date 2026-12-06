# Changelog

## 0.2.5 — 2026-12-06

- Add multi-select import for raw split APK sets (one base APK plus matching configuration/feature splits).
- Validate common package ID, exactly one base APK and unique split names.
- Rebuild every selected APK with the same new package ID and local signing identity.
- Update the app label and clone icon badge on the base APK.
- Verify signatures and package IDs for every rebuilt APK.
- Export split sets as a ZIP with an installation note.
- Prevent sanitized split-name collisions in exported ZIP filenames.
- Update project documentation and known limitations.

**Important:** Split-set export is a ZIP of APK files, not a bundletool APKS archive. Extract the APKs and install them together with a split-APK installer. APKS/XAPK/APKM archive parsing and direct in-app installation are not included yet. This build is experimental and has not been validated on a physical Android device.
