import contextlib
import importlib.util
import io
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch


def load(name, file):
    spec = importlib.util.spec_from_file_location(name, Path(__file__).resolve().parents[1]/file)
    module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
    return module


package = load('package_smoke', 'package-smoke.py')
ci = load('ci_run', 'ci-run.py')


class PackageSafetyChecks(unittest.TestCase):
    def test_refuses_existing_and_non_runner_directories_without_mutation(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d).resolve(); existing = root/'existing'; existing.mkdir()
            marker = existing/'keep'; marker.write_text('keep')
            with patch.dict(os.environ, RUNNER_TEMP=str(root)):
                self.assertEqual(package.disposable(root/'new'), root/'new')
                for invalid in [existing, root, root/'nested'/'new', root.parent/'outside']:
                    with self.assertRaises(ValueError): package.disposable(invalid)
                with patch.object(package, 'command', side_effect=AssertionError('must not execute')):
                    with self.assertRaises(ValueError): package.run(Path(sys.executable), root/'install', existing)
                    with self.assertRaises(ValueError): package.run(Path(sys.executable), root/'same', root/'same')
            self.assertEqual(marker.read_text(), 'keep')
            self.assertEqual(list(root.iterdir()), [existing])

    def test_symlink_outside_runner_is_not_accepted(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d).resolve(); link = root/'link'
            try: link.symlink_to(root.parent, target_is_directory=True)
            except OSError: self.skipTest('OS denies symlink creation')
            with patch.dict(os.environ, RUNNER_TEMP=str(root)):
                with self.assertRaises(ValueError): package.disposable(link/'new')

    def test_windows_uninstall_waits_for_external_copy_and_checks_original_files_gone(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d).resolve(); installer = root/'setup.exe'; installer.write_bytes(b'fixture')
            install = root/'install'; data = root/'data'; calls = []
            def execute(args):
                calls.append(args)
                if len(calls) == 1:
                    install.mkdir(); (install/'unknown-nova-launcher.exe').write_bytes(b'app')
                    (install/'uninstall.exe').write_bytes(b'original uninstaller')
                else:
                    self.assertEqual(Path(args[0]), root/'nova-smoke-uninstall.exe')
                    self.assertEqual(Path(args[0]).read_bytes(), b'original uninstaller')
                    self.assertEqual(args[-1], f'_?={install}')
                    (install/'unknown-nova-launcher.exe').unlink(); (install/'uninstall.exe').unlink(); install.rmdir()
            def native_run(binary, target):
                self.assertEqual(binary, install/'unknown-nova-launcher.exe')
                target.mkdir(); sentinel = target/package.native.SENTINEL; sentinel.parent.mkdir(parents=True)
                sentinel.write_text('retain-user-data'); (target/'settings.json').write_text('{"memory_mb":7168}')
            with patch.dict(os.environ, RUNNER_TEMP=str(root)), patch.object(package.sys, 'platform', 'win32'), \
                 patch.object(package, 'command', side_effect=execute), patch.object(package.native, 'run', side_effect=native_run):
                package.run(installer, install, data)
            self.assertEqual(len(calls), 2)
            self.assertFalse((root/'nova-smoke-uninstall.exe').exists())
            self.assertTrue((data/package.native.SENTINEL).is_file())

    def test_mac_dmg_explicitly_accepts_license_mounts_copies_and_removes_only_app(self):
        import shutil
        with tempfile.TemporaryDirectory() as d:
            root = Path(d).resolve(); dmg = root/'Nova.dmg'; dmg.write_bytes(b'fixture')
            install, data = root/'install', root/'data'; calls = []
            def execute(args, *, input_text=None):
                calls.append((args, input_text))
                mount = root/'nova-smoke-dmg-mount'
                if args[1] == 'attach':
                    self.assertEqual(input_text, 'Y\n')
                    binary = mount/'Unknown Nova Launcher.app/Contents/MacOS/unknown-nova-launcher'
                    binary.parent.mkdir(parents=True); binary.write_bytes(b'app')
                elif args[1] == 'detach': shutil.rmtree(mount/'Unknown Nova Launcher.app')
                else: self.fail('unexpected command')
            def native_run(binary, target):
                self.assertEqual(binary.read_bytes(), b'app')
                self.assertTrue(binary.is_relative_to(install))
                target.mkdir(); sentinel = target/package.native.SENTINEL; sentinel.parent.mkdir(parents=True)
                sentinel.write_text('retain-user-data'); (target/'settings.json').write_text('{"memory_mb":7168}')
            with patch.dict(os.environ, RUNNER_TEMP=str(root)), patch.object(package.sys, 'platform', 'darwin'), \
                 patch.object(package, 'command', side_effect=execute), patch.object(package.native, 'run', side_effect=native_run):
                package.run(dmg, install, data)
            self.assertEqual(len(calls), 2)
            self.assertFalse(install.exists())
            self.assertFalse((root/'nova-smoke-dmg-mount').exists())
            self.assertTrue((data/package.native.SENTINEL).is_file())


class CommandDiagnosticsChecks(unittest.TestCase):
    def test_preserves_failure_status_and_emits_annotation(self):
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            code = ci.run([sys.executable, '-c', "print('failure 100%'); raise SystemExit(7)"])
        self.assertEqual(code, 7)
        self.assertIn('::error::failure 100%25%0A', out.getvalue())

    def test_success_never_emits_failure_annotation(self):
        out = io.StringIO()
        with contextlib.redirect_stdout(out): code = ci.run([sys.executable, '-c', "print('ok')"])
        self.assertEqual(code, 0)
        self.assertNotIn('::error::', out.getvalue())
