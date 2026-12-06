# Known issues

## Experimental 0.2.2
- Android Apktool temporary storage is now explicitly configured through `Config.setTempDirectory`; this addresses a missing Android runtime path configuration, but the original device-specific `brut.androlib.res.Framework` failure still requires real-device retesting.
- Error reporting now includes nested exception classes/messages to expose the underlying cause if another failure occurs.

## Experimental 0.2.1
- Single APK only; APKS, XAPK, APKM and split sets are not implemented.
- Maximum input size is 1 GB and ZIP-expanded content is capped at 1.5 GB. These are local safety limits; APKs are not uploaded.
- Manifest package ID and selected manifest attributes are changed, but DEX strings, native libraries and assets are not rewritten.
- Successful signature verification does not guarantee app launch, login, OAuth or backend compatibility.
- The signing key is stored in Android Keystore and has no export/import flow yet. Uninstalling the app or losing the device can prevent future updates to variants signed with that key.
- Real-device testing has not yet been completed. CI compilation is not runtime validation.
- Temporary files are cleaned when selecting another source and after a build, but process interruption and abandoned exports can leave cache files until Android clears the cache.

## Compatibility risks
Hard-coded package strings; provider authorities; permissions; deep links and OAuth; backend allowlists; signature checks; Play Integrity/licensing/anti-tamper; shared UID; dynamic features and split APKs; native libraries; ABI and resource qualifiers; signing-block/alignment requirements; OEM installer behavior; large files and low storage.

## Failure policy
Fail closed. Preserve the source, remove incomplete outputs, explain the error, and never label a partial transformation as successful.
