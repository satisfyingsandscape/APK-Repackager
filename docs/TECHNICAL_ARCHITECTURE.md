# Technical architecture

## Current prototype
- `MainActivity`: Compose UI and document picker.
- `ApkInspector`: copies the selected document into private cache, validates ZIP/manifest presence and reads package metadata through PackageManager.
- `PackageIdGenerator`: proposes a distinct reverse-domain package ID and validates its syntax.
- No transformation engine is connected; the Repackage button is disabled.

## Planned pipeline
1. SAF URI to private workspace; enforce size/free-space limits.
2. Detect APK vs archive containing split APKs; reject ambiguous inputs.
3. Parse binary XML, resources.arsc, DEX, native libraries, manifest components and signing block.
4. Produce a transformation plan and compatibility risk report.
5. Rebuild manifest/resources using a maintained Android-compatible toolchain.
6. Audit package references in DEX/resources/native payload; change only understood references.
7. Rebuild and align.
8. Sign with maintained apksig support; v4 is an additional idsig artifact, not a replacement for v2/v3.
9. Verify signer, package ID, label, ZIP integrity and installability.
10. Export through SAF and optionally launch Android's installer.

## Major risks
- APKTool is a desktop Java toolchain with native/platform assumptions; it cannot be assumed to run on Android just by adding a dependency.
- PackageManager inspects APK metadata but does not provide an API to rewrite binary manifests/resources.
- Hard-coded package IDs, provider authorities, signature permissions, shared UID, OAuth callbacks, Play Integrity, licensing and server allowlists can break.
- Native libraries may embed package identifiers.
- Split APKs must remain a consistent install set.
- Losing the signing key prevents updates to already-installed repackaged variants.

## Modules planned
`app`, `core/analysis`, `core/transform`, `core/signing`, `core/formats`, `docs`.
