> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Managed Java25: official catalog and reproducible build input

The release builder no longer depends on the Adoptium `assets/latest` API,
which returned HTTP403 before the previous launcher's descriptor could be built.
It reads the **official `adoptium/temurin25-binaries` GitHub releases API** instead.
This is the same repository already required for runtime archive URLs by the
production launcher. There is no host override, denied-request retry, credential
request, TLS downgrade, arbitrary mirror or ignored checksum.

## Six changes implemented together

1. **One release resolution.** Default: one latest stable published Temurin25
   release. `--java-release TAG` selects one exact stable tag instead. Drafts,
   prereleases, mismatched tags, non25 versions and foreign release identities
   fail closed. Every package comes from that same captured release.
2. **Exact five-platform JRE selection.** Linux x64/aarch64, Windows x64,
   macOS x64/aarch64. Exact HotSpot JRE filename, version, archive type, uploaded
   state, positive asset identity/size and canonical repository/tag URL required.
   JDKs, Alpine builds, installers and signatures cannot accidentally win selection.
   Missing/duplicate names, platforms or selected IDs fail; ordering is stable.
3. **Explicit integrity-pin provenance.** Prefer a well-formed GitHub asset
   `sha256:` digest. If the digest is absent/null, require the exact official
   `.sha256.txt` sidecar, bounded4096 bytes, matching size and optional own digest;
   accept checksum-only or exact-filename sha256sum format. A malformed present
   digest is an error, never permission to try a weaker fallback. The launcher
   still verifies the actual runtime archive against the manifest SHA-256.
4. **Frozen replay lock and build report.** Every successful bundle exports
   `java-packages.lock.json` plus `release-build.json`. The former captures release
   ID/tag, exact five package URLs, IDs, sizes, versions and pins. Explicit
   `--java-lock PATH` validates a closed bounded schema and skips **Java metadata
   requests only**. Same inputs produce byte-identical fixture bundles with a
   tag lookup or lock replay. The report binds client, descriptor and lock bytes;
   no timestamp, local path, account or machine data is included.
5. **Bounded transport.** JSON4MiB/64 nesting levels, sidecar4KiB, managed artifacts128MiB (JSON
   artifacts4MiB), request timeout120s, at most three attempts for429/selected5xx
   and transport/timeouts, delay at most5s. Denials such as401/403/404, invalid
   metadata and integrity failures are not retried. At most five redirects,
   HTTPS and no URL credentials/fragments throughout; normal HTTPS asset-CDN
   redirects remain possible. Duplicate JSON keys/nonfinite constants are rejected.
6. **Failure-cleaned staging and no-clobber publication.** Destination must not
   exist, even as an empty directory or symlink; parent must already exist.
   Work is staged in a sibling temporary directory. Publish uses exclusive
   same-filesystem hard links, descriptor last. Failure cleans staging and only
   this build's already linked file identities; foreign entries are not recursively
   deleted or overwritten. This is not crash-durable ACID or a sandbox against
   hostile concurrent parent-directory replacement. A killed process can leave
   staging/incomplete output; never treat output without the descriptor as complete.

## Commands

From the repository root, with a real default client JAR:

```sh
python3 launcher/tools/build-release.py \
  --client unknown-nova/fabric/build/26.2/libs/unknown-nova.jar \
  --target 26.2 --version 0.2.0-local.1 --sequence 1 --out /tmp/nova-bundle-new
```

Use the actual built filename. Output directory must be new. Default latest is
resolved once per invocation, not permanently pinned by this example. To review
and reuse one selection, retain the exported lock, then pass it explicitly:

```sh
python3 launcher/tools/build-release.py \
  --client path/to/default-client.jar --target 26.3 \
  --version 0.2.0-local.2 --sequence 2 --out /tmp/nova-bundle-next \
  --java-lock /tmp/nova-bundle-new/java-packages.lock.json
```

Alternatively use `--java-release 'jdk-25.0.1+8'` for an explicitly reviewed tag;
it cannot be combined with `--java-lock`. That tag is an example, not a current
update recommendation. This is **not a fully offline builder**: Fabric/Mojang
inputs still need their existing online resolution. JRE archives are downloaded
and validated by the launcher later, not by catalog resolution.

A lock is trusted/reviewed build input, **not a signature, independent
attestation or freshness guarantee**. Protect/review its pins like other release
inputs. The generated report is byte provenance, not authentication. No new
managed artifact, distribution schema or runtime trust origin is introduced:
schema2 still has exactly four managed files. Lock/report are build-only evidence,
uploaded by the disposable distribution/launcher-world CI jobs. Nothing here
publishes a release, changes client modules/profiles or authorizes a user Java home.

## Executed validation and corrections

- **155 launcher-Python tests (27 builder),170 client-source and53 CI-policy
  tests PASS**, combined after all six features.153 Node tests, UI build and
  audit (all severity counts0) also pass locally. Fixtures cover exact platforms,
  mixed/missing/duplicate/wrong-source packages, SHA-256/sidecar failures, lock
  replay byte identity on both targets, transport/retry/redirect bounds and
  publication failures/collisions/user-file retention. Symlink tests may skip
  where the OS does not grant symlink privilege; no physical-OS proof is inferred.
- Local live official metadata-only probe resolved five digest-pinned packages;
  no runtime archive or JVM was downloaded/executed by that probe.
- **[51760024041](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51760024041)
  SUCCESS**, exact `b06e73cf380eb596d9f909f38888f3df95d2a999`, all8selected jobs:
  both26.2/26.3 default builds/verifiers, actual installer/profile/offline probe
  paths and both Linux native launcher→managed Java25→production singleplayer
  worlds, followed by updated-descriptor actual restarts without an external
  network interface. Both descriptor-preparation steps now pass. Core and
  separate standalone runtime intentionally skip: no new core/screen/world
  assertion totals are invented for those skipped jobs.
- Four full `JAVA_CATALOG_RESOLVED` notices read in the distribution/launcher
  annotations: official release `jdk-25.0.5.1+2`, ID450461579, identical lock hash
  `2350e37b05b9a69678933c389f02dfa7e9638a9b5892b0ed04713a479a9b56c3`.
  Named actual production-world/offline steps read separately. No extra full-log,
  archive-content or screenshot-pixel inspection claimed.
- Separate native matrix on dependency fix `5d01849cdc938a2c99bd732f1ed54b4d15c0a187`,
  [51760798007](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51760798007):
  **SUCCESS, all4selected jobs (impact + three native platforms)**. Windows,
  macOS and Linux each pass audit/Node/Python tests, UI/native builds and their
  applicable native/debug-installer/Modrinth/version/collection smoke steps.
  Separate ui/target-feasibility jobs skip intentionally; no physical/GPU/account
  or signing/release claim. Builder/client/core/world trees are unchanged from
  the exact launcher-world run above, not assumed from a different client.

### Failed attempts remain failed attempts

First local full launcher suite exposed a stale test requiring hardcoded CI
matrix/core-command text. It now verifies actual dynamic dual-target selection
and the full core runner. No product gate was removed.

Initial CI51759233787 stopped at source tests. Bounded, escaped Python-failure
annotations in51759851163 exposed a genuine portability issue: Python3.12's
JSON parser accepted1100 levels where local3.11 raised. Production code now
checks **64** explicitly before parsing, with exact64/65 and quoted/escaped-
bracket tests. The test was not weakened. At most10 failure annotations with
12000 chars each (3000-char chunks) preserve normal unittest output/exit status;
no environment or credentials are dumped.

The broad native workflow51760024020 ended **CANCELLED** on supersession:
Linux/macOS had failed the combined UI/release-test step; Windows was cancelled.
Earlier native51759233778 ended the same way. Neither is counted green.
Local reproduction of the exact command sequence found the unchanged npm audit
gate rejecting two high findings from the DOM-test dependency chain:
[GHSA-wp8c-jm64-5g84](https://github.com/advisories/GHSA-wp8c-jm64-5g84).
Reviewed Dev-jsdom27.0.1 selects patched parse58.1.1; npm and existing Yarn locks
are updated,153 DOM/UI tests and build pass and audit reports0. Audit is not
suppressed. Dependency manifests correctly select the coupled native matrix.
No UI source or client/core/world fixture changed in that dependency fix; exact
unchanged builder/client subtree identities are recorded in the JSON proof.

Previous HTTP403 fixture runs remain historical failures, not retroactively
green. Their launcher blocker has new separate evidence above. Exact commits,
jobs, notices, failed attempts and scopes:
[`provenance/launcher-java-catalog.json`](../provenance/launcher-java-catalog.json).
No physical-input/GPU/account/signing/publication/full-release acceptance.
