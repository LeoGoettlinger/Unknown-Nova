"""Offline retry/owned-disk regressions, not macOS packaging acceptance."""
import importlib.util
import os
from pathlib import Path
import plistlib
import subprocess
import tempfile
import unittest
from unittest.mock import patch

SPEC = importlib.util.spec_from_file_location('ci_production', Path(__file__).parents[1]/'ci-production.py')
production = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(production)
COMMAND = ['node', '../../ui/node_modules/@tauri-apps/cli/tauri.js', 'build', '--ci', '--no-sign',
           '--bundles', 'dmg', '--target', 'aarch64-apple-darwin', '--config',
           '{"bundle":{"createUpdaterArtifacts":false}}', '--', '--locked']
BUSY = "bundle_dmg.sh: hdiutil: couldn't eject disk4 - Resource busy"


class ProductionBuild(unittest.TestCase):
    def test_only_ci_macos_locked_unsigned_dmg_build_can_retry(self):
        with patch.object(production.sys, 'platform', 'darwin'), patch.dict(os.environ, {'GITHUB_ACTIONS': 'true'}):
            retry = production.bundle_retry(COMMAND, BUSY)
            self.assertEqual(retry, [*COMMAND[:2], 'bundle', *COMMAND[3:-2]])
            for text in ['compiler error', 'Resource busy', "hdiutil: couldn't eject disk4", 'bundle_dmg.sh: other failure']:
                self.assertIsNone(production.bundle_retry(COMMAND, text))
            for command in [COMMAND[:-2], [s for s in COMMAND if s != '--no-sign'],
                            COMMAND+['--debug'], [s.replace('dmg', 'nsis') for s in COMMAND],
                            ['node', 'other.js', *COMMAND[2:]], [*COMMAND[:2], 'bundle', *COMMAND[3:]]]:
                self.assertIsNone(production.bundle_retry(command, BUSY))
            with patch.dict(os.environ, {'GITHUB_ACTIONS': 'false'}):
                self.assertIsNone(production.bundle_retry(COMMAND, BUSY))
            with patch.object(production.sys, 'platform', 'linux'):
                self.assertIsNone(production.bundle_retry(COMMAND, BUSY))

    def test_success_and_unrelated_failure_never_touch_disk_inventory(self):
        for code in [0, 9]:
            with patch.object(production, 'run_once', return_value=(code, 'ordinary output')) as run, patch.object(production, 'detach_private_tauri_images') as detach:
                self.assertEqual(production.run(COMMAND), code)
                self.assertEqual(run.call_count, 1)
                detach.assert_not_called()

    def test_busy_retry_is_bundle_only_bounded_and_preserves_final_failure(self):
        with patch.object(production.sys, 'platform', 'darwin'), patch.dict(os.environ, {'GITHUB_ACTIONS': 'true'}):
            for results, expected, calls in [([(1, BUSY), (0, 'ok')], 0, 2),
                                              ([(1, BUSY), (1, BUSY), (7, BUSY)], 7, 3),
                                              ([(1, BUSY), (8, 'other failure')], 8, 2)]:
                with patch.object(production, 'run_once', side_effect=results) as run, patch.object(production, 'detach_private_tauri_images') as detach, patch.object(production.time, 'sleep'):
                    self.assertEqual(production.run(COMMAND), expected)
                    self.assertEqual(run.call_count, calls)
                    self.assertEqual(detach.call_count, calls-1)
                    self.assertEqual(run.call_args_list[0].args[0][2], 'build')
                    for call in run.call_args_list[1:]:
                        self.assertEqual(call.args[0][2], 'bundle')
                        self.assertNotIn('--locked', call.args[0])

    def test_detach_selects_only_own_regular_tauri_temporary_image(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(production, 'LAUNCHER', Path(temp)):
            parent = production.release_dir(COMMAND)/'bundle/macos'; parent.mkdir(parents=True)
            own = parent/'rw.123.Unknown Nova Launcher_0.2.0-beta.1_aarch64.dmg'; own.write_bytes(b'fixture')
            final = parent/'Unknown Nova Launcher_0.2.0-beta.1_aarch64.dmg'; final.write_bytes(b'fixture')
            other = Path(temp)/own.name; other.write_bytes(b'fixture')
            link = parent/'rw.124.Unknown Nova Launcher_0.2.0-beta.1_aarch64.dmg'
            try: link.symlink_to(other)
            except OSError: pass  # Windows may not grant symlink creation.
            def image(path, disk):
                return {'image-path': str(path), 'system-entities': [{'dev-entry': disk}, {'dev-entry': disk+'s1'}]}
            data = {'images': [image(own, '/dev/disk4'), image(final, '/dev/disk5'), image(other, '/dev/disk6'),
                               image(link, '/dev/disk7'), image('/System/Library/example.dmg', '/dev/disk2')]}
            result = subprocess.CompletedProcess([], 0, stdout=plistlib.dumps(data))
            with patch.object(production.subprocess, 'run', return_value=result) as run:
                production.detach_private_tauri_images(COMMAND)
                self.assertEqual(run.call_count, 2)
                self.assertEqual(run.call_args_list[1].args[0], ['hdiutil', 'detach', '-force', '/dev/disk4'])
                self.assertTrue(own.exists())
            data['images'][0]['system-entities'] = [{'dev-entry': '/dev/disk4s1'}]
            with patch.object(production.subprocess, 'run', return_value=subprocess.CompletedProcess([], 0, stdout=plistlib.dumps(data))) as run:
                with self.assertRaises(ValueError): production.detach_private_tauri_images(COMMAND)
                self.assertEqual(run.call_count, 1)

    def test_inventory_and_detach_failures_stop_before_any_retry(self):
        with patch.object(production.sys, 'platform', 'darwin'), patch.dict(os.environ, {'GITHUB_ACTIONS': 'true'}):
            with patch.object(production, 'run_once', return_value=(1, BUSY)) as run, patch.object(production, 'detach_private_tauri_images', side_effect=RuntimeError('cannot safely clean')):
                with self.assertRaises(RuntimeError): production.run(COMMAND)
                self.assertEqual(run.call_count, 1)
        with patch.object(production.subprocess, 'run', return_value=subprocess.CompletedProcess([], 0, stdout=plistlib.dumps({}))):
            with self.assertRaises(ValueError): production.detach_private_tauri_images(COMMAND)
        with self.assertRaises(ValueError): production.release_dir(['--target', '../../outside'])
        self.assertEqual(production.release_dir([]), production.LAUNCHER/'target/release')
