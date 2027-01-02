> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Launcher upstream reuse

The current source baseline is the newly uploaded **LiquidLauncher0.8.0**, not the previous0.7.1 adaptation. Its full UI source/resources were copied into `launcher/ui/`, then branding, service calls and documented safety/runtime corrections applied. Original component styles/layout remain verified against the archive.

Native upstream files were imported/merged with retained Nova secure service/runtime changes. Exact decisions: [`UPSTREAM-080-IMPORT.json`](UPSTREAM-080-IMPORT.json). Original/adapted component hashes: [`LIQUIDLAUNCHER-FORK.json`](LIQUIDLAUNCHER-FORK.json). Active call flow, limits and incomplete integration: [`LIQUIDLAUNCHER-FORK.md`](LIQUIDLAUNCHER-FORK.md).

This does not mean the LiquidBounce client, marketplace or premium service is active, nor that the new fork has native/game acceptance. The previous source and acceptance evidence remain historical.
