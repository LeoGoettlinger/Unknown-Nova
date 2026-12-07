"""Guard target isolation; these contracts do not prove 26.3 runtime compatibility."""
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]


class VersionTargetContracts(unittest.TestCase):
    def test_experiment_never_widens_default_mod_metadata(self):
        base = ROOT/'unknown-nova/Spectre-26.2'
        metadata = json.loads((base/'src/main/resources/fabric.mod.json').read_text())
        self.assertEqual(metadata['depends']['minecraft'], '~26.2')
        source = (base/'build.gradle').read_text()
        self.assertIn("getOrElse('26.2')", source)
        self.assertIn("layout.projectDirectory.dir('build-26.3')", source)
        self.assertIn("json.depends.minecraft = '~26.3'", source)
        self.assertIn("minecraft 'com.mojang:minecraft:26.2'", source)
        self.assertIn("minecraft 'com.mojang:minecraft:26.3'", source)

    def test_target_toolchain_and_workflow_track_settings_changes(self):
        source = (ROOT/'unknown-nova/settings.gradle').read_text()
        self.assertIn("gradleProperty('novaTarget').orNull == '26.3'", source)
        self.assertIn("useVersion('1.19.7')", source)
        workflow = (ROOT/'.github/workflows/compatibility-26.3.yml').read_text()
        self.assertIn('unknown-nova/settings.gradle', workflow)
        self.assertIn('-PnovaTarget=26.3', workflow)
        self.assertIn("gradle-version: '9.8.0'", workflow)
        self.assertNotIn('continue-on-error: true', workflow)
