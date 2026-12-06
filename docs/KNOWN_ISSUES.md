# Known issues

## Experimental 0.2.3 — real-device runtime blocker
- The user still encounters `NoClassDefFoundError: javax.imageio.ImageIO` with `ClassNotFoundException` while processing an APK. This is an Android platform compatibility issue in Apktool 3.0.3, not an input size or package ID issue.
- Upstream Apktool 3.0.3 `ResNinePatchStreamDecoder` uses `javax.imageio.ImageIO` and desktop `java.awt.image.BufferedImage`, `Raster`, and `WritableRaster` to decode/re-encode nine-patch PNG resources. Android does not provide these desktop APIs.
- A valid fix must replace/adapt this decoder using Android graphics APIs while preserving nine-patch chunk metadata, padding, stretch divs and optical/layout bounds, or switch to a maintained Android-compatible Apktool runtime. Adding ImageIO alone is insufficient because java.awt.image is also missing.
- Apktool 3.0.3 `brut.util.OSDetection` also assumes non-null `os.name` and `sun.arch.data.model`; the app now initializes these and `user.home`/`java.io.tmpdir` before use. This only addresses the previously observed `ExceptionInInitializerError` caused by null system properties.
- Version 0.2.3 CI compiled and a GitHub pre-release APK asset exists, but real-device runtime testing exposed this blocker. Do not describe the app as working or stable.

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
