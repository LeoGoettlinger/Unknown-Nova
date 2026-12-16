import importlib.util
import json
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location('targets', Path(__file__).resolve().parents[1]/'check-targets.py')
targets = importlib.util.module_from_spec(spec); spec.loader.exec_module(targets)


class TargetChecks(unittest.TestCase):
    def test_available_metadata_never_claims_nova_compatibility(self):
        def fetch(url):
            if url == targets.MOJANG: return json.dumps({'versions': [{'id': '26.2', 'type': 'release'}, {'id': '26.3', 'type': 'snapshot'}]}).encode()
            if url in (targets.API, targets.MCEF): return b'<metadata><versioning><versions><version>0.1+26.2</version><version>0.3+mc26.2.jcef1</version></versions></versioning></metadata>'
            return json.dumps([{'loader': {'stable': True, 'version': '0.19.3'}}]).encode()
        value = targets.check(fetch)
        self.assertTrue(value['targets'][0]['mojang_release_present'])
        self.assertFalse(value['targets'][1]['mojang_release_present'])
        for target in value['targets']: self.assertFalse(target['nova_compatibility_verified_by_this_probe'])
        self.assertEqual(value['targets'][1]['fabric_api_versions'], [])

    def test_unreachable_sources_are_unknown_not_absent_or_supported(self):
        def failed(url): raise TimeoutError()
        value = targets.check(failed)
        for target in value['targets']:
            self.assertIsNone(target['mojang_release_present'])
            self.assertIsNone(target['stable_fabric_loaders'])
            self.assertFalse(target['nova_compatibility_verified_by_this_probe'])
        self.assertTrue(all(s['state'] == 'unknown' for s in value['sources'].values()))
        with self.assertRaises(ValueError): targets.xml_versions(b'<!DOCTYPE x [<!ENTITY a "x">]><metadata/>')
