# Security and privacy

- APK contents stay on-device; the prototype declares no network permission.
- Treat APKs as untrusted input and parse them in a private workspace.
- Add size, entry-count, decompression-ratio and path-traversal limits before archive processing.
- Never execute code from the selected APK.
- Use SAF, not root or broad storage permissions.
- Signing keys are secrets: never log, upload, hard-code or commit them.
- Future key storage should use Android Keystore where possible and explain backup limitations.
- Do not silently disable signature, licensing, integrity, anti-cheat or security checks.
