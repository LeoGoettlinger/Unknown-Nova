# Unknown Nova — Minecraft 26.2 testing beta

**Published:** [0.9.1-nova-beta.1+mc26.2](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.9.1-nova-beta.1.mc26.2).
This is the user-authorized **mod-only testing prerelease**, not the stable migration release or a launcher release.26.3/26.4.1 are not included and remain failed experimental ports (151 /321 compiler errors in fresh run52943826304).

## Download and install

- [Installable mod JAR](https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/client-v0.9.1-nova-beta.1.mc26.2/unknown-nova-0.9.1-nova-beta.1%2Bmc26.2.jar)
- [Checksums](https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/client-v0.9.1-nova-beta.1.mc26.2/SHA256SUMS.txt), source JAR, complete corresponding source/build archive, build report and limitations are attached to the release.
- Requirements: **Minecraft26.2, Java25, Fabric Loader0.19.3+, Fabric API0.155.2+26.2**.
- Use a separate test instance; back up worlds/config first. Put only the installable JAR in `mods`, not the source JAR/archive. Do not install original Spectre alongside it (compatibility ID remains `spectre`).
- No launcher installer/automatic update or stable/latest channel promotion. The Java JAR is unsigned; no OS signature/Smart App Control acceptance is claimed. Never disable OS security controls to run it.

Installable JAR SHA-256:

```text
3b4754dbf3b4cd78aab6cd3b16477293077097ba804bdb131873fc96769857c2
```

## What actually passed

Source commit: `2ff2345215ec28dbe93517bb0d91becaf94d3807`.

[Original build52943826532](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52943826532): source/provenance/policy, full26.2 production beta build, Atlas and55 security /31 codec /37 persistence /26 protected-file fixtures passed; **real disposable native OS-vault checks on Windows/macOS/Linux all ran and passed**. Actual JAR packaging was checked for exact target/identity, production entrypoint/mixins, no smoke/newer-port classes, bundled secure-storage dependencies, source-built exact-target browser and inherited licenses. Sources and build inputs are attached.

That original workflow was **not wholly green**: its final publication step failed when resolving an untagged draft through GitHub's tag endpoint. The release stayed private. [Verification52944410174](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52944410174) then **passed**, checking the original successful jobs, unchanged build inputs, local artifact checksums and all seven downloaded remote asset hashes before publishing the same draft; hashes/channel were rechecked afterward. No asset was overwritten and no failed native/build check was skipped or relabeled as success.

The complete26.2 production Java/resource input tree has Git tree ID `cbd8806ee8d7d126777afacdde711ac2371cfcbb`, identical to measured baseline59b54a1. Newer SDL/render/API ports remain separate overlays; beta packaging changes only the generated version/description/beta marker, not those tracked production inputs.

**That does not prove absence of regressions.** Native graphics, game startup/mixin application, real account refresh/proxy/browser traffic, image quality and gameplay have not been fully accepted. Test feedback is still required. Native vault fixtures are not a complete security audit or a real-account game-session test.

Accounts/tokens and authenticated proxies persist in OS-vault-backed encrypted files. Locked/unavailable OS credential storage must be resolved normally; originals are preserved and there is no plaintext/key-file fallback. Never share config/vault data. Browser/addons remain opt-in; external services and addons have their own risks.

## Scope and evidence

Spectre GUI/layout is retained. Spectre authorship (Cody / cody-raves), GPL-3.0-only and inherited dependency notices remain. The source-built browser retains its license and corresponding source. Existing modules are not advertised as six newly merged donor features.

[`migration/BETA-26.2-RESULT.json`](migration/BETA-26.2-RESULT.json) records commit/run/job IDs and every asset digest. Full migration release gates remain false in [`migration/RELEASE-GATES.json`](migration/RELEASE-GATES.json); the later explicit testing-beta authorization is recorded separately in [`migration/BETA-26.2.json`](migration/BETA-26.2.json). No stable, launcher,26.3 or26.4.1 release is authorized by this exception.
