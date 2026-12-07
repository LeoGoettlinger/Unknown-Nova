"""Driver safety and result validation only; not real launcher/game execution."""
import copy
import importlib.util
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

TOOLS = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('launch_smoke', TOOLS/'launch-smoke.py')
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


class LauncherWorldDriverTests(unittest.TestCase):
    def result(self, data, phase):
        status = {'data_path': str(data), 'account': {'name': 'Local_Nova', 'microsoft': False},
                  'installed': {'manifest': {'version': 'ci'}},
                  'settings': {'offline_mode': phase == 'restore', 'auto_update': False}}
        return {'phase': f'game-{phase}', 'launched': True, 'initial': copy.deepcopy(status), 'status': status}

    def test_validated_both_phases_and_rejects_false_proofs(self):
        with tempfile.TemporaryDirectory() as temp:
            data = Path(temp).resolve()
            for phase in ('create', 'restore'):
                smoke.validate(self.result(data, phase), phase, data)
                for field, value in [('account', None), ('installed', None), ('data_path', str(data/'other'))]:
                    result = self.result(data, phase)
                    result['status'][field] = value
                    with self.assertRaises(ValueError): smoke.validate(result, phase, data)
                result = self.result(data, phase)
                result['launched'] = False
                with self.assertRaises(ValueError): smoke.validate(result, phase, data)

    def test_create_refuses_existing_data_without_starting_process(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(smoke.subprocess, 'run') as launch:
            root = Path(temp)
            binary = root/'binary'; binary.touch()
            harness = root/'harness'; harness.touch()
            with self.assertRaises(FileExistsError): smoke.run(binary, root, 'create', root, harness, binary)
            launch.assert_not_called()

    def test_restore_refuses_foreign_data_and_incomplete_create(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(smoke.subprocess, 'run') as launch:
            root = Path(temp)
            binary = root/'binary'; binary.touch()
            (root/'launcher-smoke-owned.txt').write_text('foreign')
            with self.assertRaises(ValueError): smoke.run(binary, root, 'restore')
            (root/'launcher-smoke-owned.txt').write_text(smoke.OWNED)
            with self.assertRaises(ValueError): smoke.run(binary, root, 'restore')
            launch.assert_not_called()

    def test_restore_rejects_external_network_before_native_process(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(smoke.subprocess, 'run') as launch:
            root = Path(temp)
            binary = root/'binary'; binary.touch()
            (root/'launcher-smoke-owned.txt').write_text(smoke.OWNED)
            (root/'native-smoke-game-create.json').write_text('{}')
            level = root/'instances/default/saves/nova-launcher-disposable/level.dat'
            level.parent.mkdir(parents=True); level.touch()
            with patch.object(smoke.subprocess, 'check_output', side_effect=['[{"ifname":"lo"},{"ifname":"eth0"}]', '[]']):
                with self.assertRaisesRegex(ValueError, 'loopback only'): smoke.run(binary, root, 'restore')
            launch.assert_not_called()

    def test_driver_is_debug_only_and_does_not_replace_launch_path(self):
        nova = (TOOLS.parent/'crates/launcher/src/nova.rs').read_text()
        self.assertIn('#[cfg(debug_assertions)]\nmod launch_smoke;', nova)
        script = (TOOLS.parent/'crates/launcher/src/nova/launch-smoke.js').read_text()
        self.assertIn("await invoke('nova_play'", script)
        self.assertNotIn("invoke('nova_install'", script)
        shell = (TOOLS/'offline-launch-smoke.sh').read_text()
        self.assertIn('setpriv --reuid=', shell)
        self.assertIn('ip -o link show', shell)
