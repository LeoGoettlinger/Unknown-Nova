> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Nova storage and security boundaries

Updated 2026-12-05. This describes the active Spectre-based Nova source, **not an independent audit, game acceptance or release authorization**. The inherited `SECURITY-REPORT.md` describes an older upstream artifact.

## Persistent accounts and proxies — convenience restored

The earlier session-only policy was rejected and is superseded. Normal use does not require logging in or re-entering proxy credentials on every restart.

- `config/unknown-nova/accounts.json` stores offline profiles, Microsoft **refresh tokens**, and supplied session **access tokens**. Existing sign-in/refresh logic remains responsible for renewing Microsoft sessions. A saved session-only access token can still expire; persistence cannot make it renewable.
- `config/unknown-nova/proxies.json` stores proxy settings **including username/password**, the enabled selection and ping state.
- Format 3 reads the known versions 1, 2 and 3 from Nova's own paths. It saves the full current list atomically in format 3. Files in old Spectre/other-client directories are not searched or imported automatically.
- Unknown versions, missing lists, unsupported entries and malformed files are preserved read-only. The original file is not silently replaced with an empty/partial list. Write errors appear in the existing account/proxy status surfaces, not merely in a log.
- These files are **sensitive, unencrypted local JSON**, not an OS vault. Do not upload them with bug reports, profiles, screenshots or public backups. Another mod/process with the same user's access can read them. The launcher's separate OS-keyring behavior has not changed.

### Donor comparison performed before implementation

The updated uploaded LiquidBounce sources serialize `JavaAuthManager.toJson()` through their Microsoft account JSON and atomic Gson configuration writer, including refresh/cached tokens. Meteor stores account data and proxy settings in NBT; its Microsoft account refresh token occupies the inherited account `name` field. NBT is serialization, **not encryption**. No encrypted-at-rest layer was found in those inspected paths. The Donut search did not establish a comparable account persistence implementation.

Nova follows their persistent-local-data convenience rather than claiming these formats protect secrets cryptographically. An OS vault was investigated but is **not** an installed dependency or a prerequisite for persistence. See [inspection and implementation record](../migration/PERSISTENCE-REBRAND.md).

## Local file handling retained

Credential-list IO is bounded to 1 MiB, rejects symlink paths/non-files and traversal, uses unpredictable same-directory temporary files and atomic replacement, and creates owner-only POSIX files/directories where supported. If atomic replacement is unsupported, saving fails visibly rather than falling back to a partial in-place write. Windows files inherit directory ACLs; cross-user Windows ACL acceptance remains pending.

This is not a same-user/JVM sandbox, a complete race-condition defense, secure deletion, disk encryption or token revocation. No real user credential files were inspected during development. Old Spectre files, provider-side sessions and external backups remain untouched.

## Services, authentication and version checks

- Installed Spectre addon entrypoints work normally unless explicitly disabled with `-Dunknownnova.disableAddons=true`. Installing an addon grants it code execution in the process; it is not sandboxed.
- The embedded media browser no longer needs an extra opt-in JVM flag. `-Dunknownnova.disableBrowser=true` disables it. Its prelaunch creates browser directories/sets AWT state; opening the feature may initialize/download native Chromium and contact media sites. This is not native-browser authenticity or interoperability acceptance.
- Each target builds its pinned, licensed MCEF source against the exact Minecraft/API version. Unsafe disabled-web-security/autoplay/DRM argument overrides remain removed; writable browser data stays under Nova.
- Lyrics Online still defaults **off** in both module and service. Users can enable the existing setting; this credential change does not enable unrelated outbound track/artist queries.
- Authentication retains exact HTTPS host/path allowlisting, no redirects, bounded bodies, timeouts and verification URL/code validation. Provider error text and credential-record string output are redacted/restricted. No token or password is intentionally included in persistence-error logging.
- Startup checks the loaded Minecraft/Fabric API target. A higher API number built for a different game is not accepted. These checks do not make an unfinished port supported.

## Validation boundaries

Synthetic fixtures cover policy, private bounded atomic file IO, symlink/traversal/oversize rejection, HTTP bodies, auth destinations, target mismatches, persistent JSON round-trips and actual account/proxy load/save adapters. No live account, provider login, browser, multiplayer server or world is used. Exact results and revisions are recorded in [validation](../migration/VALIDATION.md).

Real login/refresh/restart/logout, authenticated proxy connections, native browser integrity/navigation/cookies, GUI/game/mixin behavior and Windows ACL acceptance remain separate gates. No newly combined six-feature donor batch, signing approval or new release is implied.
