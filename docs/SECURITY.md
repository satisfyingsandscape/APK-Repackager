# Security and privacy

- APK contents stay on-device; the app declares no network permission. Build dependencies are resolved by Gradle during development/CI.
- Treat APK contents as untrusted input and parse them in a private workspace.
- The app does not impose an arbitrary APK file-size cap. Device storage, memory and ZIP structure remain practical constraints; malformed or excessive archives must fail safely.
- Never execute code from the selected APK.
- Use SAF, not root or broad storage permissions.
- Signing private keys are created in Android Keystore; never log, upload, hard-code or commit them.
- The current signing key is device/app-install scoped and has no backup/import support. Users must understand that uninstalling the app or losing the device can strand already-created signed variants.
- Do not silently disable signature, licensing, integrity, anti-cheat or security checks.
- Only use APKs the user owns or are authorized to modify.
