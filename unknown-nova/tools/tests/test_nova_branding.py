"""Source contracts only; rendered layout and production game are separate CI gates."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]/'Spectre-26.2/src/main'
JAVA = ROOT/'java/net/spectre/client'


class NovaBrandingChecks(unittest.TestCase):
    def test_primary_visible_wordmarks_use_shared_nova_identity(self):
        self.assertIn('UPPER_NAME = "UNKNOWN NOVA"', (JAVA/'ClientBrand.java').read_text())
        for name in ['gui/mainmenu/DuskEmblem.java', 'gui/LoadingScreens.java', 'gui/HudRenderer.java', 'map/HiveMapScreen.java']:
            source = (JAVA/name).read_text()
            self.assertIn('ClientBrand.UPPER_NAME', source)
            self.assertNotIn('"SPECTRE"', source)
            self.assertNotIn('"SPECTRE CLIENT"', source)
        self.assertIn('ClientBrand.WINDOW_TITLE', (JAVA/'chat/ModuleChat.java').read_text())
        self.assertIn('ClientBrand.WINDOW_TITLE', (JAVA/'gui/mainmenu/MenuAction.java').read_text())

    def test_namespaces_and_licenses_are_not_deleted_by_rebranding(self):
        for name in ['spectre.mixins.json', 'spectre.accesswidener', 'LICENSE_spectre', 'LICENSE_donut', 'LICENSE_meteor', 'LICENSE_liquidbounce']:
            self.assertTrue((ROOT/'resources'/name).is_file())
        for size in (16,32,48,64,128,256):
            header = (ROOT/f'resources/assets/spectre/icons/icon_{size}.png').read_bytes()
            self.assertEqual(header[:8], b'\x89PNG\r\n\x1a\n')
            self.assertEqual(int.from_bytes(header[16:20], 'big'), size)
            self.assertEqual(int.from_bytes(header[20:24], 'big'), size)
