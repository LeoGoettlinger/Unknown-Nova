import copy
import importlib.util
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('native_smoke', Path(__file__).resolve().parents[1] / 'native-smoke.py')
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


class NativeSmokeDriverChecks(unittest.TestCase):
    def result(self, phase, data):
        before_ram, before_offline, after_ram, after_offline = smoke.PHASES[phase]
        def status(ram, offline):
            return {'data_path': str(data), 'account': None, 'installed': None,
                    'settings': {'memory_mb': ram, 'offline_mode': offline, 'java_path': ''}}
        value = {'phase': phase, 'local_profile_checked': True, 'modpack_checked': True, 'library_checked': True, 'mrpack_checked': True, 'download_guards_checked': True, 'offline_commands_blocked': 11, 'invalid_settings_rejected': 2 if phase == 'fresh' else 0,
                'initial': status(before_ram, before_offline), 'status': status(after_ram, after_offline)}
        if phase == 'restore': value['initial']['account'] = {'name': 'Local_Nova', 'microsoft': False}
        if phase != 'cli': value['status']['account'] = {'name': 'Local_Nova' if phase == 'fresh' else 'SessionOnly', 'microsoft': False}
        return value

    def test_accepts_only_expected_fresh_restore_and_cli_status(self):
        with tempfile.TemporaryDirectory() as d:
            data = Path(d).resolve()
            for phase in smoke.PHASES: smoke.validate(self.result(phase, data), phase, data)
            for change in [lambda v: v.update(offline_commands_blocked=0),
                           lambda v: v.update(modpack_checked=False),
                           lambda v: v.update(library_checked=False),
                           lambda v: v.update(mrpack_checked=False),
                           lambda v: v.update(download_guards_checked=False),
                           lambda v: v['status'].update(account={'name': 'unexpected'}),
                           lambda v: v['status']['settings'].update(memory_mb=4096),
                           lambda v: v['status']['settings'].update(offline_mode=False),
                           lambda v: v.update(invalid_settings_rejected=0)]:
                value = self.result('fresh', data); change(value)
                with self.assertRaises(ValueError): smoke.validate(value, 'fresh', data)
            value = self.result('cli', data); value['status']['data_path'] = str(data/'wrong')
            with self.assertRaises(ValueError): smoke.validate(value, 'cli', data)

    def test_existing_data_is_never_mutated_or_launched(self):
        with tempfile.TemporaryDirectory() as d:
            data = Path(d); sentinel = data/'keep.txt'; sentinel.write_text('foreign')
            with patch.object(smoke.subprocess, 'run', side_effect=AssertionError('must not launch')):
                with self.assertRaises(FileExistsError): smoke.run(Path(sys.executable), data)
            self.assertEqual(sentinel.read_text(), 'foreign')
            self.assertEqual(list(data.iterdir()), [sentinel])
