import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location('updater', Path(__file__).resolve().parents[1] / 'build-updater.py')
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)


class UpdaterBuilderChecks(unittest.TestCase):
    def test_only_existing_signed_bundles_and_own_release(self):
        with tempfile.TemporaryDirectory() as d:
            bundle = Path(d) / 'Unknown Nova.AppImage'; bundle.write_bytes(b'bundle')
            Path(str(bundle) + '.sig').write_text('test-signature')
            out = Path(d) / 'latest.json'
            updater.build('0.1.0', [f'linux-x86_64={bundle}'], out)
            data = json.loads(out.read_text())
            self.assertEqual(data['version'], '0.1.0')
            self.assertEqual(data['platforms']['linux-x86_64']['signature'], 'test-signature')
            self.assertEqual(data['platforms']['linux-x86_64']['url'], 'https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/launcher-v0.1.0/Unknown%20Nova.AppImage')
            with self.assertRaises(ValueError): updater.build('0.1.0', [f'linux-x86_64={bundle}'], out)
            self.assertEqual(json.loads(out.read_text()), data)

    def test_reject_invalid_version_platform_signature_and_missing_bundle(self):
        with tempfile.TemporaryDirectory() as d:
            bundle = Path(d) / 'Nova.AppImage'; bundle.write_bytes(b'bundle')
            out = Path(d) / 'latest.json'
            with self.assertRaises(ValueError): updater.build('../x', [], out)
            with self.assertRaises(ValueError): updater.build('0.1.0', [], out)
            with self.assertRaises(ValueError): updater.build('0.1.0', [f'unknown={bundle}'], out)
            with self.assertRaises(FileNotFoundError): updater.build('0.1.0', [f'linux-x86_64={bundle}'], out)
            sig = Path(str(bundle) + '.sig'); sig.write_text('')
            with self.assertRaises(ValueError): updater.build('0.1.0', [f'linux-x86_64={bundle}'], out)
            sig.write_text('test-signature')
            with self.assertRaises(ValueError): updater.build('0.1.0', [f'linux-x86_64={bundle}', f'linux-x86_64={bundle}'], out)
            self.assertFalse(out.exists())
