# Product specification

## Prototype
- Native Android app in Kotlin.
- Storage Access Framework picker.
- Local APK metadata inspection and input validation.
- Editable display name and package ID.
- Clear progress/error reporting.
- No network permission and no APK upload.
- Repackage action stays disabled until a real rebuild/sign pipeline exists.

## Full target
- Decode binary manifest/resources.
- Change package/application ID and launcher label.
- Audit package-bound references; never blindly replace arbitrary strings.
- Rebuild APK and preserve unrelated resources/code.
- Sign with a maintained Android signing implementation.
- Verify signature, package ID, label, ZIP integrity and installability.
- Protect signing keys and explain backup/update implications.
- Export through SAF and optionally invoke Android installer.

## Formats
- `.apk` first.
- `.apks`, `.xapk`, `.apkm` later, with split-set integrity and ABI/density/language handling.

## Release acceptance criteria
- Original APK hash unchanged.
- Output package ID is distinct and valid.
- Output label matches user input.
- Signature verification succeeds.
- Output installs beside original.
- Launch and key flows tested on documented Android versions.
- Unsupported inputs fail safely; no false success state.
