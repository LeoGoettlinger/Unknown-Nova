"""Read-only production packaging checks. This is not a malware scanner."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
FROZEN_DICTIONARY_SHA256 = "e7cbdd41e8bb1cdf3cc23389f7aa7af0baa0dfe4f50172520b6c3f49041a0ef0"


def main():
    if not __debug__:
        raise RuntimeError("Packaging checks must not run with Python -O")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--observed-date", required=True, help="Report date, YYYY-MM-DD")
    parser.add_argument("--artifact-dir", type=Path, default=ROOT / "Spectre-26.2/build/libs")
    parser.add_argument("--report-dir", type=Path, default=ROOT / "dist")
    args = parser.parse_args()
    assert re.fullmatch(r"\d{4}-\d{2}-\d{2}", args.observed_date)
    version = re.search(r"version = '([^']+)'", (ROOT / "Spectre-26.2/build.gradle").read_text())[1]
    artifacts = [args.artifact_dir / f"unknown-nova-{version}.jar", args.artifact_dir / f"unknown-nova-{version}-sources.jar"]
    checks = []

    with zipfile.ZipFile(artifacts[0]) as jar:
        names = jar.namelist()
        metadata = json.loads(jar.read("fabric.mod.json"))
        assert metadata["version"] == version
        assert metadata["authors"] == ["SampleCraft"]
        assert metadata["id"] == "unknown-nova"
        assert metadata["environment"] == "client"
        assert set(metadata["entrypoints"]) == {"client"}
        assert metadata["breaks"]["spectre"] == "*"
        assert metadata["depends"]["minecraft"] == "~26.2"
        assert metadata["entrypoints"]["client"] == ["net.spectre.client.SpectreClientMod"]
        checks.append("PASS: expected version, project author, and production-only client entrypoint")
        assert not any(any(part in n for part in ["/discord/", "/webhook/", "DiscordPresenceModule", "CommunityPopup"]) for n in names)
        checks.append("PASS: invite popup, Presence module, IPC connector, and webhook classes absent")
        assert not any(any(part in n for part in ["/client/offline/", "SmokeClient", "OfflineSmokeClient", "SmokeBrandingCapture", "SmokeBuilderCamera", "ShowcaseCapture", "DemoClient", "/fixtures/", "/gui/progress/ProgressChecks.class", "/gui/progress/ProgressSnapshotChecks.class", "/gui/progress/ProgressDragChecks.class", "/gui/workspace/MascotChecks", "/module/impl/render/TimeChangerChecks", "/module/impl/render/PrecipitationChecks", "/module/impl/render/FullbrightChecks", "/module/impl/render/ZoomScrollChecks"]) for n in names)
        checks.append("PASS: opt-in smoke/demo initializers, capture mixins, and fixtures absent")
        for name in names:
            if name.endswith(".class"):
                content = jar.read(name).lower()
                assert b"discord.gg/" not in content and b"discordapp.com/api/webhooks/" not in content, name
        checks.append("PASS: no hardcoded Discord invite URL in top-level compiled classes")
        for module in ["PlayerDetectionModule", "SpawnerProtectModule"]:
            content = jar.read(f"net/spectre/client/module/impl/misc/{module}.class")
            assert b"Webhook" not in content and b"webhook" not in content and b"discord" not in content
        checks.append("PASS: detection/protection classes have no webhook references")
        provider = jar.read("net/spectre/client/module/BuiltinModuleProvider.class")
        assert b"DiscordPresenceModule" not in provider
        assert b"ProgressHudModule" in provider
        assert all(name in names for name in [
            "net/spectre/client/module/impl/client/ProgressHudModule.class",
            "net/spectre/client/gui/progress/ProgressCountdown.class",
            "net/spectre/client/gui/progress/ProgressHudLayout.class",
            "net/spectre/client/gui/progress/ProgressHudDrag.class",
            "net/spectre/client/gui/ProgressHudEditorScreen.class",
            "net/spectre/client/gui/progress/ProgressSnapshotStore.class",
        ])
        checks.append("PASS: registered Progress HUD and independent countdown/layout helpers packaged")
        assert "net/spectre/client/module/impl/render/PrecipitationPolicy.class" in names
        assert "net/spectre/client/module/impl/render/FullbrightPolicy.class" in names
        assert "net/spectre/client/module/impl/render/ZoomScrollPolicy.class" in names
        assert "net/spectre/client/module/impl/render/ZoomModule.class" in names
        assert "com/example/client/mixin/MixinMouseHandler.class" in names
        assert "com/example/client/mixin/MixinCustomFovGameRenderer.class" in names
        assert "net/spectre/client/module/impl/render/FullbrightModule.class" in names
        assert "com/example/client/mixin/MixinLightTexture.class" in names
        assert "com/example/client/mixin/MixinNoRenderWeather.class" in names
        assert "net/spectre/client/module/impl/render/TimeChangerPolicy.class" in names
        assert "net/spectre/client/module/impl/render/TimeChangerModule.class" in names
        assert "com/example/client/mixin/MixinTimeChangerClientLevel.class" in names
        checks.append("PASS: shared Time Changer module, projection policy and existing clock mixin packaged")
        session = jar.read("net/spectre/client/account/GameSession.class")
        assert b"getAccessToken" in session and b"createFriendsService" in session
        checks.append("PASS: account-switcher token/friends-service symbols remain inspectable")
        assert all(name in names for name in ["LICENSE_spectre", "GONUTS-LICENSE.txt", "LICENSE_meteor", "LICENSE_liquidbounce", "LICENSE_donut"])
        checks.append("PASS: Spectre, GoNuts, Meteor, LiquidBounce and Donut license notices retained")

        # Inspect the actual embedded artifact, not an assumption from upstream master.
        mcef_jars = []
        for entry in metadata.get("jars", []):
            payload = jar.read(entry["file"])
            with zipfile.ZipFile(io.BytesIO(payload)) as nested:
                if "fabric.mod.json" not in nested.namelist():
                    continue
                dependency = json.loads(nested.read("fabric.mod.json"))
                if dependency.get("id") != "mcef-modern":
                    continue
                mcef_jars.append(entry["file"])
                assert dependency["version"] == "0.3.3+mc26.2.jcef146.0.10"
                assert dependency["entrypoints"] == {"client": ["net.dimaskama.mcef.impl.MCEFModern"]}
                initializer = nested.read("net/dimaskama/mcef/impl/MCEFModern.class")
                assert b"CefAppBuilder" not in initializer
                assert b"getInitialization" in initializer
                checks.append(f"PASS: pinned embedded MCEF metadata has no preLaunch entrypoint; SHA-256 {hashlib.sha256(payload).hexdigest()}")
        assert len(mcef_jars) == 1, "Expected exactly one pinned embedded MCEF mod"

    catalog = json.loads((ROOT / "docs/modules.json").read_text(encoding="utf-8"))
    assert catalog["version"] == version
    assert len(catalog["modules"]) == 120
    assert sum(m["id"] == "progress-hud" for m in catalog["modules"]) == 1
    assert not any(m["id"] == "discord-presence" for m in catalog["modules"])
    assert not any("webhook" in s["label"].lower() or "discord" in s["label"].lower() for m in catalog["modules"] for s in m["settings"])
    checks.append("PASS: generated reference has 120 modules and no removed controls")

    source = (ROOT / "Spectre-26.2/src/main/java/net/spectre/client/config/ShareDictionary.java").read_text(encoding="utf-8")
    def strings(name):
        block = re.search(name + r" = new String\[\]\{(.*?)\n   \};", source, re.S)[1]
        return [json.loads(x) for x in re.findall(r'"(?:\\.|[^"\\])*"', block)]
    dictionary = ("".join('"' + v + '":{' for v in strings("MODULES"))
                  + "".join('"' + v + '":' for v in strings("SETTINGS"))
                  + "".join(strings("FRAMES"))).encode("utf-8")
    assert hashlib.sha256(dictionary).hexdigest() == FROZEN_DICTIONARY_SHA256
    checks.append("PASS: existing shared-profile compression dictionary is unchanged")

    digests = []
    for artifact in artifacts:
        digests.append(f"{hashlib.sha256(artifact.read_bytes()).hexdigest()}  {artifact.name}")
    report = [f"Unknown Nova {version} development packaging verification", f"Observed: {args.observed_date}", "", *checks, "", "SHA-256", *digests, "",
              "Scope: automated static packaging and metadata checks only.",
              "No authenticated runtime traffic capture or third-party/native-code audit.",
              "These checks prove neither in-game functionality, offline startup nor that software is malware-free.",
              "See SECURITY-REPORT.md for behavior, source-review findings, and known local-storage weaknesses.", ""]
    args.report_dir.mkdir(parents=True, exist_ok=True)
    (args.report_dir / "RELEASE-VERIFICATION.txt").write_text("\n".join(report), encoding="utf-8")
    (args.report_dir / "SHA256SUMS.txt").write_text("\n".join(digests) + "\n", encoding="utf-8")
    print("\n".join(report))


if __name__ == "__main__":
    main()
