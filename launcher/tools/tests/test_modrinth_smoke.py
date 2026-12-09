import copy
import hashlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

spec = importlib.util.spec_from_file_location('modrinth_smoke', Path(__file__).resolve().parents[1]/'modrinth-smoke.py')
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


class LiveCdnDriverContracts(unittest.TestCase):
    def versions(self):
        return [{'project_id': smoke.PROJECT, 'id': 'Version1', 'date_published': '2026-01-01', 'version_number': 'fixture',
                 'version_type': 'release', 'game_versions': ['26.2'], 'loaders': ['fabric'],
                 'files': [{'primary': True, 'filename': 'sodium+mc26.2.jar', 'size': 100, 'hashes': {'sha512': 'a'*128},
                            'url': f'https://cdn.modrinth.com/data/{smoke.PROJECT}/versions/Version1/sodium%2Bmc26.2.jar'}]}]

    def result(self, phase, data):
        def status(offline): return {'data_path': str(data), 'installed': None, 'account': None, 'settings': {'offline_mode': offline}}
        return {'phase': phase, 'inactive': True, 'download_checked': True, 'source_sha256': 'c'*64,
                'initial': status(phase == 'cdn-restore'), 'status': status(True), 'offline_commands_blocked': 6 if phase == 'cdn-restore' else 0}

    def test_metadata_is_pinned_without_fetching_jar_and_encoded_plus_is_valid(self):
        value = smoke.select_pin(self.versions())
        self.assertEqual(value['version_id'], 'Version1')
        self.assertEqual(value['sha512'], 'a'*128)
        self.assertIn('%2B', value['url'])

    def test_no_fallback_to_wrong_minecraft_loader_project_or_nonrelease(self):
        for key, value in [('project_id', 'other'), ('game_versions', ['26.3']), ('loaders', ['neoforge']), ('version_type', 'beta')]:
            versions = self.versions(); versions[0][key] = value
            with self.assertRaises(ValueError): smoke.select_pin(versions)
        with self.assertRaises(ValueError): smoke.select_pin([])

    def test_invalid_or_ambiguous_cdn_pin_is_rejected_before_native_download(self):
        for key, value in [('url', 'http://cdn.modrinth.com/test.jar'), ('url', 'https://evil.test/test.jar'),
                           ('size', smoke.MAX_JAR+1), ('size', True), ('hashes', {'sha512': 'short'}), ('filename', '../escape.jar')]:
            versions = self.versions(); versions[0]['files'][0][key] = value
            with self.assertRaises(ValueError): smoke.select_pin(versions)
        versions = self.versions(); versions[0]['files'] *= 2
        with self.assertRaises(ValueError): smoke.select_pin(versions)

    def test_native_proof_requires_real_phase_guards_empty_account_and_no_install(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()
            for phase in ('cdn-fetch', 'cdn-restore'):
                smoke.validate(self.result(phase, data), phase, data)
                for change in [lambda v: v.update(inactive=False), lambda v: v.update(download_checked=False),
                               lambda v: v.update(source_sha256=''), lambda v: v['status'].update(account={'name': 'unexpected'}),
                               lambda v: v['status'].update(installed={'manifest': {}})]:
                    value = self.result(phase, data); change(value)
                    with self.assertRaises(ValueError): smoke.validate(value, phase, data)

    def test_disk_hash_metadata_inactivity_and_no_staging_proof(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve(); jar = data/'custom-mods/26.2'/smoke.TARGET; jar.parent.mkdir(parents=True)
            buffer = io.BytesIO()
            with zipfile.ZipFile(buffer, 'w') as archive: archive.writestr('fabric.mod.json', json.dumps({'id': 'sodium'}))
            raw = buffer.getvalue(); jar.write_bytes(raw)
            pin = {'size': len(raw), 'sha512': hashlib.sha512(raw).hexdigest()}
            value = {'artifact': {'file': smoke.TARGET, 'size': len(raw), 'sha256': hashlib.sha256(raw).hexdigest()}}
            smoke.verify_disk(data, pin, value)
            (jar.parent/'.nova-download.part').write_bytes(b'partial')
            with self.assertRaises(ValueError): smoke.verify_disk(data, pin, value)
            (jar.parent/'.nova-download.part').unlink()
            (data/'active-modpack.json').write_text(json.dumps({'mods': [value['artifact']]}))
            with self.assertRaises(ValueError): smoke.verify_disk(data, pin, value)

    def test_ownership_marker_is_byte_exact_without_windows_newline_translation(self):
        with tempfile.TemporaryDirectory() as tmp, patch.object(smoke, 'fetch_pin', side_effect=ValueError('stop before network')):
            root = Path(tmp); binary = root/'binary'; binary.touch(); data = root/'fresh'
            with self.assertRaisesRegex(ValueError, 'stop before network'): smoke.run(binary, data)
            self.assertEqual((data/'cdn-smoke-owned.txt').read_bytes(), smoke.OWNER.encode('utf-8'))

    def test_existing_user_data_is_refused_before_metadata_or_native_process(self):
        with tempfile.TemporaryDirectory() as tmp, patch.object(smoke, 'fetch_pin') as fetch, patch.object(smoke.subprocess, 'run') as launch:
            root = Path(tmp); binary = root/'binary'; binary.touch(); data = root/'existing'; data.mkdir()
            (data/'world').write_text('keep')
            with self.assertRaises(FileExistsError): smoke.run(binary, data)
            fetch.assert_not_called(); launch.assert_not_called()
            self.assertEqual((data/'world').read_text(), 'keep')
