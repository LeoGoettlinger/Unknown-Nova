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

## Development changes — not yet a replacement published beta

-26.3 builds and managed release descriptors pin `0.170.0+26.3`.
-26.3 client metadata accepts the bounded range `>=0.169.0 <=0.170.0`, instead of
  rejecting the known newer minor solely because of an exact build-time pin.
- The Minecraft dependency stays **exactly26.3**. Loader and Java minimums remain.
-26.2 is unchanged: API `0.155.2+26.2`, Loader0.19.3, exact Minecraft26.2.
- Build overrides may select only the explicit26.3 boundary versions169/170 or
  the single26.2 pin; no arbitrary API, unbounded future version or latest tag.
- Release packaging refuses an older exact169-only client before any network or
  output staging rather than bundling170 that the client would reject.
- CI exercises native startup/controls and the integrated world suite on both
  supported26.3 API boundaries. Actual game results remain pending until recorded.

This does not rewrite published beta artifacts. A newly built client is required
for the new dependency metadata to take effect. No new release has been requested
or published by this fix.
