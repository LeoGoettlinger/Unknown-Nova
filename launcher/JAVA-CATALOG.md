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
5. **Bounded transport.** JSON4MiB, sidecar4KiB, managed artifacts128MiB (JSON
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

## Validation status

All six changes preceded the combined tests. Initial combined targeted checks:
25 builder,170 client-source and51 CI-policy tests PASS; subsequent full153-test
launcher suite found a pre-existing hardcoded-matrix/core-command expectation.
That test now verifies actual dynamic dual-target selection and the existing
full core runner instead of requiring obsolete workflow text. HTTPS redirect
coverage was then added. Final local/CI evidence is **pending**; a local live
metadata-only probe resolved all five official digest-pinned packages without
fetching a runtime archive or launching a JVM/game.

Exact scoped results will be recorded in
[`provenance/launcher-java-catalog.json`](../provenance/launcher-java-catalog.json).
Historical standalone UI/world successes are not new execution of those paths.
No physical-input/GPU/account/signing/publication/full-release acceptance.
