> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](BETA-RELEASE.md).
> Development changes below do not replace immutable published beta binaries.

# Fabric API mismatch: 26.3 beta and development fix

## If Fabric currently refuses to start

The existing published `0.2.0-beta.1+mc26.3` jar requires exactly
**Fabric API `0.169.0+26.3`**. An installed `0.170.0+26.3` does not satisfy that
old exact metadata requirement. This is not an account, Java or graphics error.

For that published beta:

1. Close Minecraft and open the **mods folder for the failing instance**.
2. Remove/disable every other Fabric API aggregate jar in that instance, including
   duplicate copies of `0.170.0+26.3`.
3. Install **one** official Fabric API `0.169.0+26.3` jar.
4. Keep the26.3 client on Minecraft26.3, Fabric Loader0.20.1 or later and Java25.

Do not keep two aggregate Fabric API jars. Do not change the jar's metadata or
ignore dependency validation. If using Nova's managed launcher, prefer its pinned
managed install/repair rather than copying extra API jars into that instance.

## Development changes — not a replacement published beta

For **Minecraft26.3 only**, client metadata now accepts the bounded range
`>=0.164.0 <=0.170.0`. The managed build/install default remains
`0.170.0+26.3`. Exact Minecraft26.3, Loader0.20.1+ and Java25 remain required.

Explicit build/test selections cover the published26.3 releases found upstream:

- `0.164.0+26.3`
- `0.165.0+26.3`, `0.165.2+26.3`
- `0.166.0+26.3`, `0.166.2+26.3`
- `0.167.0+26.3`, `0.168.0+26.3`
- `0.169.0+26.3`, `0.169.4+26.3`
- `0.170.0+26.3`

Default170 uses the ordinary native/world job; the other nine releases each have
an isolated parallel `api-compatibility` job with real native-screen startup and,
when affected, the integrated-world suite. Success/failure markers and logs are
required. Expanding a metadata predicate is **not** itself a compatibility result.

### Evidence boundary

- Previous revision `334727e`, run
  [52843820205](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52843820205):
  both target builds, native/runtime suites and native-launcher world jobs passed.
  This validates the earlier169/170 scope and the corrected target-specific fog
  hooks, **not the new164–168/169.4 tests or new GUI/launcher**.
- New164..170 matrix and the rebuilt GUI/launcher: hosted acceptance pending.
- Local source/release metadata tests are not game acceptance.

### Minecraft targets cannot be mixed

Upstream164 exists for26.3/26.4, not26.2. A jar such as
`0.170.1+26.4.1` is for a different Minecraft target and is **not** promised on
26.3.26.2 remains pinned to `0.155.2+26.2` and its own client/Loader target. There
is no claim to accept arbitrary future API releases or every cross-Minecraft jar.

The release builder accepts the new bounded predicate with its pinned managed
API, but still rejects an older169-only client before network or staging. This
does not rewrite the already published beta. No new release has been requested
or published by this development change.
