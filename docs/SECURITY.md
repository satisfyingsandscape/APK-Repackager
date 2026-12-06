# Security and privacy

- APK contents stay on-device; the app declares no network permission. The first development build downloads open-source build dependencies and the aapt2 binary.
- Treat APK contents as untrusted input and parse them in a private workspace.
- Import enforces a 1 GB file-size limit, a ZIP entry-count limit and a 1.5 GB expanded-content limit. These limits protect local processing resources; APK contents are never uploaded.
- Never execute code from the selected APK.
- Use SAF, not root or broad storage permissions.
- Signing private keys are created in Android Keystore; never log, upload, hard-code or commit them.
- The current signing key is device/app-install scoped and has no backup/import support. Users must understand that uninstalling the app or losing the device can strand already-created signed variants.
- Do not silently disable signature, licensing, integrity, anti-cheat or security checks.
- Only use APKs the user owns or is authorized to modify.
