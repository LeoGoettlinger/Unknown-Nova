"""Fork provenance and active entrypoint contracts, not native UI acceptance."""
import hashlib
import json
from pathlib import Path
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[3]


class LiquidLauncherForkContracts(unittest.TestCase):
    def test_recorded_original_and_adapted_components_match_live_source(self):
        record = json.loads((ROOT / 'launcher/LIQUIDLAUNCHER-FORK.json').read_text())
        digest = lambda data: hashlib.sha256(data).hexdigest()
        self.assertEqual(digest((ROOT / record['upstream_archive']).read_bytes()), record['archive_sha256'])
        with zipfile.ZipFile(ROOT / record['upstream_archive']) as archive:
            for component in record['active_upstream_components']:
                with self.subTest(path=component['path']):
                    self.assertEqual(digest(archive.read(component['archive_path'])), component['upstream_sha256'])
                    self.assertEqual(digest((ROOT / component['path']).read_bytes()), component['adapted_sha256'])
        self.assertEqual(record['schema'], 2)
        branding = json.loads((ROOT / record['selected_logo_manifest']).read_text())
        logo = 'launcher/ui/public/nova.png'
        self.assertEqual(digest((ROOT / logo).read_bytes()), record['selected_nova_logo_sha256'])
        self.assertEqual(record['selected_nova_logo_sha256'], branding['outputs'][logo])
        self.assertNotEqual(record['historical_original_nova_logo_sha256'], record['selected_nova_logo_sha256'])
        self.assertFalse(branding['runtime_visual_acceptance'])

    def test_real_donor_entrypoint_is_used_without_old_workspace_embedding(self):
        ui = ROOT / 'launcher/ui/src'
        with zipfile.ZipFile(ROOT / 'LiquidLauncher-main.zip') as archive:
            self.assertEqual((ui / 'App.svelte').read_bytes(), archive.read('LiquidLauncher-main/ui/src/App.svelte'))
        self.assertFalse(list(ui.rglob('NovaWorkspace.svelte')))
        self.assertFalse(list(ui.rglob('workspace.css')))
        self.assertIn('MainScreen', (ui / 'lib/Window.svelte').read_text())
        main = (ui / 'lib/main/MainScreen.svelte').read_text()
        for component in ['MainHeader', 'ContentWrapper', 'LaunchArea', 'NewsArea', 'ClientLog', 'Settings']:
            self.assertIn('<' + component, main)
        self.assertFalse((ui / 'lib/main/settings/ModsSettings.svelte').exists())
        self.assertTrue((ui / 'nova/bridge.js').exists())
