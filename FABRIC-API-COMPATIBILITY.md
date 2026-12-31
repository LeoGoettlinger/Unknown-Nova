> **26.2 testing mod beta is available:** [scope, installation and evidence](BETA-26.2.md). The newer targets below remain unaccepted and are not shipped.

> **Latest request:** [OS-backed encrypted persistence and release gates](migration/PROTECTED-STORAGE.md). The previous plaintext design is superseded. Release is requested, but unfinished target/runtime gates still block publication.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Exact-target compatibility on the Spectre foundation

Requested targets remain **26.2,26.3,26.4.1**. They are not interchangeable Minecraft/API/browser JARs.

| Target | Fabric API / Loader | Actual state |
|---|---|---|
|26.2|0.155.2+26.2 /0.19.3|Real Spectre build, source-built hardened26.2 MCEF, security CPU/serialization checks and Atlas CPU checks passed on59b54a1/run52887943363. No actual game/GUI/account runtime acceptance.|
|26.3|0.170.0+26.3 /0.20.1|Explicit experimental source compile, not yet buildable. Measured compiler errors652→394→361→347→321→267→266→256→203→151 on59b54a1/run52887943300. SDL platform type-check passes; rendering/method/mixin/runtime work remains.|
|26.4.1|0.170.1+26.4.1 /0.20.1|Explicit experimental source compile, not yet buildable. Measured compiler errors773→576→543→507→499→443→442→432→379→321 on59b54a1/run52887943300. SDL platform type-check passes; additional rendering/API/runtime work remains.|

All use Java25. Newer compile attempts are real builds of the full shared Spectre source, not relabeled26.2 binaries or module-excluded variants. They rebuild the pinned MCEF sources against the exact game/API target;26.4 MCEF source is recompiled for26.4.1, not shipped as a foreign-target prebuilt JAR. Generated mod metadata uses exact Minecraft predicates.

Normal target selection still **rejects unaccepted newer targets**. `--experimental` is required to attempt their source builds. The active client also checks actual loaded Minecraft and Fabric API metadata against its built-for target; a higher-numbered API for another Minecraft target is rejected.

References: [`unknown-nova/nova-targets.json`](unknown-nova/nova-targets.json), [source port details](unknown-nova/ports/README.md), [scoped validation](migration/VALIDATION.md). Compilation alone would still not accept rendering, mixin injection, game behavior or native browser execution.

The former Nova164..170 compatibility matrix belongs to the retired core/fabric implementation. Its history is retained at `migration/history/FABRIC-API-COMPATIBILITY.md`. No new release.
