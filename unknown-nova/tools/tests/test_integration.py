"""Source-contract checks, NOT a substitute for compilation or in-game tests."""
import importlib.util
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[3]
PROJECT = ROOT / "unknown-nova"
MODULE = PROJECT / "Spectre-26.2"
JAVA = MODULE / "src/main/java"
RES = MODULE / "src/main/resources"
spec = importlib.util.spec_from_file_location("inventory", PROJECT / "tools/inventory.py")
inventory = importlib.util.module_from_spec(spec)
spec.loader.exec_module(inventory)


class IntegrationContracts(unittest.TestCase):
    def test_metadata_matches_target(self):
        data = json.loads((RES / "fabric.mod.json").read_text(encoding="utf-8"))
        self.assertEqual(data["id"], "unknown-nova")
        self.assertEqual(data["environment"], "client")
        self.assertEqual(set(data["entrypoints"]), {"client"})
        self.assertEqual(data["depends"]["minecraft"], "~26.2")
        self.assertEqual(data["depends"]["java"], ">=25")
        self.assertEqual(data["depends"]["fabricloader"], ">=0.19.3")
        self.assertEqual(data["depends"]["fabric-api"], ">=0.155.2+26.2")
        self.assertEqual(data["breaks"]["spectre"], "*")
        self.assertNotIn("server", data["entrypoints"])
        version = re.search(r"version = '([^']+)'", (MODULE / "build.gradle").read_text(encoding="utf-8"))[1]
        self.assertEqual(version, data["version"])
        self.assertIn("archivesName = 'unknown-nova'", (MODULE / "build.gradle").read_text(encoding="utf-8"))

    def test_entrypoint_resources_and_mixins_exist(self):
        data = json.loads((RES / "fabric.mod.json").read_text(encoding="utf-8"))
        for entry in data["entrypoints"]["client"]:
            self.assertTrue((JAVA / (entry.replace(".", "/") + ".java")).is_file(), entry)
        self.assertTrue((RES / data["icon"]).is_file())
        self.assertTrue((RES / data["accessWidener"]).is_file())
        for declaration in data["mixins"]:
            name = declaration if isinstance(declaration, str) else declaration["config"]
            config = json.loads((RES / name).read_text(encoding="utf-8"))
            for cls in config.get("client", []) + config.get("mixins", []):
                path = JAVA / ((config["package"] + "." + cls).replace(".", "/") + ".java")
                self.assertTrue(path.is_file(), str(path))

    def test_legacy_config_writes_are_centralized_away(self):
        for path in JAVA.rglob("*.java"):
            source = path.read_text(encoding="utf-8")
            self.assertNotRegex(source, r'getConfigDir\(\)\.resolve\("spectre(?:/|"|\\\\)')
            self.assertNotIn('getGameDir().resolve("spectre/schematics")', source)
        paths = (JAVA / "net/spectre/client/config/NovaPaths.java").read_text(encoding="utf-8")
        self.assertIn('MOD_ID = "unknown-nova"', paths)
        self.assertNotIn("createDirectories", paths)  # No implicit migration or writes.

    def test_online_lyrics_are_opt_in_in_both_layers(self):
        module = (JAVA / "net/spectre/client/module/impl/client/SpotifyHudModule.java").read_text(encoding="utf-8")
        service = (JAVA / "net/spectre/client/util/spotify/LyricsService.java").read_text(encoding="utf-8")
        self.assertIn('new BooleanSetting("Lyrics Online", false)', module)
        self.assertIn('private volatile boolean online = false;', service)

    def test_no_foreign_clients_are_compiled_or_declared_as_dependencies(self):
        build = (MODULE / "build.gradle").read_text(encoding="utf-8")
        for fragment in ("upstream/", "meteor-client:", "liquidbounce:", "donut-client:"):
            self.assertNotIn(fragment, build)
        for path in JAVA.rglob("*.java"):
            self.assertNotRegex(path.read_text(encoding="utf-8"), r"(?m)^import (?:meteordevelopment|net\.ccbluex|dev\.donut)\.", str(path))

    def test_active_module_ids_and_default_keys_are_unique(self):
        data = json.loads((PROJECT / "docs/modules.json").read_text(encoding="utf-8"))
        self.assertEqual(len(data["modules"]), 120)
        self.assertEqual(len({m["id"] for m in data["modules"]}), len(data["modules"]))
        self.assertEqual(len({m["name"] for m in data["modules"]}), len(data["modules"]))
        keys = [m["key"] for m in data["modules"] if m["key"] is not None]
        self.assertEqual(len(keys), len(set(keys)))
        self.assertNotIn("Right Shift", keys)  # Reserved for the GUI.
        for module in data["modules"]:
            self.assertTrue((PROJECT / module["source"]).is_file())

    def test_liquidbounce_mode_is_in_one_existing_module(self):
        data = json.loads((PROJECT / "docs/modules.json").read_text(encoding="utf-8"))
        air = [m for m in data["modules"] if m["id"] == "air-jump"]
        self.assertEqual(len(air), 1)
        mode = next(s for s in air[0]["settings"] if s["label"] == "Mode")
        self.assertEqual(mode["default"], "Free")
        self.assertEqual(mode["options"], ["Free", "Double Jump"])
        self.assertTrue((RES / "LICENSE_liquidbounce").is_file())
        self.assertEqual((RES / "LICENSE_liquidbounce").read_bytes(),
                         (ROOT / "upstream/LiquidBounce-7be2a92c2c79b4ce33b9d1dc87e9049940bdf335/LICENSE").read_bytes())

    def test_keybind_translation_and_registered_category_match(self):
        language = json.loads((RES / "assets/spectre/lang/en_us.json").read_text(encoding="utf-8"))
        self.assertEqual(language["key.unknown-nova.open_gui"], "Open Unknown Nova")
        self.assertEqual(language["key.category.unknown-nova.controls"], "Unknown Nova")
        entry = (JAVA / "net/spectre/client/SpectreClientMod.java").read_text(encoding="utf-8")
        self.assertIn('"unknown-nova", "controls"', entry)
        self.assertIn('"key.unknown-nova.open_gui"', entry)

    def test_inventory_is_current_and_no_support_class_claimed_as_port(self):
        outputs = inventory.build()
        for path, generated in outputs.items():
            self.assertEqual(path.read_text(encoding="utf-8"), generated, str(path))
        data = json.loads(outputs[inventory.OUT / "inventory.json"])
        module_registry = next(u for u in data["units"] if u["project"] == "unknown-nova" and u["class"] == "ModuleRegistry")
        self.assertEqual(module_registry["kind"], "support")
        lb = next(u for u in data["units"] if u["project"] == "liquidbounce" and u["class"] == "ModuleAirJump")
        self.assertEqual(lb["port_status"], "partial-port-unverified")
        self.assertEqual(lb["candidate_equivalent"], "air-jump")
        # Bounded client scenarios are documented separately, never upgraded to
        # a blanket game/platform certification in this syntactic inventory.
        self.assertTrue(all(u["test_status"] in {"not-game-tested", "see-VALIDATION.md"} for u in data["units"]))
        pointed = [u for u in data["units"] if u["test_status"] == "see-VALIDATION.md"]
        self.assertEqual({u["registered_id"] for u in pointed}, {"air-jump", "anti-afk", "fast-climb", "speed", "anti-void", "auto-respawn", "progress-hud", "fullbright", "zoom"})
        self.assertTrue(all(u["project"] == "unknown-nova" and u["kind"] == "module" for u in pointed))
        base_modules = [u for u in data["units"] if u.get("registered_id")]
        self.assertEqual(len(base_modules), 120)


if __name__ == "__main__":
    unittest.main()
