"""Fresh-runner artifact consistency, not publisher/installer/runtime acceptance."""
import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import test_installer_payloads as PAYLOAD_TESTS

SPEC = importlib.util.spec_from_file_location('candidate_download', Path(__file__).resolve().parents[1] / 'verify-candidate-download.py')
TOOL = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(TOOL)
SOURCE = 'a' * 40
VERSION = '0.3.0-beta.1'


class CandidateDownloadTests(unittest.TestCase):
    def fixture(self, root):
        download = root / 'download'; download.mkdir()
        helper = PAYLOAD_TESTS.InstallerPayloadTests(); helper.setUp(); self.addCleanup(helper.doCleanups)
        for target in TOOL.TARGETS:
            build = root / target; build.mkdir()
            fixture = helper.fixture(build, target)
            helper.run_verify(fixture, target)
            folder = fixture[3].parent
            candidate = json.loads(fixture[2].read_text())
            candidate.update(managed_current_spectre_distribution_accepted=False,
                             install_game_account_restart_accepted=False)
            fixture[2].write_text(json.dumps(candidate))
            assets = sorted(p for p in folder.iterdir() if p.suffix != '.json')
            sums = ''.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}\n' for p in assets)
            (folder / f'SHA256SUMS-{target}.txt').write_text(sums)
            folder.rename(download / f'launcher-current-{target}-UNSIGNED-NOT-A-RELEASE')
        return download, root / 'REMOTE-INTEGRITY.json'

    def verify(self, download, report, **kwargs):
        with patch('builtins.print'):
            return TOOL.verify(download, kwargs.get('source', SOURCE), kwargs.get('version', VERSION), report)

    def test_all_three_downloaded_artifacts_and_four_containers_rehashed_without_overclaim(self):
        with tempfile.TemporaryDirectory() as directory:
            download, report = self.fixture(Path(directory)); result = self.verify(download, report)
            self.assertEqual(len(result['containers']), 4)
            for item in result['containers']:
                file = download / f"launcher-current-{item['target']}-UNSIGNED-NOT-A-RELEASE" / item['file']
                self.assertEqual(item['sha256'], hashlib.sha256(file.read_bytes()).hexdigest())
                self.assertEqual(item['size'], file.stat().st_size)
            for key in ['payload_reinspected', 'reproducible_build_accepted', 'installer_execution_accepted', 'signing_accepted', 'publish_ready']:
                self.assertIs(result[key], False)
            self.assertTrue(result['downloaded_container_hashes_match'])
            self.assertEqual(json.loads(report.read_text()), result)

    def test_corrupt_download_and_checksum_report_disagreement_fail_without_report(self):
        for mode in ['container', 'checksum', 'missing-checksum', 'duplicate-checksum', 'payload-hash', 'payload-size', 'duplicate-package']:
            with self.subTest(mode=mode), tempfile.TemporaryDirectory() as directory:
                download, report = self.fixture(Path(directory))
                folder = download / 'launcher-current-windows-x86_64-UNSIGNED-NOT-A-RELEASE'
                asset = next(folder.glob('*-setup.exe')); sums = next(folder.glob('SHA256SUMS*'))
                if mode == 'container': asset.write_bytes(b'altered')
                elif mode == 'checksum': sums.write_text('0' * 64 + '  ' + asset.name + '\n')
                elif mode == 'missing-checksum': sums.write_text('\n')
                elif mode == 'duplicate-checksum': sums.write_text(sums.read_text() * 2)
                else:
                    path = folder / 'INSTALLER-PAYLOADS.json'; data = json.loads(path.read_text())
                    if mode == 'payload-hash': data['packages'][0]['sha256'] = '0' * 64
                    elif mode == 'payload-size': data['packages'][0]['size'] += 1
                    else: data['packages'] *= 2
                    path.write_text(json.dumps(data))
                with self.assertRaises(ValueError): self.verify(download, report)
                self.assertFalse(report.exists())

    def test_missing_extra_or_linked_inventory_rejected(self):
        for mode in ['missing-platform', 'extra-platform', 'extra-file', 'missing-file', 'linked-file', 'linked-platform']:
            with self.subTest(mode=mode), tempfile.TemporaryDirectory() as directory:
                root = Path(directory); download, report = self.fixture(root)
                folder = next(download.iterdir()); file = folder / 'CANDIDATE-INFO.json'
                if mode == 'missing-platform': folder.rename(root / 'moved')
                elif mode == 'extra-platform': (download / 'foreign').mkdir()
                elif mode == 'extra-file': (folder / 'foreign.txt').write_text('foreign')
                elif mode == 'missing-file': file.unlink()
                elif mode == 'linked-file':
                    moved = root / 'metadata.json'; file.rename(moved); file.symlink_to(moved)
                else:
                    moved = root / 'moved'; folder.rename(moved); folder.symlink_to(moved, target_is_directory=True)
                with self.assertRaises(ValueError): self.verify(download, report)
                self.assertFalse(report.exists())

    def test_metadata_scope_provenance_flags_and_binary_transformation_are_strict(self):
        for filename, key, bad in [
            ('CANDIDATE-INFO.json', 'source_commit', 'b' * 40),
            ('INSTALLER-PAYLOADS.json', 'version', '1.0.0'),
            ('INSTALLER-PAYLOADS.json', 'schema', True),
            ('INSTALLER-PAYLOADS.json', 'target', 'linux-x86_64'),
            ('INSTALLER-PAYLOADS.json', 'publish_ready', True),
            ('CANDIDATE-INFO.json', 'signing_accepted', True),
            ('INSTALLER-PAYLOADS.json', 'installer_execution_accepted', True),
            ('CANDIDATE-INFO.json', 'binary_sha256', '0' * 64),
            ('INSTALLER-PAYLOADS.json', 'payload_identity_verified', False),
            ('CANDIDATE-INFO.json', 'scope', 'release'),
        ]:
            with self.subTest(key=key), tempfile.TemporaryDirectory() as directory:
                download, report = self.fixture(Path(directory))
                path = download / 'launcher-current-windows-x86_64-UNSIGNED-NOT-A-RELEASE' / filename
                data = json.loads(path.read_text()); data[key] = bad; path.write_text(json.dumps(data))
                with self.assertRaises(ValueError): self.verify(download, report)
                self.assertFalse(report.exists())
        for key, value in [('offset', -1), ('offset', True), ('to', '__TAURI_BUNDLE_TYPE_VAR_MSI'), ('from', 'foreign'), ('raw_binary', {})]:
            with self.subTest(key=key), tempfile.TemporaryDirectory() as directory:
                download, report = self.fixture(Path(directory))
                path = download / 'launcher-current-windows-x86_64-UNSIGNED-NOT-A-RELEASE/INSTALLER-PAYLOADS.json'
                data = json.loads(path.read_text()); data['packages'][0]['expected_transformation'][key] = value
                path.write_text(json.dumps(data))
                with self.assertRaises(ValueError): self.verify(download, report)
                self.assertFalse(report.exists())

    def test_appimage_explicit_rpath_model_provenance_is_required(self):
        for key, value in [('value', '/tmp/foreign'), ('no_redundant_strip', False),
                           ('linuxdeploy_commit', 'unreviewed'), ('tool_sha256', 'not-a-hash'), ('tool_version', None)]:
            with self.subTest(key=key), tempfile.TemporaryDirectory() as directory:
                download, report = self.fixture(Path(directory))
                path = download / 'launcher-current-linux-x86_64-UNSIGNED-NOT-A-RELEASE/INSTALLER-PAYLOADS.json'
                data = json.loads(path.read_text())
                next(p for p in data['packages'] if p['format'] == 'appimage')['expected_transformation']['elf_rpath'][key] = value
                path.write_text(json.dumps(data))
                with self.assertRaises(ValueError): self.verify(download, report)
                self.assertFalse(report.exists())

    def test_malformed_nonobject_duplicate_and_nonfinite_json_rejected(self):
        for value in ['[]', 'null', '{', '{"schema":1,"schema":1}', '{"schema":NaN}']:
            with self.subTest(value=value), tempfile.TemporaryDirectory() as directory:
                download, report = self.fixture(Path(directory))
                (next(download.iterdir()) / 'CANDIDATE-INFO.json').write_text(value)
                with self.assertRaises(ValueError): self.verify(download, report)
                self.assertFalse(report.exists())

    def test_explicit_source_prerelease_and_fresh_report_required(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory); download, report = self.fixture(root)
            for kwargs in [{'source': 'HEAD'}, {'version': '1.0.0'}, {'version': '../escape'}]:
                with self.assertRaises(ValueError): self.verify(download, report, **kwargs)
            report.write_text('preserved')
            with self.assertRaises(ValueError): self.verify(download, report)
            self.assertEqual(report.read_text(), 'preserved'); report.unlink()
            report.symlink_to(root / 'missing')
            with self.assertRaises(ValueError): self.verify(download, report)
