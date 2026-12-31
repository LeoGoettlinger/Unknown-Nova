# Archived donor Yarn export (not an active build input)

Current Nova candidate/UI builds use `launcher/ui/package-lock.json` and `npm ci`.
The previous `ui/yarn.lock` and `ui/bunfig.toml` are preserved here without changing
one byte. They are not a second supported dependency graph or a current Flatpak
release recipe. The imported comment about flatpak-node-generator did not have a
corresponding active Flatpak manifest/generator in this checkout.

Why archive rather than reset after builds: npm 10.9.9's Arborist writes the
project-root Yarn export while saving its hidden node_modules lock, even for
`npm ci --ignore-scripts`. The old Yarn export contained Linux-specific optional
packages; Windows/macOS installs rewrote those entries. npm 11.21.3 reproduced
the same behavior. Selecting npm for Tauri does not prevent that earlier write.
See `migration/LAUNCHER-NPM-CI-LOCK-WRITER.json` for reproducible scope and hashes.

No reset, mutation allowlist, read-only-file trick or dependency-version-check
bypass is used. Phase checkpoints and the final strict tracked-input gate remain.
`ui/bun.lock` is unchanged for the imported Nix recipe; that recipe and its fixed
output hash have **not** been accepted as a current Nova packaging pipeline.
A future supported Flatpak recipe must use the canonical npm lock, not this
historical export. Original donor provenance/licenses and backups remain intact.
