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
                'initial': status(phase == 'cdn-restore'), 'status': status(True), 'offline_commands_blocked': 12 if phase == 'cdn-restore' else 0}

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

    def test_receipt_identity_live_update_and_unchanged_offline_proof(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve(); folder = data/'modrinth-receipts'; folder.mkdir()
            pin = smoke.select_pin(self.versions())
            artifact = {'file': smoke.TARGET, 'size': pin['size'], 'sha256': 'b'*64}
            receipt = {'schema': 1, 'artifact': artifact, 'project_id': pin['project_id'],
                       'version_id': pin['version_id'], 'url': pin['url'], 'sha512': pin['sha512']}
            target = folder/(hashlib.sha256(smoke.TARGET.encode()).hexdigest()+'.json')
            target.write_text(json.dumps(receipt))
            row = {'project_id': pin['project_id'], 'current_version_id': pin['version_id'], 'file': smoke.TARGET,
                   'title': 'Sodium', 'license': 'LGPL', 'candidates': [], 'issue': None}
            value = {'artifact': artifact, 'provenance_checked': True, 'updates': [row]}
            digest = smoke.verify_receipt(data, pin, value, 'cdn-fetch')
            self.assertEqual(smoke.verify_receipt(data, pin, dict(value, updates=None), 'cdn-restore'), digest)
            for alter in [lambda v: v.update(provenance_checked=False), lambda v: v.update(updates=None),
                          lambda v: v['updates'][0].update(issue='API identity mismatch'),
                          lambda v: v['updates'][0].update(current_version_id='Other123')]:
                wrong = copy.deepcopy(value); alter(wrong)
                with self.assertRaises(ValueError): smoke.verify_receipt(data, pin, wrong, 'cdn-fetch')
            with self.assertRaises(ValueError): smoke.verify_receipt(data, pin, value, 'cdn-restore')
            for alter in [lambda r: r.update(version_id='Other123'), lambda r: r.update(sha512='b'*128),
                          lambda r: r['artifact'].update(sha256='f'*64)]:
                wrong = copy.deepcopy(receipt); alter(wrong); target.write_text(json.dumps(wrong))
                with self.assertRaises(ValueError): smoke.verify_receipt(data, pin, value, 'cdn-fetch')
            target.write_text(json.dumps(receipt)); (folder/'unexpected.part').touch()
            with self.assertRaises(ValueError): smoke.verify_receipt(data, pin, value, 'cdn-fetch')

    def draft(self, data):
        pin = smoke.select_pin(self.versions())
        fingerprint = 'd'*64
        path = data/'modrinth-packs'/f"{pin['project_id']}-{pin['version_id']}-{fingerprint}.mrpack"
        path.parent.mkdir()
        index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': pin['version_id'],
            'name': 'Modrinth '+pin['project_id'], 'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'},
            'files': [{'path': f"mods/mr-{pin['project_id']}-{pin['version_id']}.jar", 'fileSize': pin['size'],
                       'hashes': {'sha512': pin['sha512']}, 'downloads': [pin['url']]}]}
        raw = json.dumps(index).encode()
        with zipfile.ZipFile(path, 'w', compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr('modrinth.index.json', raw)
        discovery = {'project_id': pin['project_id'], 'version_id': pin['version_id'], 'metadata_sha256': fingerprint,
            'archive_path': str(path), 'archive_source_sha256': hashlib.sha256(len(raw).to_bytes(8, 'little')+raw+b'["modrinth.index.json"]').hexdigest(),
            'consent_checked': True, 'stale_pin_rejected': True, 'repeat_unchanged': True, 'no_jar_before_download': True}
        return pin, discovery, path

    def test_native_discovery_zip_is_independently_pinned_and_guards_are_mandatory(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve(); pin, discovery, path = self.draft(data)
            self.assertEqual(smoke.verify_draft(data, pin, discovery), hashlib.sha256(path.read_bytes()).hexdigest())
            for key, value in [('project_id', 'Other123'), ('version_id', 'Other123'), ('metadata_sha256', ''),
                               ('archive_path', str(data/'foreign.mrpack')), ('archive_source_sha256', 'a'*64),
                               ('consent_checked', False), ('stale_pin_rejected', False), ('repeat_unchanged', False), ('no_jar_before_download', False)]:
                altered = dict(discovery); altered[key] = value
                with self.assertRaises(ValueError, msg=key): smoke.verify_draft(data, pin, altered)
            with self.assertRaises(ValueError): smoke.verify_draft(data, pin, None)
            wrong_pin = dict(pin, size=101)
            with self.assertRaises(ValueError): smoke.verify_draft(data, wrong_pin, discovery)

    def test_native_draft_rejects_extra_files_archive_members_or_changed_index(self):
        for issue in ('extra', 'member', 'index', 'duplicate', 'large'):
            with self.subTest(issue=issue), tempfile.TemporaryDirectory() as tmp:
                data = Path(tmp).resolve(); pin, discovery, path = self.draft(data)
                if issue == 'extra': (path.parent/'staging.part').write_bytes(b'partial')
                elif issue == 'member':
                    with zipfile.ZipFile(path, 'a') as archive: archive.writestr('overrides/foreign', 'not allowed')
                elif issue == 'duplicate':
                    # A second index is forbidden even if it has identical content.
                    with zipfile.ZipFile(path, 'a') as archive: archive.writestr('modrinth.index.json', '{}')
                elif issue == 'large':
                    with zipfile.ZipFile(path, 'w') as archive: archive.writestr('modrinth.index.json', b'x'*(512*1024+1))
                else:
                    with zipfile.ZipFile(path, 'w') as archive: archive.writestr('modrinth.index.json', '{}')
                with self.assertRaises(ValueError): smoke.verify_draft(data, pin, discovery)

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


class FullContentOverrideCdnProofs(unittest.TestCase):
    def fixture(self, data):
        entries = [('modrinth.index.json', json.dumps({'name':'Live CDN download only','versionId':'v1'}).encode()), ('overrides/config/test.json', b'{"side":"common"}'), ('client-overrides/config/test.json', b'{"side":"client"}'), ('server-overrides/config/server.json', b'{}')]
        with zipfile.ZipFile(data/'download.mrpack','w') as archive:
            for name, raw in entries: archive.writestr(name,raw)
        raw = entries[2][1]
        file = {'path':'config/test.json','source':'client-overrides/config/test.json','size':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
        source = sorted([[name,len(raw),hashlib.sha256(raw).hexdigest()] for name, raw in entries])
        identity = hashlib.sha256(json.dumps([source,[file],1,1],separators=(',', ':')).encode()).hexdigest()
        return {'source_sha256':identity,'override_download_checked':True,'override_preview':{'source_sha256':identity,'name':'Live CDN download only','version':'v1','files':[file],'server_files':1,'client_replacements':1}}

    def test_full_archive_pin_precedence_and_no_install_are_independently_required(self):
        for issue in ['none','flag','index-pin','precedence','server','manifest','extracted','selected','installed']:
            with self.subTest(issue=issue), tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp).resolve();value=self.fixture(data)
                if issue=='flag': value['override_download_checked']=False
                if issue=='index-pin': value['source_sha256']='f'*64
                if issue=='precedence': value['override_preview']['files'][0]['source']='overrides/config/test.json'
                if issue=='server': value['override_preview']['server_files']=0
                if issue=='manifest': value['override_preview']['name']='Changed'
                if issue=='extracted': (data/'config').mkdir()
                if issue=='selected': (data/'selected-pack-instance.json').write_text('null')
                if issue=='installed': (data/'pack-instances').mkdir()
                if issue=='none': smoke.verify_override_sources(data,value)
                else:
                    with self.assertRaises(ValueError): smoke.verify_override_sources(data,value)

    def test_shadowed_common_server_and_index_bytes_are_bound_even_with_same_target(self):
        for target in ['modrinth.index.json','overrides/config/test.json','server-overrides/config/server.json']:
            with self.subTest(target=target), tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp).resolve();value=self.fixture(data)
                with zipfile.ZipFile(data/'download.mrpack') as archive: entries=[(e.filename,archive.read(e)) for e in archive.infolist()]
                with zipfile.ZipFile(data/'download.mrpack','w') as archive:
                    for name,raw in entries: archive.writestr(name, raw+b' ' if name==target else raw)
                with self.assertRaises(ValueError): smoke.verify_override_sources(data,value)
