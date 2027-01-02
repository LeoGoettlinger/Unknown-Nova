> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# LiquidLauncher

- Cargo workspace, one crate per layer; a crate never depends on one above it:
  - `crates/minecraft`: installs and starts Minecraft (versions, libraries, assets, Java). Feature `auth`: Microsoft
    and offline accounts. No Tauri, nothing of LiquidBounce.
  - `crates/liquidbounce`: LiquidBounce's API, account, builds, the mods a game starts with (`prelauncher`). Features
    `marketplace`, `modrinth`. No Tauri: what needs a window comes in through a trait (`prelauncher::DownloadPage`)
    or a callback (`MinecraftAccount::auth_msa_webview`).
  - `crates/gui`: what the Tauri apps share: `Runner`, webviews, window effects, `Options`.
  - `crates/launcher`: the launcher app.
- `ui/` is the frontend (Svelte, bun), built to `ui/dist`. Run the launcher from there: `bun run launcher dev`.
- Current Nova frontend/candidate builds use `ui/package-lock.json` with npm ci. Historical Yarn export and its Bun export configuration are preserved byte-for-byte under `packaging/legacy-locks/`, outside npm's project root. `ui/bun.lock` remains for the imported Nix path, which is not accepted as a current Nova release pipeline. Do not regenerate a second active lock graph in `ui/`.
- An app sets `liquidlauncher_minecraft::USER_AGENT` before the first request.
