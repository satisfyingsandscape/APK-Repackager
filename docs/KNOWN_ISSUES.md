# Known issues

## Prototype
- Single `.apk` only.
- Reads package metadata and proposes a new ID.
- Does not edit binary manifest/resources, rebuild, sign, verify or install output.
- Selected APK is copied into app cache; automated cleanup remains to be implemented.

## Compatibility risks
Hard-coded package strings; provider authorities; permissions; deep links and OAuth; backend allowlists; signature checks; Play Integrity/licensing/anti-tamper; shared UID; dynamic features and split APKs; native libraries; ABI and resource qualifiers; signing-block/alignment requirements; OEM installer behavior; large files and low storage.

## Failure policy
Fail closed. Preserve the source, remove incomplete outputs, explain the error, and never label a partial transformation as successful.
