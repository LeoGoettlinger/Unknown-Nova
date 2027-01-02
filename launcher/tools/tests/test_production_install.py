"""Mocked OS installation contracts; never install candidate software in local tests."""
from contextlib import contextmanager
import importlib.util
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import test_candidate_download as CD
import test_installer_payloads as IP

SPEC = importlib.util.spec_from_file_location('production_install', Path(__file__).resolve().parents[1] / 'production-install-smoke.py')
TOOL = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(TOOL)


class ProductionInstallTests(unittest.TestCase):
    def fixture(self, root, target='linux-x86_64'):
        helper = CD.CandidateDownloadTests(); download, _ = helper.fixture(root)
        self.addCleanup(helper.doCleanups)
        transport = root / 'REMOTE-INTEGRITY.json'
        with patch('builtins.print'): TOOL.DOWNLOAD.verify(download, CD.SOURCE, CD.VERSION, transport)
        env = {'GITHUB_ACTIONS': 'true', 'RUNNER_ENVIRONMENT': 'github-hosted', 'GITHUB_REF': TOOL.BRANCH,
               'GITHUB_SHA': CD.SOURCE, 'RUNNER_TEMP': str(root)}
        return download, transport, root / 'install', target, root / 'INSTALL.json', env

    def run_fixture(self, fixture, handler=None):
        *args, env = fixture; data = args[2].parent / 'userdata'
        with patch.dict(TOOL.os.environ, env, clear=True), patch.object(TOOL.sys, 'platform', TOOL.PLATFORMS[args[3]]), \
             patch.object(TOOL.PAYLOAD.CANDIDATE, 'versions', return_value=CD.VERSION), \
             patch.object(TOOL, 'user_directory', return_value=data), patch.object(TOOL, 'command', return_value=CD.SOURCE.encode()), \
             patch.object(TOOL, 'linux_install', side_effect=handler or (lambda *a: [])), \
             patch.object(TOOL, 'windows_install', side_effect=handler or (lambda *a: [])), \
             patch.object(TOOL, 'mac_install', side_effect=handler or (lambda *a: [])), patch('builtins.print'):
            return TOOL.run(*args)

    def test_all_platforms_emit_only_installation_not_runtime_or_signing_scope(self):
        for target in TOOL.PLATFORMS:
            with self.subTest(target=target), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); fixture = self.fixture(root, target)
                result = self.run_fixture(fixture)
                self.assertIs(result['installation_roundtrip_verified'], True)
                for key in ['launcher_executed', 'installed_game_account_restart_accepted', 'real_user_machine_accepted', 'signing_accepted', 'publish_ready']:
                    self.assertIs(result[key], False)
                self.assertEqual(result['source_commit'], CD.SOURCE)
                self.assertEqual(json.loads(fixture[4].read_text()), result)
                self.assertFalse((root / 'userdata').exists())

    def test_hosted_only_branch_platform_guard_prevents_any_execution(self):
        for key, bad in [('GITHUB_ACTIONS', 'false'), ('RUNNER_ENVIRONMENT', 'self-hosted'), ('GITHUB_REF', 'refs/heads/main')]:
            with self.subTest(key=key), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); fixture = self.fixture(root); fixture[-1][key] = bad
                with self.assertRaisesRegex(ValueError, 'GitHub-hosted'): self.run_fixture(fixture)
                self.assertFalse(fixture[4].exists()); self.assertFalse((root / 'userdata').exists())

    def test_changed_transport_report_or_source_refused_before_install_and_userdata(self):
        for mode in ['transport', 'download', 'checkout']:
            with self.subTest(mode=mode), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); fixture = self.fixture(root)
                if mode == 'transport':
                    data = json.loads(fixture[1].read_text()); data['source_commit'] = 'b' * 40; fixture[1].write_text(json.dumps(data))
                elif mode == 'download': next(fixture[0].rglob('*.deb')).write_bytes(b'corrupted')
                else: fixture[-1]['GITHUB_SHA'] = 'b' * 40
                with self.assertRaises(ValueError): self.run_fixture(fixture)
                self.assertFalse(fixture[4].exists()); self.assertFalse((root / 'userdata').exists())

    def test_failure_never_writes_acceptance_or_deletes_unknown_changed_userdata(self):
        for corrupt in [False, True]:
            with self.subTest(corrupt=corrupt), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); fixture = self.fixture(root)
                def fail(folder, records, install, data, version):
                    TOOL.preserved(data)
                    if corrupt: (data / 'settings.json').write_bytes(b'changed')
                    raise ValueError('synthetic failed installation')
                with self.assertRaisesRegex(ValueError, 'failed installation'): self.run_fixture(fixture, fail)
                self.assertFalse(fixture[4].exists())
                self.assertEqual((root / 'userdata').exists(), corrupt)

    def test_new_paths_and_standard_userdata_never_adopt_existing_or_linked_paths(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.assertEqual(TOOL.new_child(root / 'fresh', root), root / 'fresh')
            (root / 'existing').mkdir(); (root / 'dangling').symlink_to(root / 'missing')
            for path in [root, root / 'nested/fresh', root / 'existing', root / 'dangling']:
                with self.assertRaises(ValueError): TOOL.new_child(path, root)
            with patch.object(TOOL.Path, 'home', return_value=root), patch.dict(TOOL.os.environ, {'XDG_DATA_HOME': str(root / 'share')}, clear=True):
                data = TOOL.user_directory('linux-x86_64'); TOOL.make_fixture(data); TOOL.preserved(data)
                with self.assertRaisesRegex(ValueError, 'pre-existing'): TOOL.user_directory('linux-x86_64')
                TOOL.cleanup_fixture(data); self.assertFalse(data.exists())
            with patch.object(TOOL.Path, 'home', return_value=root), patch.dict(TOOL.os.environ, {'XDG_DATA_HOME': str(root.parent)}, clear=True):
                with self.assertRaises(ValueError): TOOL.user_directory('linux-x86_64')

    def record(self, root, kind, target):
        payload = IP.binary(target); package = root / ('fixture.' + kind); package.write_bytes(b'verified synthetic package')
        digest = TOOL.PAYLOAD.Digest(); digest.write(payload)
        return package, {'format': kind, 'file': package.name, 'size': package.stat().st_size,
                         'sha256': TOOL.PAYLOAD.digest_file(package), 'payload': digest.result(target)}, payload

    def test_windows_real_command_contract_installed_hash_and_synchronous_uninstall(self):
        for bad in [False, True, 'install-error', 'remove-error']:
            with self.subTest(bad=bad), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); package, record, payload = self.record(root, 'exe', 'windows-x86_64')
                install = root / 'install'; data = root / 'userdata'; TOOL.make_fixture(data); calls = []
                def command(args):
                    calls.append(args)
                    if args[0] == package:
                        install.mkdir(); (install / 'unknown-nova-launcher.exe').write_bytes(b'foreign' if bad is True else payload)
                        (install / 'uninstall.exe').write_bytes(b'MZ synthetic NSIS uninstaller')
                        if bad == 'install-error': raise RuntimeError('synthetic install failure')
                    else:
                        self.assertEqual(args[-1], f'_?={install}')
                        self.assertEqual(Path(args[0]).read_bytes(), (install / 'uninstall.exe').read_bytes())
                        if bad == 'remove-error': raise RuntimeError('synthetic removal failure')
                        (install / 'unknown-nova-launcher.exe').unlink(); (install / 'uninstall.exe').unlink(); install.rmdir()
                with patch.object(TOOL, 'command', side_effect=command):
                    if bad:
                        with self.assertRaises((ValueError, RuntimeError)): TOOL.windows_install(root, {'nsis': record}, install, data, CD.VERSION)
                    else:
                        result = TOOL.windows_install(root, {'nsis': record}, install, data, CD.VERSION)
                        self.assertTrue(result[0]['installed_and_removed'])
                self.assertEqual(calls[0], [package, '/S', f'/D={install}'])
                self.assertEqual(len(calls), 2); self.assertFalse((root / 'nova-production-uninstall.exe').exists())
                TOOL.preserved(data)

    def test_mac_copies_then_detaches_then_checks_exact_installed_binary_and_removes_app_only(self):
        for bad in [False, True]:
            with self.subTest(bad=bad), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); package, record, payload = self.record(root, 'dmg', 'macos-aarch64')
                app = root / 'mounted/Unknown Nova Launcher.app'; (app / 'Contents/MacOS').mkdir(parents=True)
                (app / 'Contents/MacOS/unknown-nova-launcher').write_bytes(b'foreign' if bad else payload)
                install = root / 'install'; data = root / 'userdata'; TOOL.make_fixture(data); detached = []
                @contextmanager
                def mounted(path):
                    self.assertEqual(path, package)
                    try: yield app, app / 'Contents/MacOS/unknown-nova-launcher'
                    finally: detached.append(True)
                with patch.object(TOOL.PAYLOAD, 'mounted_dmg', side_effect=mounted):
                    if bad:
                        with self.assertRaises(ValueError): TOOL.mac_install(root, {'dmg': record}, install, data, CD.VERSION)
                    else:
                        result = TOOL.mac_install(root, {'dmg': record}, install, data, CD.VERSION)
                        self.assertTrue(result[0]['disposable_app_copy_and_removal'])
                self.assertEqual(detached, [True]); self.assertFalse(install.exists()); self.assertTrue(app.exists())
                TOOL.preserved(data)

    def test_linux_uses_actual_apt_install_dpkg_remove_and_preserves_user_fixture(self):
        for bad in [False, True, 'install-error']:
            with self.subTest(bad=bad), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); package, record, payload = self.record(root, 'deb', 'linux-x86_64')
                portable, portable_record, _ = self.record(root, 'AppImage', 'linux-x86_64')
                data = root / 'userdata'; TOOL.make_fixture(data); install = root / 'install'; calls = []
                def command(args):
                    calls.append(args)
                    if args[:3] == ['sudo', '-n', 'apt-get']:
                        if bad == 'install-error': raise RuntimeError('synthetic apt failure')
                        return b''
                    if args[0] == 'dpkg-query': return ('install ok installed\n' + CD.VERSION + '\namd64\n').encode()
                    return b''
                original_digest = TOOL.PAYLOAD.digest_file
                def digest(path):
                    if path == Path('/') / TOOL.GST_PATH: return TOOL.GST_SHA256
                    return original_digest(path)
                with patch.object(TOOL.PAYLOAD, 'digest_file', side_effect=digest), \
                     patch.object(TOOL, 'deb_preflight', return_value=[]), patch.object(TOOL, 'command', side_effect=command), \
                     patch.object(TOOL, 'installed_binary', side_effect=ValueError('synthetic payload mismatch') if bad is True else None, return_value=record['payload']), \
                     patch.object(TOOL.PAYLOAD, 'appimage_payload', return_value=portable_record['payload']):
                    if bad:
                        with self.assertRaises((ValueError, RuntimeError)): TOOL.linux_install(root, {'deb': record, 'appimage': portable_record}, install, data, CD.VERSION)
                    else:
                        result = TOOL.linux_install(root, {'deb': record, 'appimage': portable_record}, install, data, CD.VERSION)
                        self.assertTrue(result[0]['installed_and_removed']); self.assertFalse(result[1]['appimage_executed'])
                self.assertEqual(calls[0], ['sudo', '-n', 'apt-get', 'install', '--yes', '--no-install-recommends', '--no-remove', str(package.resolve())])
                self.assertIn(['sudo', '-n', 'dpkg', '--remove', TOOL.PACKAGE], calls)
                TOOL.preserved(data)

    def test_deb_preflight_identity_preexisting_package_and_overwrite_rejections(self):
        with tempfile.TemporaryDirectory() as directory:
            package = Path(directory) / 'fixture.deb'; package.write_bytes(b'not invoked')
            for responses in [[b'foreign'], [TOOL.PACKAGE.encode(), b'1.0.0'],
                              [TOOL.PACKAGE.encode(), CD.VERSION.encode(), b'arm64'],
                              [TOOL.PACKAGE.encode(), CD.VERSION.encode(), b'amd64', TOOL.PACKAGE.encode()]]:
                with patch.object(TOOL, 'command', side_effect=responses), self.assertRaises(ValueError):
                    TOOL.deb_preflight(package, CD.VERSION)
            for name, kind in [('etc/foreign', IP.tarfile.REGTYPE), ('usr/bin/unknown-nova-launcher', IP.tarfile.SYMTYPE), ('usr/bin/python3', IP.tarfile.REGTYPE)]:
                tar = IP.tar_bytes([(name, b'payload', kind)])
                def stream(args, sink, limit): sink.write(tar)
                with patch.object(TOOL, 'command', side_effect=[TOOL.PACKAGE.encode(), CD.VERSION.encode(), b'amd64', b'other-package']), \
                     patch.object(TOOL.PAYLOAD, 'stream_command', side_effect=stream), self.assertRaises(ValueError):
                    TOOL.deb_preflight(package, CD.VERSION)

    def test_deb_exact_private_gstreamer_plugin_path_hash_architecture_and_presence_required(self):
        plugin = IP.binary() + b'synthetic plugin, no runtime execution'
        for bad in [False, 'hash', 'architecture', 'foreign-path', 'missing', 'duplicate', 'link']:
            with self.subTest(bad=bad), tempfile.TemporaryDirectory() as directory:
                package = Path(directory) / 'fixture.deb'; package.write_bytes(b'not invoked')
                entries = [('usr/bin/unknown-nova-launcher', IP.binary(), IP.tarfile.REGTYPE)]
                entries += [(path, b'', IP.tarfile.DIRTYPE) for path in sorted(TOOL.GST_DIRS)]
                if bad != 'missing':
                    data = (IP.binary('windows-x86_64') if bad == 'architecture' else plugin + b'changed' if bad == 'hash' else plugin)
                    path = 'usr/lib/foreign/libgsttauriasset.so' if bad == 'foreign-path' else TOOL.GST_PATH
                    entries.append((path, data, IP.tarfile.SYMTYPE if bad == 'link' else IP.tarfile.REGTYPE))
                    if bad == 'duplicate': entries.append(entries[-1])
                tar = IP.tar_bytes(entries)
                def stream(args, sink, limit): sink.write(tar)
                with patch.object(TOOL, 'command', side_effect=[TOOL.PACKAGE.encode(), CD.VERSION.encode(), b'amd64', b'other-package']), \
                     patch.object(TOOL, 'GST_SHA256', hashlib.sha256(plugin).hexdigest()), \
                     patch.object(TOOL.PAYLOAD, 'stream_command', side_effect=stream):
                    if bad:
                        with self.assertRaises(ValueError): TOOL.deb_preflight(package, CD.VERSION)
                    else:
                        files = TOOL.deb_preflight(package, CD.VERSION)
                        self.assertEqual(set(files), {Path('/usr/bin/unknown-nova-launcher'), Path('/') / TOOL.GST_PATH})
