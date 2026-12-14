"""Driver safety and result validation only; not real launcher/game execution."""
import copy
import importlib.util
import json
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
                  'settings': {'offline_mode': phase == 'restore', 'auto_update': False, 'java_path': ''}}
        initial = copy.deepcopy(status)
        if phase == 'create': initial['account'] = None
        return {'phase': f'game-{phase}', 'source': 'fixture', 'archive_checked':phase=='restore', 'offline_commands_blocked': 12 if phase == 'restore' else 0,
                'installed_before_play': copy.deepcopy(status['installed']), 'launched': True, 'optional_checked': True, 'plain_checked': True, 'modpack_checked': True, 'mrpack_checked': True, 'files_verified': True, 'initial': initial, 'status': status}

    def test_validated_both_phases_and_rejects_false_proofs(self):
        with tempfile.TemporaryDirectory() as temp:
            data = Path(temp).resolve()
            for phase in ('create', 'restore'):
                smoke.validate(self.result(data, phase), phase, data)
                for field, value in [('account', None), ('installed', None), ('data_path', str(data/'other'))]:
                    result = self.result(data, phase)
                    result['status'][field] = value
                    with self.assertRaises(ValueError): smoke.validate(result, phase, data)
                result = self.result(data,phase);result['archive_checked']=phase!='restore'
                with self.assertRaises(ValueError): smoke.validate(result,phase,data)
                for key in ['launched', 'modpack_checked', 'files_verified', 'mrpack_checked', 'optional_checked', 'plain_checked']:
                    result = self.result(data, phase)
                    result[key] = False
                    with self.assertRaises(ValueError): smoke.validate(result, phase, data)

    def test_ci_credential_is_stdin_only_and_removed_from_child_environment(self):
        token = 'test_only_not_a_real_token_123'
        env = {'GITHUB_ACTIONS': 'true', 'NOVA_CATALOG_JOB_TOKEN': token, 'GH_TOKEN': 'remove', 'GITHUB_TOKEN': 'remove'}
        self.assertEqual(smoke.catalog_stdin(env, 'create', 'public'), token)
        self.assertEqual(env, {'GITHUB_ACTIONS': 'true', 'NOVA_CATALOG_CI_AUTH': 'stdin'})
        for phase, source in [('restore', 'public'), ('create', 'fixture')]:
            env = {'GITHUB_ACTIONS': 'true', 'NOVA_CATALOG_JOB_TOKEN': token}
            with self.assertRaises(ValueError): smoke.catalog_stdin(env, phase, source)
            self.assertNotIn(token, str(env))
        for value in ['short', token+'\n', token+':', 'x'*4097]:
            with self.assertRaises(ValueError): smoke.catalog_stdin({'GITHUB_ACTIONS': 'true', 'NOVA_CATALOG_JOB_TOKEN': value}, 'create', 'public')
        self.assertEqual(smoke.catalog_stdin({'GITHUB_ACTIONS': 'true', 'NOVA_CATALOG_JOB_TOKEN': 'test_only.fake-token~123+/=='}, 'create', 'public'), 'test_only.fake-token~123+/==')
        env = {'NOVA_CATALOG_CI_AUTH': 'stdin', 'GH_TOKEN': 'remove'}
        self.assertIsNone(smoke.catalog_stdin(env, 'restore', 'public')); self.assertEqual(env, {})

    def test_create_refuses_existing_data_without_starting_process(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(smoke.subprocess, 'run') as launch:
            root = Path(temp)
            binary = root/'binary'; binary.touch()
            harness = root/'harness'; harness.touch()
            with self.assertRaises(FileExistsError): smoke.run(binary, root, 'create', root, harness)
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
            (root/'launcher-smoke-source.txt').write_text('fixture')
            level = root/'instances/default/saves/nova-launcher-disposable/level.dat'
            level.parent.mkdir(parents=True); level.touch()
            with patch.object(smoke.sys, 'platform', 'linux'), patch.object(smoke.subprocess, 'check_output', side_effect=['[{"ifname":"lo"},{"ifname":"eth0"}]', '[]']):
                with self.assertRaisesRegex(ValueError, 'loopback only'): smoke.run(binary, root, 'restore')
            launch.assert_not_called()

    def test_public_source_requires_fresh_install_and_explicit_offline_proof(self):
        with tempfile.TemporaryDirectory() as temp:
            data = Path(temp).resolve()
            result = self.result(data, 'create')
            result['source'] = 'public'
            result['initial']['installed'] = None
            smoke.validate(result, 'create', data, 'public')
            with self.assertRaises(ValueError): smoke.validate(result, 'create', data, 'fixture')
            result['initial']['installed'] = result['status']['installed']
            with self.assertRaises(ValueError): smoke.validate(result, 'create', data, 'public')
            restored = self.result(data, 'restore')
            restored['offline_commands_blocked'] = 0
            with self.assertRaises(ValueError): smoke.validate(restored, 'restore', data)

    def test_public_mode_cannot_seed_local_release_files(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(smoke.subprocess, 'run') as launch:
            root = Path(temp)
            binary = root/'binary'; binary.touch()
            harness = root/'harness'; harness.touch()
            with self.assertRaises(ValueError): smoke.run(binary, root/'new', 'create', root, harness, 'public')
            self.assertFalse((root/'new').exists())
            launch.assert_not_called()

    def java_fixture(self, data):
        sha = 'a'*64
        cache = data/'minecraft-cache/runtimes/temurin_25_linux_x64'
        home = cache/sha/'jdk-25-jre'
        (home/'bin').mkdir(parents=True)
        (home/'bin/java').write_bytes(b'fixture executable, not an actual JVM')
        (cache/'active').write_text(sha)
        game = data/'instances/default'
        game.mkdir(parents=True)
        proof = {'phase': 'create', 'java_feature': 25, 'java_runtime_version': '25.0.1+8-LTS',
                 'java_home': str(home), 'java_executable': str(home/'bin/java')}
        (game/'launcher-java-create.json').write_text(json.dumps(proof))
        manifest = {'java_packages': [{'vendor': 'temurin', 'major': 25, 'os': 'linux', 'arch': 'x64', 'sha256': sha}]}
        return proof, manifest, cache, game

    def test_actual_jvm_proof_requires_pinned_managed_path_major_and_active_pointer(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(smoke, 'host_platform', return_value=('linux', 'x64')):
            data = Path(temp).resolve()
            proof, manifest, cache, game = self.java_fixture(data)
            valid = smoke.validate_java_proof(data, 'create', manifest)
            self.assertEqual(valid['java_feature'], 25)
            self.assertEqual(valid['archive_sha256'], 'a'*64)
            self.assertEqual(len(valid['executable_sha256']), 64)
            for change in [{'java_feature': 21}, {'phase': 'restore'}, {'java_executable': str(data/'runner-java')}]:
                (data/'runner-java').touch(exist_ok=True)
                (game/'launcher-java-create.json').write_text(json.dumps({**proof, **change}))
                with self.assertRaises(ValueError): smoke.validate_java_proof(data, 'create', manifest)
            (game/'launcher-java-create.json').write_text(json.dumps(proof))
            (cache/'active').write_text('b'*64)
            with self.assertRaisesRegex(ValueError, 'pointer mismatch'): smoke.validate_java_proof(data, 'create', manifest)

    def test_ambiguous_or_wrong_platform_java_catalog_does_not_count_as_proof(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(smoke, 'host_platform', return_value=('linux', 'x64')):
            data = Path(temp).resolve()
            _, manifest, _, _ = self.java_fixture(data)
            for packages in [[], manifest['java_packages']*2, [{**manifest['java_packages'][0], 'os': 'windows'}],
                             [{**manifest['java_packages'][0], 'sha256': '../outside'}]]:
                with self.assertRaises(ValueError): smoke.validate_java_proof(data, 'create', {'java_packages': packages})

    def test_managed_mode_rejects_a_custom_java_setting(self):
        with tempfile.TemporaryDirectory() as temp:
            data = Path(temp).resolve()
            result = self.result(data, 'create')
            result['initial']['settings']['java_path'] = '/runner/bin/java'
            with self.assertRaises(ValueError): smoke.validate(result, 'create', data)

    def test_driver_is_debug_only_and_does_not_replace_launch_path(self):
        nova = (TOOLS.parent/'crates/launcher/src/nova.rs').read_text()
        self.assertIn('#[cfg(debug_assertions)]\nmod launch_smoke;', nova)
        script = (TOOLS.parent/'crates/launcher/src/nova/launch-smoke.js').read_text()
        self.assertIn("await invoke('nova_play'", script)
        self.assertIn("await invoke('nova_install')", script)
        shell = (TOOLS/'offline-launch-smoke.sh').read_text()
        self.assertIn('setpriv --reuid=', shell)
        self.assertIn('ip -o link show', shell)


class IsolatedGamePathProofs(unittest.TestCase):
    def test_default_explicit_default_and_safe_selected_game_paths(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()
            self.assertEqual(smoke.game_directory(data), data/'instances/default')
            pointer = data/'selected-pack-instance.json'
            pointer.write_text('null'); self.assertEqual(smoke.game_directory(data), data/'instances/default')
            pointer.write_text(json.dumps('a'*64)); self.assertEqual(smoke.game_directory(data), data/'pack-instances'/('a'*64)/'game')
            for bad in ['../default', 'A'*64, [], 1]:
                pointer.write_text(json.dumps(bad))
                with self.assertRaises(ValueError): smoke.game_directory(data)
