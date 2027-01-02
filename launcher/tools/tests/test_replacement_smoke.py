import copy
import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('replacement_smoke', Path(__file__).resolve().parents[1]/'replacement-smoke.py')
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


class ReplacementDriverContracts(unittest.TestCase):
    def test_synthetic_seed_never_reuses_existing_root_and_has_no_game_or_download(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()/'fixture'
            artifacts, original = smoke.seed(data)
            self.assertEqual(len(artifacts), 7)
            self.assertEqual([m['file'] for m in original['mods']], ['Other.jar', 'Old.jar'])
            self.assertEqual((data/'replacement-smoke-owned.txt').read_bytes(), smoke.OWNER)
            self.assertFalse((data/'releases').exists())
            for artifact in artifacts.values():
                raw = (data/'custom-mods/26.2'/artifact['file']).read_bytes()
                self.assertEqual(hashlib.sha256(raw).hexdigest(), artifact['sha256'])
            with self.assertRaises(FileExistsError): smoke.seed(data)

    def result(self, phase, data, artifacts, original):
        switched = dict(original, mods=[artifacts['Other.jar'], artifacts['New.jar']])
        before, after = (original, switched) if phase == 'replacement-forward' else (switched, original) if phase == 'replacement-rollback' else (original, original)
        (data/'active-modpack.json').write_text(json.dumps(after))
        backup = None
        if phase != 'replacement-restore':
            raw = json.dumps(before, separators=(',', ':')).encode(); backup = hashlib.sha256(raw).hexdigest()
            (data/'modpacks').mkdir(exist_ok=True); (data/'modpacks'/f'{backup}.json').write_bytes(raw)
        return {'phase': phase, 'fixture_only': True, 'replacement_checked': True, 'network_used': False, 'mod_executed': False,
                'status': {'data_path': str(data), 'account': None, 'installed': None, 'settings': {'offline_mode': True}},
                'before': before, 'after': after, 'backup_id': backup}

    def test_native_persistence_other_mods_order_and_backup_required(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()/'fixture'; artifacts, original = smoke.seed(data)
            for phase in smoke.PHASES:
                value = self.result(phase, data, artifacts, original)
                smoke.validate(value, phase, data, artifacts, original)
                for alter in [lambda v: v.update(fixture_only=False), lambda v: v.update(network_used=True),
                              lambda v: v.update(mod_executed=True), lambda v: v['status'].update(account={'name':'unexpected'}),
                              lambda v: v['status']['settings'].update(offline_mode=False), lambda v: v['after'].update(mods=[]),
                              lambda v: v.update(backup_id='bad')]:
                    wrong = copy.deepcopy(value); alter(wrong)
                    with self.assertRaises(ValueError): smoke.validate(wrong, phase, data, artifacts, original)

    def test_fixture_driver_remains_debug_optin_not_current_native_workflow_evidence(self):
        root = Path(__file__).resolve().parents[3]
        workflow = (root/'.github/workflows/launcher.yml').read_text()
        self.assertNotIn('tools/replacement-smoke.py', workflow)
        self.assertIn('cargo test --workspace --locked', workflow)
        self.assertIn('not game/account acceptance', workflow)
        native = (root/'launcher/crates/launcher/src/nova.rs').read_text()
        self.assertIn('#[cfg(debug_assertions)]\nmod replacement_smoke;', native)
        entry = (root/'launcher/crates/launcher/src/nova/native_smoke.rs').read_text()
        self.assertIn('super::replacement_smoke::setup(app, &phase)', entry)
        source = (root/'launcher/crates/launcher/src/nova/replacement_smoke.rs').read_text()
        self.assertIn('NOVA_REPLACEMENT_SMOKE', source)
        self.assertIn('replacement-smoke-owned.txt', source)
        self.assertNotIn('metadata_allowed', source)
        self.assertNotIn('download_allowed', source)
