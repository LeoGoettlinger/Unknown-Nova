# Fabric API compatibility during the Spectre migration

The **requested** Nova targets are26.2,26.3 and26.4.1. These are not interchangeable Minecraft/API jars.

The uploaded Spectre0.9.1 foundation contains only a26.2 project: Java25, Loader0.19.3, Fabric API0.155.2+26.2. It also pins an embedded-browser dependency explicitly built for26.2. A fresh Nova build/game baseline is still required.

Real source/render/mixin/browser-dependency ports for26.3 and26.4.1 are pending. The build selector rejects these targets rather than relabeling26.2. See [`unknown-nova/nova-targets.json`](unknown-nova/nova-targets.json).

The previous Nova API164..170 matrix and old game results concern the retired core/fabric implementation. They do not establish Spectre compatibility. Its historical document is preserved at [`migration/history/FABRIC-API-COMPATIBILITY.md`](migration/history/FABRIC-API-COMPATIBILITY.md).

Future acceptance must use exact target-specific dependencies and actual runtime checks. Metadata predicates and successful compilation alone are insufficient. No new release has been published by the source migration.
