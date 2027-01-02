# Unknown Nova 0.9.2 — Minecraft26.2 testing release

**Published:** [0.9.2-nova-beta.1+mc26.2](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.9.2-nova-beta.1.mc26.2).
New **mod-only testing prerelease**, not latest/stable, not a launcher or26.3 build. The previous0.9.1 beta/tag/assets are untouched.

## Install

- [Installable JAR](https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/client-v0.9.2-nova-beta.1.mc26.2/unknown-nova-0.9.2-nova-beta.1%2Bmc26.2.jar)
- [Checksums](https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/client-v0.9.2-nova-beta.1.mc26.2/SHA256SUMS.txt); corresponding source JAR, complete build/source archive, build report, request and limitations are attached.
- Minecraft **26.2**, Java **25**, Fabric Loader **0.19.3+**, Fabric API **0.155.2+26.2**. Separate test instance; back up worlds/config. Only the main JAR belongs in `mods`, not source artifacts. Do not also install original Spectre (compatibility ID remains `spectre`).
- Unsigned Java mod; no executable installer/signature/Smart App Control acceptance. Never disable OS protections.

JAR SHA-256:

```text
ea98a9bda97372a425e59670f6651d2466977a33c40873521d9545b789998c9c
```

## Changes and fresh evidence

Selected Nova purple/logo on preserved Spectre GUI, Sound Detector, Progress Bar, held-item privacy, Staff List/Freecam enhancements and explicit-seed original ore prediction in existing Block ESP. No duplicate module registry; not a claim of complete Donut parity. Seed predictions are **original vanilla Overworld positions**, not current server block proof; accuracy/tag-isolation/runtime lifecycle still unaccepted.

Source **dc080485c4d6f41caa41ad09edd492004314e24d** (reviewed production tree fromc2435e4).
[Release workflow52980261144](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52980261144) **SUCCESS**: source/policy, fresh full production build, Atlas/security/storage fixtures, **115JUnit tests/0skipped**, real disposable native OS-vault round-trips on Windows/macOS/Linux, package/source identity checks and seven remote asset digests verified before/after publication. No old binaries reused.

Accounts/tokens/authenticated proxies remain persistent in OS-vault-backed encrypted files. On unavailable/locked vaults, preserve originals and resolve the OS credential service normally; no plaintext/key-file fallback. Do not share configuration or vault data.

Native/game/GUI/mixin startup, real account refresh/proxy/browser behavior and all new gameplay integrations are **not fully runtime-accepted**. No security audit/regression-free claim.26.3 still fails compilation;26.4.1 deferred. Launcher packaging/signature/account/game acceptance remains separate.

Canonical scoped evidence: [`migration/BETA-0.9.2-MC26.2-RESULT.json`](migration/BETA-0.9.2-MC26.2-RESULT.json). Global gates remain false in `migration/RELEASE-GATES.json`. Current development priority is26.3 compatibility, not additional donor-module expansion.
