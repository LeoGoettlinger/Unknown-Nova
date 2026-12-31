> **Published26.2 testing beta:** [download, verification and known limits](../BETA-26.2.md). Mod only; no stable/launcher/newer-target acceptance. Earlier no-release statements below are revision-scoped or refer to the full migration.

> **Newer renderer evidence:** [pipeline port](../unknown-nova/ports/PIPELINE-PORT.md).59b54a1: baseline26.2 passes; actual-classpath SDL, media/dialog and post-effect checks pass on26.3/26.4.1; complete newer builds still fail151 /321. No GPU/native/game acceptance. Release remains blocked. Earlier revision-specific counts below are historical.

# OS-backed persistent storage and release request

Updated 2026-12-05. The user requests safer persistent credentials, completed Minecraft 26.2/26.3/26.4.1 support, then a release. This **supersedes the earlier no-release authorization**, but not the requirement for successful technical validation. Status: [RELEASE-GATES.json](RELEASE-GATES.json).

## Implemented storage design

The existing account/proxy adapters now use `ProtectedCredentialFiles` instead of writing sensitive JSON directly. The complete inner JSON (tokens and proxy credentials included) is protected with the JDK's established `AES/GCM/NoPadding` implementation: a random 256-bit key, a fresh 96-bit nonce per write, 128-bit authentication tag and a versioned, file-bound envelope. This integrates standard JCE; it is not a new cryptographic algorithm or security proof.

The key is stored through `com.microsoft:credential-secure-storage:1.0.0` with **persistent + secure REQUIRED**, backed by Windows Credential Manager, macOS Keychain or Linux Secret Service/keyring. JNA Platform 5.17.0 is explicitly packaged; the mod uses Minecraft's existing JNA/SLF4J rather than bringing an old transitive JNA core or logger backend. Third-party license/notice files are included. Upstream reference tag `v1.0.0`: `b2e8bf44bb4f401fc24c4fd8a0ab80b84bf08722`.

Normal desktop use retains saved accounts/proxies without re-entry after restart. The config directory contains ciphertext, not a colocated key or recoverable password. There is no silent plaintext, colocated-key or memory-only fallback.

## Migration and failure behavior

- Known Nova plaintext formats 1–3 are read from Nova's own account/proxy paths, validated by the real adapters, then atomically replaced with a protected envelope. The inner schema remains version 3; envelope format is separate.
- Invalid/unknown files remain unchanged/read-only. A missing or inaccessible vault key for an existing protected file never creates a replacement key or resets the file.
- A locked/missing/unavailable OS vault produces visible load/save status. Unlock the system vault or enable Linux Secret Service and restart Nova. Previous files remain unchanged; new secrets are not silently considered saved.
- Migration does not write a plaintext backup or erase/revoke old external copies. Replacing a file is not secure deletion: filesystem snapshots/backups may still contain previous plaintext. Protect/revoke previously exposed secrets separately.
- Keys are bound to the normalized absolute credential-file path. Moving/copying an instance or restoring ciphertext to another OS/user/path does **not** provide a portable vault backup. Secure export/recovery is not implemented; preserve access to the original OS account/vault.
- Files remain bounded and use private POSIX permissions, no-link checks and atomic writes. Plaintext input is capped at 700,000 bytes so the encoded envelope fits the existing 1 MiB limit. Large legacy stores are preserved with a visible migration failure, not truncated.

OS storage does not isolate credentials from another mod in the same JVM, a malicious same-user process, an unlocked OS session, screenshots/exports or compromised dependencies. Strings can remain in Java memory; clearing temporary arrays is best effort. Cross-process first-key-creation races and complete power-loss recovery are not certified.

## Validation

`ProtectedCredentialChecks` exercises standard JCE round-trips, fresh nonces, no plaintext in output, restart reads, unavailable/lost keys, corrupted envelope preservation, path binding, legacy migration, oversize and temporary-file behavior using synthetic data. Existing production-adapter persistence checks now inject disposable keys and assert encrypted output during migration. The separate `credential-vault.yml` workflow tests the real native stores on Windows/macOS/Linux with disposable entries and isolated CI keychains/Secret Service. Adding these fixtures is not itself a passing result; exact executed evidence belongs in [VALIDATION.md](VALIDATION.md).

## Version support and publication

The exact-target compiler dependencies are now inspected directly (`describeTargetApi`) before applying further API migrations. Donor imports alone are not authoritative for changed class locations/method signatures. No GUI/module exclusion, fake native backend or GLFW use with SDL handles is allowed to manufacture passing builds.

Both newer targets were still failing at the start of this request (361/543 errors on the prior implementation). User authorization does not make them supported. Release workflows remain blocked while source ports/game/runtime/artifact gates fail. The old `.github/beta-release-request.json` describes the already published historical beta and must not be republished as this implementation.


Executed storage evidence: `63e36ee` full 26.2/55 security/31 codec/37 adapter/26 protected-file checks passed in [52871493620](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493620). **All three native vault jobs passed** in [52871493674](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493674). Newer builds still fail in [52871493626](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493626); this prevents the requested completed-version release.
