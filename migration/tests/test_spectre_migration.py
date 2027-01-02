"""Source/backup/layout invariants only. Not Fabric, native Tauri, account or game acceptance."""
import hashlib
import importlib.util
import json
from pathlib import Path
import re
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[2]

def digest(data):
    return hashlib.sha256(data).hexdigest()


class SpectreMigrationContracts(unittest.TestCase):
    def test_every_verified_backup_file_is_still_present_and_unmodified(self):
        backup = ROOT / 'backups/pre-spectre-9ecfb14'
        record = json.loads((backup / 'BACKUP.json').read_text())
        self.assertGreater(len(record['files']), 500)
        self.assertTrue(any(p.startswith('unknown-nova/core/src/') for p in record['files']))
        self.assertTrue(any(p.startswith('unknown-nova/fabric/src/') for p in record['files']))
        for path, expected in record['files'].items():
            with self.subTest(path=path):
                self.assertEqual(digest((backup / path).read_bytes()), expected)

    def test_all_five_active_archives_match_the_upload_record(self):
        record = json.loads((ROOT / 'migration/SOURCE-IMPORT.json').read_text())
        self.assertEqual(record['requested_targets'], ['26.2', '26.3', '26.4.1'])
        self.assertEqual(len(record['archives']), 5)
        for name, value in record['archives'].items():
            with self.subTest(name=name):
                self.assertEqual(digest((ROOT / name).read_bytes()), value['sha256'])
                with zipfile.ZipFile(ROOT / name) as archive:
                    self.assertEqual(len(archive.infolist()), value['entries'])
        self.assertFalse(record['acceptance']['game_runtime'])
        self.assertFalse(record['acceptance']['new_module_merge_batch'])
        self.assertFalse(record['acceptance']['release_authorized'])

    def test_actual_spectre_tree_is_installed_not_an_embedded_old_nova_mod(self):
        record = json.loads((ROOT / 'migration/SOURCE-IMPORT.json').read_text())
        overrides = set(record['spectre_modified_upstream_files'])
        seen = set()
        with zipfile.ZipFile(ROOT / 'Spectre-main.zip') as archive:
            for entry in archive.infolist():
                if entry.is_dir():
                    continue
                relative = entry.filename.split('/', 1)[1]
                installed = ROOT / 'unknown-nova' / relative
                self.assertTrue(installed.is_file(), relative)
                if relative in overrides:
                    seen.add(relative)
                    self.assertEqual(digest(installed.read_bytes()), record['spectre_adapted_sha256'][relative])
                    continue
                with self.subTest(path=relative):
                    self.assertEqual(installed.read_bytes(), archive.read(entry))
        self.assertEqual(seen, overrides)
        for rejected in ['core', 'fabric']:
            self.assertFalse((ROOT / 'unknown-nova' / rejected).exists())
        self.assertIn("include 'Spectre-26.2'", (ROOT / 'unknown-nova/settings.gradle').read_text())

    def test_spectre_gui_layout_is_preserved_with_enumerated_brand_and_evidence_text_exceptions(self):
        count = 0
        with zipfile.ZipFile(ROOT / 'Spectre-main.zip') as archive:
            for name in archive.namelist():
                if not name.endswith('.java') or not any('/net/spectre/client/'+folder+'/' in name for folder in ['gui','imgui']):
                    continue
                installed = ROOT / 'unknown-nova' / name.split('/', 1)[1]
                expected = archive.read(name).decode()
                expected = expected.replace('FabricLoader.getInstance().getConfigDir().resolve("spectre")', 'net.spectre.client.security.NovaPaths.config()')
                expected = expected.replace('FabricLoader.getInstance().getConfigDir().resolve("spectre/builder/jobs")', 'net.spectre.client.security.NovaPaths.config("builder/jobs")')
                expected = expected.replace('FabricLoader.getInstance().getGameDir().resolve("spectre/schematics")', 'net.spectre.client.security.NovaPaths.game("schematics")')
                expected = re.sub(r'net.spectre.client.security.NovaPaths.config\(\).resolve\("([^\"]+)"\)', r'net.spectre.client.security.NovaPaths.config("\1")', expected)
                expected = expected.replace('"spectre/schematics | .litematic / .schem"', '"unknown-nova/schematics | .litematic / .schem"')
                if name.endswith('/ConnectionsPanel.java'):
                    expected = expected.replace('this.message(added == 0 ? "Not added: already saved, or not host:port" : null, added == 0);', 'this.message(added == 0 ? "Not added: already saved, or not host:port" : net.spectre.client.security.PrivacyPolicy.PROXY_NOTICE, added == 0);')
                    expected = expected.replace('         this.statusRight(this.proxyMessage, this.proxyError, lx, fx + fw, y, a);\n      }', '         this.statusRight(this.proxyMessage, this.proxyError, lx, fx + fw, y, a);\n      } else {\n         this.statusRight(net.spectre.client.security.PrivacyPolicy.PROXY_NOTICE, false, lx, fx + fw, y, a);\n      }')
                expected = expected.replace('net.spectre.client.security.PrivacyPolicy.PROXY_NOTICE', 'Proxies.get().storageStatus()')
                brand = json.loads((ROOT/'migration/NOVA-BRANDING.json').read_text())
                expected = re.sub(r'"(?:[^"\\]|\\.)*"', lambda m: brand['literal_replacements'].get(m[0],m[0]), expected)
                for before,after in brand['resource_replacements'].items():
                    expected = expected.replace(before,after)
                for before,after in brand['color_replacements'].get(name.rsplit('/',1)[1],{}).items():
                    expected = expected.replace(before,after)
                for rule in brand.get('source_replacements', {}).get(name.rsplit('/',1)[1], []):
                    self.assertEqual(expected.count(rule['before']), 1, name)
                    expected = expected.replace(rule['before'], rule['after'], 1)
                ui = json.loads((ROOT/'migration/DONUT-UI.json').read_text())
                for rule in ui['source_replacements'].get(name.rsplit('/',1)[1], []):
                    self.assertEqual(expected.count(rule['before']), 1, name)
                    expected = expected.replace(rule['before'], rule['after'], 1)
                self.assertEqual(installed.read_bytes(), expected.encode(), name)
                count += 1
        self.assertGreater(count, 70)

    def test_mod_brand_assets_derive_from_selected_logo_and_keep_upstream_authorship(self):
        import struct
        base=ROOT/'unknown-nova/Spectre-26.2'
        assets=base/'src/main/resources/assets/unknownnova'
        artwork=json.loads((ROOT/'branding/ASSETS.json').read_text())
        self.assertEqual(digest((ROOT/artwork['master']).read_bytes()), artwork['master_sha256'])
        for path, expected in artwork['outputs'].items():
            self.assertEqual(digest((ROOT/path).read_bytes()), expected, path)
        for size in [16,32,48,64,128,256]:
            image=(assets/'icons'/f'icon_{size}.png').read_bytes()
            self.assertEqual(image[:8],b'\x89PNG\r\n\x1a\n')
            self.assertEqual(struct.unpack('>II',image[16:24]),(size,size))
        metadata=json.loads((base/'src/main/resources/fabric.mod.json').read_text())
        self.assertEqual(metadata['name'],'Unknown Nova')
        self.assertEqual(metadata['id'],'spectre')
        self.assertEqual(metadata['authors'],['cody-raves'])
        self.assertEqual(metadata['license'],'GPL-3.0-only')
        self.assertEqual(metadata['icon'],'assets/unknownnova/icons/icon_128.png')
        theme=(base/'src/main/java/net/spectre/client/config/ThemeStore.java').read_text()
        self.assertIn('new ColorSetting("Accent", 0xFFA478F2)',theme)

    def test_nova_archive_name_reaches_staging_and_static_packaging_checks(self):
        base=ROOT/'unknown-nova'
        self.assertIn("archivesName = 'unknown-nova'",(base/'Spectre-26.2/build.gradle').read_text())
        staging=(base/'build.ps1').read_text()
        self.assertIn("-Filter 'unknown-nova-*.jar'",staging)
        self.assertIn("'MCEF-26.2\\build.gradle'",staging)
        self.assertIn("'ports\\mcef-candidate.gradle'",staging)
        self.assertIn('Unsafe MCEF staging path.',staging)
        self.assertIn('MCEF source staging failed:',staging)
        self.assertIn('dist/unknown-nova-',(base/'tools/verify-release.py').read_text())

    def test_target_selector_never_relabels_or_silently_falls_back(self):
        spec = importlib.util.spec_from_file_location('nova_build_target', ROOT / 'unknown-nova/tools/build-target.py')
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        self.assertEqual(module.project_for('26.2'), 'Spectre-26.2')
        for target in ['26.3','26.4.1','../26.2','1.21.11','']:
            with self.subTest(target=target), self.assertRaises(ValueError):
                module.project_for(target)
        config = json.loads((ROOT / 'unknown-nova/nova-targets.json').read_text())
        self.assertFalse(config['release_accepted'])
        self.assertEqual(set(config['targets']), {'26.2','26.3','26.4.1'})

    def test_new_launcher_components_and_actual_styles_come_from_080(self):
        record = json.loads((ROOT / 'launcher/LIQUIDLAUNCHER-FORK.json').read_text())
        self.assertEqual(record['upstream_ui_version'], '0.8.0')
        with zipfile.ZipFile(ROOT / record['upstream_archive']) as archive:
            for component in record['active_upstream_components']:
                original = archive.read(component['archive_path'])
                actual = (ROOT / component['path']).read_bytes()
                with self.subTest(path=component['path']):
                    self.assertEqual(digest(original), component['upstream_sha256'])
                    self.assertEqual(digest(actual), component['adapted_sha256'])
                    # Only the fixed Nova brand-color mapping and trailing whitespace may differ.
                    if component['path'].endswith('.svelte'):
                        styles = lambda data: ['\n'.join(line.rstrip() for line in part.strip().splitlines()) for part in re.findall(r'<style[^>]*>(.*?)</style>', data.decode(), re.S)]
                        branded = original.decode()
                        for before, after in {'#4677FF':'#A478F2','#4677ff':'#a478f2','#3E69E2':'#8A5BD1','#4860a7':'#73539c','70, 119, 255':'164, 120, 242'}.items():
                            branded = branded.replace(before, after)
                        self.assertEqual(styles(branded.encode()), styles(actual))
        self.assertFalse(list((ROOT / 'launcher/ui/src').rglob('NovaWorkspace.svelte')))
        self.assertFalse(list((ROOT / 'launcher/ui/src').rglob('ModsSettings.svelte')))
        self.assertIn("from './bridge.js'", (ROOT / 'launcher/ui/src/nova/core.js').read_text())
        self.assertEqual(digest((ROOT / 'launcher/ui/public/nova.png').read_bytes()), record['selected_nova_logo_sha256'])

    def test_launcher_has_no_remote_log_upload_or_html_changelog(self):
        log = (ROOT / 'launcher/ui/src/lib/main/log/ClientLog.svelte').read_text()
        self.assertNotIn('fetch(', log)
        self.assertNotIn('logs.liquidbounce.net', log)
        launch = (ROOT / 'launcher/ui/src/lib/main/LaunchArea.svelte').read_text()
        self.assertNotIn('{@html', launch)
        account = (ROOT / 'launcher/ui/src/lib/main/Account.svelte').read_text()
        self.assertNotIn('avatar.liquidbounce.net', account)

    def test_publication_is_explicitly_blocked_while_acceptance_is_pending(self):
        gates=json.loads((ROOT/'migration/RELEASE-GATES.json').read_text())
        self.assertTrue(gates['user_requested_release'])
        self.assertFalse(gates['publish_ready'])
        self.assertEqual(gates['required_targets'],['26.2','26.3'])
        self.assertEqual(gates['deferred_targets'],['26.4.1'])
        self.assertTrue(gates['user_requested_launcher_release'])
        beta = (ROOT / '.github/workflows/preview-release.yml').read_text()
        self.assertIn('Spectre migration publication lock', beta)
        self.assertLess(beta.index('Spectre migration publication lock'), beta.index('beta_release.py preflight'))
        signing = (ROOT / '.github/workflows/windows-signing.yml').read_text()
        self.assertLess(signing.index('Block unaccepted Spectre migration'), signing.index('Validate trusted publisher identity'))
        for name in ['client-release.yml','launcher-release.yml']:
            self.assertIn('exit 1', (ROOT / '.github/workflows' / name).read_text())
