# Explicit current-build testing prereleases

**Published: launcher0.3.0-beta.1and both exact-target mod testing distributions.**
Independent draft download/rehash of all63assets PASS; session publication and public
metadata/URL verification PASS. **Final independent public-byte rehash PASS**: [read-only run53179217083](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53179217083), source300e229. All63public files have identical asset IDs, names, sizes and SHA256 before/after publication. Full machine evidence: [`migration/TESTING-PRERELEASE-RESULT.json`](migration/TESTING-PRERELEASE-RESULT.json).

- [Launcher — Windows x86_64NSIS, Linux x86_64DEB, macOS Apple Silicon DMG](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.3.0-beta.1)
- [Minecraft26.2testing distribution](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.9.3-nova-dist-candidate.23.mc26.2)
- [Minecraft26.3testing distribution](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.9.3-nova-dist-candidate.23.mc26.3)

**All prerelease, not Latest, not stable1.0.** The user explicitly requested
actual publication after feasible preparation. `migration/TESTING-PRERELEASE.json` is the
scoped authorization. The original requested stable1.0timestamp does not prohibit this
later testing-only request; stable1.0is still not accepted or scheduled.

## Exact scope

1. **Launcher0.3.0-beta.1**: unchanged production binaries from
   `958aab16451d765a2c54c84146ce5c2d627241dd`, successful8-job run
   [53169855877](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53169855877).
   Windows x86_64NSIS, Linux x86_64DEB, macOS Apple Silicon DMG. Hosted installation/removal,
   exact installed binary/plugin hashes and fixture preservation passed. The installed
   production launcher/game was **not** executed in those checks.
2. **Managed mod distributions for26.2and26.3**: unchanged production JARs/files from
   `9bb96d07f47b328d5e8e4d59f125eef5b08ae29b`, successful4-job run
   [53152201458](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53152201458).
   Exact `client-v<descriptor version>` tags preserve all embedded remote URLs. Internal
   dist-candidate version labels are retained, not relabelled1.0. Only the previously unpublished
   descriptor sequence is raised from its internal run number to the publication workflow run ID,
   plus the matching manifest digest in release-build.json; original descriptors/reports are retained.
   All other descriptor fields and payload bytes stay identical. This prevents the preview launcher
   selecting an older release merely because its sequence was a larger workflow run ID. Prior
   public descriptor bytes/digests and sequence maxima are independently checked first. Both targets had separate
   real native Linux launcher→managed JVM→Spectre GUI→disposable world→offline new-process
   restart checks with software rendering and simulated input. The runtime probe JAR is
   not included in the release.

**AppImage is withheld**, not silently counted as released: it additionally bundles many OS
libraries; their corresponding-source/license inventory and portable execution acceptance
are not complete. No Intel-macOS or Windows/Linux ARM launcher package was built in this run.
26.4.1stays deferred. Original LiquidLauncher frontend and Spectre GUI are retained.

## Source, licenses and safe publication

The dedicated `testing-prerelease.yml` workflow leaves legacy/stable/candidate publication
locks untouched. It requires fresh full local-style Python policy/source/tool and actual
frontend tests/build/audit before preparing any release. It validates the original CI runs
and exact product trees, downloads the exact pinned artifacts, checks container digests
against the reviewed installation evidence, and checks mod JARs against the reviewed native
runtime digests. No failed/skipped jobs are accepted as fresh passes.

Each release includes the complete tracked source at **its own binary source commit**,
original/adapted sources, pinned build scripts/lockfiles, source-built MCEF sources,
transformations and license notices. The launcher additionally includes all locked Rust
dependency sources (Cargo vendor, including git-source replacement configuration), original
SRI-verified npm package source tarballs with notices, pinned Tauri CLI/bundler sources and
GStreamer asset-plugin sources, plus a machine-readable dependency/license inventory.
Sources and reports are companion downloads, not installer files. OS-supplied components
are distinct from bundled code. No AppImage system-library source-completeness claim.

Before any write, all three planned release tags/releases must be absent. Every draft's
complete asset set/size is checked and every uploaded file independently downloaded and
SHA256-rehashed before the **first** publication. Publish **launcher first**, then both
exact-target mod distributions, all `prerelease=true`, `latest=false`. Independently download
and hash every public asset again. Failures leave drafts intact for inspection, never
clobber/delete assets or rewrite historical tags. Partial publication, if any, must be
reported as partial, not complete. A rerun refuses existing tags/releases rather than
silently resuming or replacing them.

GitHub content/digests and SHA256SUMS establish scoped byte integrity, **not independent
publisher authenticity, reproducible builds or signed-platform trust**.

## Installed production launcher runtime follow-up

**Scoped Linux PASS:** the unchanged public DEB ran four real production processes for
26.2/26.3 offline-profile creation, UI memory changes, normal close and new-process
restoration. Existing world fixtures remained intact and package install/removal passed.
[Exact evidence,20screenshot checkpoints and limitations](launcher/PRODUCTION-RUNTIME.md),
[run53193172676](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53193172676).
No production app/game/account acceptance is retroactively attributed to the earlier
install-only run. No assets, versions, tags or source companions were changed.

## Outstanding stable acceptance

Unsigned/unnotarized. No Smart App Control/Gatekeeper acceptance. **Do not disable OS
protections** to run a blocked package. No self-updater promotion. Real Microsoft refresh,
persistent real-account/vault capacity, authenticated proxy/native browser, installed
production launcher/game/account restart, physical GPU/input, full visual/module and world
generation parity remain unaccepted. Test in a separate instance; back up valuable worlds
and config. Do not share vault/account data. These remain open work, not passed tests.

The old candidate reports deliberately retain `NOT-A-RELEASE` and false acceptance flags:
they describe the original verification scope. The later testing authorization does not
rewrite that historical evidence or falsely certify stable1.0.

## Publication transport follow-up

Source7cc14d8/run53176724755: fresh regressions PASS, complete preparation PASS, all667
locked Rust sources and183SRI-verified npm archives inventoried, sources/notices staged.
All3release directories passed byte/source/target checks. Prior public schema2sequences
were52803497820for each target; the newly staged sequence53176724755is greater.
The publisher uploaded the19-asset launcher draft506745459, then its tag lookup returned404
because an unpublished draft can have no Git tag. No public release was made by that run.

`migration/TESTING-PRERELEASE-RECOVERY.json` authorizes finishing only that exact draft plus
the two absent target releases, using the original immutable artifact18416857084 from that
same successful preparation (archive digest pinned). `testing-prerelease-recovery.yml`
requires fresh regressions again; it rechecks the source run, artifact digest, original
request, draft numeric ID/state/source and every local/remote asset byte. It never replaces
an adopted draft asset or adopts an already public release/tag. All3drafts must verify
before the first publication, launcher first, followed by independent public rehashes.
Ordinary publication still refuses all existing releases; this is explicit ID-bound recovery,
not an automatic/clobbering resume mode. Original failed runs remain failures.

### Actions-token permission boundary

Recovery runs53177609512and53177872736both passed fresh regressions, original-artifact
validation and independent full launcher-draft download/rehash. Creation of mod drafts
using the ephemeral Actions token fails with403Resource not accessible by integration.
The existing session GitHub connection successfully created empty exact-target drafts
506752293(26.2) and506752302(26.3), with original staged notes/source and no assets.

Recovery is now explicitly **draft preparation/byte approval only, never publication**.
Only the2exact empty draft IDs may receive a first upload; any nonempty draft is refused
rather than resumed/clobbered. Existing launcher assets are never uploaded/replaced.
After all3drafts independently download/hash-verify against the original immutable stage,
CI emits a complete ID/name/size/SHA256 approval. The authorized session connection then
compares fresh API metadata against that approval and publishes launcher first. A separate
contents:read-only workflow downloads and independently hashes every final public asset
and checks exact public URLs, source commits and prerelease state. No token/credential
export, broader Actions permission or OS/signature bypass is introduced.

## Final verified result

- Published IDs: launcher506745459(19assets),26.2mod506752293(22assets),26.3mod506752302(22assets). All published, prerelease=true; explicit `--latest=false`. Source commits remain958aab1and9bb96d0, not the later policy/evidence commits.
- Full byte approval53178865135PASS:6bounded proof chunks, SHA256`aa9327e9f30ae1c6fbe17be48132563b3b23d162e38d2763d6d581e0662292ab`.
- Authorized session connection published launcher→26.2→26.3after rechecking all63asset metadata/body/source/state against approval, with checks repeated before each publication. No replacement/asset upload during publication.
- Independent **contents:read** public verification53179217083PASS:6complete proof chunks, SHA256`ea6f4ee2fa6575360f2da7bc5acd6df062295f41391327f55321acf4fe8256ba`. Every final asset independently re-downloaded/hashed; exact public URLs/source/prerelease checked. Draft/public asset inventories are identical.
- Final local552tests PASS:156migration +241tools +62policy +93actual retained UI; frontend production buildPASS, npm audit0findings. Fixtures testing failure/retry handling deliberately print mock error/warning text; these are not actual failing builds/jobs. Earlier real failed workflow attempts remain recorded as failures, not relabelled.
- Complete launcher source archive74,686,680bytes plus optional locked dependency source/license companion526,131,382bytes (667Rust dependencies,183original npm archives, pinned Tauri bundler/plugin source). These are **source downloads, not installers**. Main packages are about8–10MB.
- Mod JAR bytes match the native-tested source exactly; only previously unpublished descriptor sequence/matching build digest were repackaged. Original descriptors/reports remain downloadable. Sequence53176724755exceeds both verified prior public maxima52803497820.
- Historical releases/backups unchanged. Stable1.0, real provider/account/token-size/native-browser, installed-production launcher/game restart, physical GPU/input/full-generation/module-visual parity and trusted signing/SmartAppControl remain unaccepted. No AppImage or self-updater promotion.
