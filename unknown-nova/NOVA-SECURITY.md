> **Published26.2 testing beta:** [download, verification and known limits](../BETA-26.2.md). Mod only; no stable/launcher/newer-target acceptance. Earlier no-release statements below are revision-scoped or refer to the full migration.

# Nova persistent storage and security boundaries

Updated 2026-12-05. Current implementation uses **OS-vault-backed encrypted credential files**. It supersedes both the earlier session-only policy and the subsequent plaintext persistence design. Persistence/convenience is retained; no independent security certification is claimed.

## Stored accounts and proxies

The existing account/proxy adapters retain offline profiles, Microsoft refresh tokens, supplied session access tokens, proxy username/password and enabled state across restarts. Inner JSON schema 3 reads known Nova formats 1–3; pasted session access tokens can still expire. This does not change the launcher's separate credential service.

`ProtectedCredentialFiles` encrypts the complete sensitive JSON through standard JCE `AES/GCM/NoPadding`: random 256-bit key, fresh 96-bit nonce, 128-bit tag, versioned envelope and path-bound additional authenticated data. The config file stores only the envelope/nonce/ciphertext. The key is kept through the established Microsoft credential-storage library in **Windows Credential Manager / macOS Keychain / Linux Secret Service**, using persistent + secure REQUIRED. No colocated key file, obfuscation, plaintext fallback or silent session-only fallback.

See [design, dependencies and limitations](../migration/PROTECTED-STORAGE.md). Source dependencies and third-party license/notice files are included; JNA Platform is explicitly packaged and Minecraft supplies the JNA core/SLF4J runtime.

## Existing files and failures

- Nova reads only its own `config/unknown-nova/accounts.json` and `proxies.json`, not other clients' directories.
- Successfully parsed/validated known legacy plaintext files are atomically rewritten with protection. Invalid/unknown files remain preserved read-only. No plaintext migration backup is created.
- An unavailable/locked vault or missing existing key prevents overwrite/key replacement. Load/save errors appear in the existing status surfaces; unlock the OS vault/enable Linux Secret Service and restart. A failed save is never reported as durable storage.
- Old backups/snapshots and external plaintext copies are not securely erased or revoked. A file replacement cannot guarantee deletion of old filesystem blocks.
- Key aliases bind to normalized absolute file paths. Copying a config/instance to another path/user/OS does not migrate its vault key. Secure portable export/recovery is not implemented.

File IO remains bounded, no-link checked and atomically replaced with unpredictable private same-directory temporary files. POSIX files/directories are owner-only where supported; Windows ACLs are inherited and broader desktop ACL acceptance remains pending. Protected plaintext is capped at 700,000 bytes to keep the Base64 envelope inside the 1 MiB IO bound; oversized legacy files are preserved with a visible migration failure, not truncated.

This is **not a sandbox against other mods in the same JVM or malicious same-user code**, an OS compromise defense, secure deletion, complete race/power-loss proof or memory secrecy. Java strings can remain in memory. Array clearing is best effort. Concurrent first-key creation across independent processes and secure recovery/portability remain limitations.

## Services and authentication

Installed addons and the embedded browser need no extra opt-in JVM flags. Explicit `unknownnova.disableAddons` / `unknownnova.disableBrowser` switches remain available. Addons execute trusted code, not sandboxed code. Browser use can download/load native Chromium and contact media sites; unsafe disabled-web-security overrides remain removed and writable browser data stays under Nova. Native browser integrity/navigation/cookies still need acceptance. Lyrics Online remains off by default.

Authentication retains exact HTTPS host/path allowlisting, no redirects, bounded bodies, timeouts and verification URL/code checks. Free-form provider messages and credential contents are not included in persistence error logs. Startup verifies exact loaded Minecraft/Fabric API target; it does not make an unfinished source port supported.

## Executed evidence and release boundary

On `63e36ee`, [baseline 52871493620](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493620) **passed** the full 26.2 build, 55 JDK security checks, 31 codec cases, 37 real account/proxy adapter persistence cases, 26 protected-file/JCE/vault-contract cases and Atlas/source checks. All fixtures use synthetic data, not real credentials.

[Native vault run 52871493674](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493674) **passed on Windows, Linux and macOS**, including functional checks and real disposable OS-store write/read/update/delete round-trips. CI used a disposable macOS keychain and Linux Secret Service; this is not every user's desktop configuration, live login or game/native-window acceptance.

Both newer target builds still fail; real account/refresh/proxy connections, physical GUI/input, native browser and game/mixin behavior remain gates. The user now requests a release **after** safer persistence and completed version support; authorization is recorded in [release gates](../migration/RELEASE-GATES.json), separate from technical readiness. No stale historical beta is republished.

Native fixtures use fresh OS-store calls with no in-process key cache; they do not simulate an OS reboot or a full real-account game-process restart. Latest unchanged-storage baseline `875bf86` / [52873096385](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52873096385) passed again with the same 55/31/37/26 fixture totals and Atlas/source checks.

Latest unchanged-storage baseline 59b54a1 / [52887943363](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943363) **SUCCESS** again with55 /31 /37 /26 fixture totals. SDL/ImGui platform source now type-checks against both newer target classpaths, but 59b54a1 / [52887943300](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943300) still **FAILS151 /321** in the complete builds. These input/window/media/dialog changes do not modify protected storage or accept live account, game, renderer or native-window behavior.
