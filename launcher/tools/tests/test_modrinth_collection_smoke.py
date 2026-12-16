"""Fixture/driver contracts only; live native evidence is produced separately in CI."""
import copy
import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

spec = importlib.util.spec_from_file_location('collection_smoke', Path(__file__).resolve().parents[1]/'modrinth-collection-smoke.py')
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


class CollectionContracts(unittest.TestCase):
    def raw(self, project, version):
        return {'id': version, 'project_id': project, 'version_type': 'release', 'version_number': 'v1+26.2', 'date_published': '2026-01-01',
                'game_versions': ['26.2'], 'loaders': ['fabric'], 'dependencies': [],
                'files': [{'primary': True, 'filename': 'mod+26.2.jar', 'size': 7, 'hashes': {'sha512': 'a'*128},
                           'url': f'https://cdn.modrinth.com/data/{project}/versions/{version}/mod%2B26.2.jar'}]}

    def pin(self):
        iris = self.raw(smoke.IRIS, 'VersionI'); sodium = self.raw(smoke.SODIUM, 'VersionS')
        iris['dependencies'] = [{'dependency_type': 'required', 'project_id': smoke.SODIUM, 'version_id': 'VersionS'},
                                {'dependency_type': 'required', 'project_id': smoke.FABRIC_API, 'version_id': None}]
        return smoke.fixture(smoke.normalize(iris, smoke.IRIS), smoke.normalize(sodium, smoke.SODIUM))

    def result(self, data, phase='collection-fetch'):
        def status(offline): return {'data_path': str(data), 'account': None, 'installed': None, 'settings': {'offline_mode': offline}}
        return {'phase': phase, 'metadata_only': True, 'portable_collection_ui':{**{k:True for k in smoke.PORTABLE_UI_CHECKS},'offline':phase=='collection-restore','id':'a'*64,'exported':{}}, 'saved_collection':{'guards_checked':True,'snapshot':{}}, 'saved_collection_ui':{**{k:True for k in smoke.SAVED_UI_CHECKS},'offline':phase=='collection-restore','session':[[smoke.SODIUM,'VersionS'],[smoke.IRIS,'VersionI']]}, 'initial': status(phase == 'collection-restore'), 'status': status(True),
                'suggestions_ui':{'projects':[smoke.SODIUM,smoke.IRIS],'disabled_without_consent':True,'offline_blocked':phase=='collection-restore','results':[{'project_id':project,'versions':['Version1'],'license':'License: LGPL','selected_version':''} for project in [smoke.SODIUM,smoke.IRIS]] if phase=='collection-fetch' else []},
                'checks': {k: True for k in smoke.CHECKS} if phase == 'collection-fetch' else None,
                'offline_commands_blocked': 12 if phase == 'collection-restore' else 0}

    def archive(self, data):
        pin = self.pin(); path = data/'modrinth-packs'/f"selection-{pin['set_sha256']}.mrpack"; path.parent.mkdir()
        files = [{'path': f"mods/mr-{p['metadata']['project_id']}-{p['metadata']['id']}.jar", 'fileSize': 7, 'hashes': {'sha512': 'a'*128}, 'downloads': [p['metadata']['url']]} for p in pin['pins']]
        index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': 'set-'+pin['set_sha256'][:16], 'name': 'Modrinth-Sammlung',
                 'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'}, 'files': files}
        raw = smoke.canonical(index)
        with zipfile.ZipFile(path, 'w', compression=zipfile.ZIP_DEFLATED) as archive: archive.writestr('modrinth.index.json', raw)
        value = self.result(data); value.update(archive_path=str(path), managed_dependencies=['Fabric API (Nova)'],
            archive_source_sha256=hashlib.sha256(len(raw).to_bytes(8, 'little')+raw+b'["modrinth.index.json"]').hexdigest())
        return pin, value, path

    def test_fixture_pins_both_projects_entire_metadata_and_dependency_order(self):
        pin = self.pin(); self.assertTrue(pin['managed_api'])
        self.assertEqual([p['metadata']['project_id'] for p in pin['pins']], sorted([smoke.IRIS, smoke.SODIUM]))
        for p in pin['pins']: self.assertEqual(p['source_sha256'], hashlib.sha256(smoke.canonical(p['metadata'])).hexdigest())
        self.assertEqual(pin['set_sha256'], hashlib.sha256(smoke.canonical([p['metadata'] for p in pin['pins']])).hexdigest())
        iris, sodium = [next(p['metadata'] for p in pin['pins'] if p['metadata']['project_id'] == project) for project in [smoke.IRIS, smoke.SODIUM]]
        changed = copy.deepcopy(sodium); changed['id'] = 'WrongVer'
        with self.assertRaises(ValueError): smoke.fixture(iris, changed)
        changed = copy.deepcopy(iris); changed['dependencies'] = []
        with self.assertRaises(ValueError): smoke.fixture(changed, sodium)

    def test_exact_sodium_version_is_fetched_without_jar_or_latest_fallback(self):
        iris = self.raw(smoke.IRIS, 'VersionI'); sodium = self.raw(smoke.SODIUM, 'VersionS')
        iris['dependencies'] = [{'dependency_type': 'required', 'project_id': smoke.SODIUM, 'version_id': 'VersionS'}]
        with patch.object(smoke, 'get', side_effect=[[iris], sodium]) as fetch:
            pin = smoke.fetch_fixture()
            self.assertEqual(len(pin['pins']), 2)
            self.assertEqual(fetch.call_args_list[1].args, ('version/VersionS',))
            self.assertTrue(all(not call.args[0].endswith('.jar') for call in fetch.call_args_list))

    def test_unsupported_metadata_conflicts_and_unresolved_dependencies_never_fall_back(self):
        for key, value in [('version_type', 'beta'), ('game_versions', ['26.3']), ('loaders', ['neoforge']), ('project_id', 'Other123')]:
            raw = self.raw(smoke.IRIS, 'VersionI'); raw[key] = value
            with self.assertRaises(ValueError): smoke.normalize(raw, smoke.IRIS)
        for field, value in [('url', 'https://evil.test/a.jar'), ('filename', '../bad.jar'), ('size', True), ('hashes', {'sha512': 'bad'})]:
            raw = self.raw(smoke.IRIS, 'VersionI'); raw['files'][0][field] = value
            with self.assertRaises(ValueError): smoke.normalize(raw, smoke.IRIS)
        pin = self.pin(); iris, sodium = [next(p['metadata'] for p in pin['pins'] if p['metadata']['project_id'] == project) for project in [smoke.IRIS, smoke.SODIUM]]
        for kind, project in [('required', 'Absent12'), ('incompatible', smoke.SODIUM), ('embedded', smoke.SODIUM)]:
            changed = copy.deepcopy(iris); changed['dependencies'].append({'kind': kind, 'project_id': project, 'version_id': None})
            with self.assertRaises(ValueError): smoke.fixture(changed, sodium)
        with self.assertRaises(ValueError): smoke.latest([], smoke.IRIS)

    def test_native_flags_offline_guards_accounts_and_roots_are_mandatory(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()
            for phase in ('collection-fetch', 'collection-restore'):
                smoke.validate(self.result(data, phase), phase, data)
                for alter in [lambda v: v.update(metadata_only=False), lambda v: v.update(offline_commands_blocked=3),
                              lambda v: v['status'].update(account={'name': 'bad'}), lambda v: v['status'].update(installed={}),
                              lambda v: v['status'].update(data_path=str(data/'foreign'))]:
                    value = self.result(data, phase); alter(value)
                    with self.assertRaises(ValueError): smoke.validate(value, phase, data)
            for flag in smoke.CHECKS:
                value = self.result(data); value['checks'][flag] = False
                with self.assertRaises(ValueError): smoke.validate(value, 'collection-fetch', data)
            value = self.result(data, 'collection-restore'); value['checks'] = {k: True for k in smoke.CHECKS}
            with self.assertRaises(ValueError): smoke.validate(value, 'collection-restore', data)

    def test_disk_verifier_requires_exact_two_file_index_hash_and_empty_mod_directory(self):
        for problem in ('none', 'index', 'extra-zip', 'extra-draft', 'jar', 'staging', 'active', 'fingerprint', 'managed', 'path'):
            with self.subTest(problem=problem), tempfile.TemporaryDirectory() as tmp:
                data = Path(tmp).resolve(); pin, value, path = self.archive(data)
                if problem == 'none':
                    self.assertEqual(smoke.verify_disk(data, pin, value), hashlib.sha256(path.read_bytes()).hexdigest()); continue
                if problem == 'index':
                    with zipfile.ZipFile(path, 'w') as archive: archive.writestr('modrinth.index.json', '{}')
                elif problem == 'extra-zip':
                    with zipfile.ZipFile(path, 'a') as archive: archive.writestr('overrides/foreign', 'bad')
                elif problem == 'extra-draft': (path.parent/'foreign.mrpack').write_bytes(b'bad')
                elif problem == 'jar': (data/'unexpected.jar').write_bytes(b'bad')
                elif problem == 'staging': (data/'staging.part').write_bytes(b'bad')
                elif problem == 'active': (data/'active-modpack.json').write_text('{"mods":[{}]}')
                elif problem == 'fingerprint': value['archive_source_sha256'] = 'b'*64
                elif problem == 'managed': value['managed_dependencies'] = []
                else: value['archive_path'] = str(data/'foreign.mrpack')
                with self.assertRaises(ValueError): smoke.verify_disk(data, pin, value)

    def test_existing_data_is_refused_and_marker_is_byte_exact_before_network(self):
        with tempfile.TemporaryDirectory() as tmp, patch.object(smoke, 'fetch_fixture') as fetch:
            root = Path(tmp); binary = root/'app'; binary.touch()
            with self.assertRaises(FileExistsError): smoke.run(binary, root)
            fetch.assert_not_called(); fetch.side_effect = ValueError('stop before metadata')
            with self.assertRaisesRegex(ValueError, 'stop before metadata'): smoke.run(binary, root/'fresh')
            self.assertEqual((root/'fresh/collection-smoke-owned.txt').read_bytes(), smoke.OWNER)


class SuggestionUIProofs(unittest.TestCase):
    def test_refuses_hidden_consent_missing_projects_versions_license_or_automatic_choice(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp).resolve()
            for change in [lambda u:u.update(disabled_without_consent=False),lambda u:u.update(projects=[]),lambda u:u.update(offline_blocked=True),lambda u:u.update(results=[]),lambda u:u['results'][0].update(selected_version='Version1'),lambda u:u['results'][0].update(project_id='Wrong123'),lambda u:u['results'][0].update(license=''),lambda u:u['results'][0].update(versions=['../bad']),lambda u:u['results'][0].update(versions=['Version1']*2)]:
                value=CollectionContracts().result(data);change(value['suggestions_ui'])
                with self.assertRaises(ValueError): smoke.validate(value,'collection-fetch',data)

    def test_offline_restart_does_not_invent_network_results(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp).resolve();value=CollectionContracts().result(data,'collection-restore')
            smoke.validate(value,'collection-restore',data)
            value['suggestions_ui']['results']=[{'project_id':smoke.SODIUM}]
            with self.assertRaises(ValueError): smoke.validate(value,'collection-restore',data)


class SavedCollectionProofs(unittest.TestCase):
    def fixture(self,data):
        pin=CollectionContracts().pin()
        expected={'schema':1,'name':'Native saved pins','selections':[{'project_id':p['metadata']['project_id'],'version_id':p['metadata']['id'],'source_sha256':p['source_sha256']} for p in pin['pins']]}
        raw=smoke.canonical(expected);identity=hashlib.sha256(raw).hexdigest();folder=data/'modrinth-collections';folder.mkdir()
        (folder/(identity+'.json')).write_bytes(raw);(folder/('0'*64+'.json')).write_bytes(b'broken saved pins')
        proof={'id':identity,'snapshot':expected,'guards_checked':True,'entries':[{'id':identity,'name':'Native saved pins','count':2,'issue':None},{'id':'0'*64,'name':None,'count':None,'issue':'Damaged'}]}
        return pin,{'portable_collection_ui':{'id':identity,'exported':copy.deepcopy(expected),'session_before':[[s['project_id'],s['version_id']] for s in expected['selections'][1:]],'session_after':[[s['project_id'],s['version_id']] for s in expected['selections'][1:]]},'saved_collection':proof,'saved_collection_ui':{'session':[[s['project_id'],s['version_id']] for s in expected['selections']]}},folder,identity

    def test_independent_immutable_identity_pin_bytes_and_damaged_entry_diagnosis(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp);pin,value,_,identity=self.fixture(data)
            self.assertEqual(smoke.verify_saved_collection(data,pin,value),identity)
            smoke.verify_saved_collection(data,pin,json.loads(json.dumps(value,sort_keys=True)))

    def test_changed_pins_receipts_inventory_or_automatic_damage_repair_are_rejected(self):
        for issue in ['id','pins','file','damage','inventory','extra','guards']:
            with self.subTest(issue=issue),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);pin,value,folder,identity=self.fixture(data)
                if issue=='id': value['saved_collection']['id']='f'*64
                if issue=='pins': value['saved_collection']['snapshot']['selections'][0]['source_sha256']='0'*64
                if issue=='file': (folder/(identity+'.json')).write_bytes(b'changed')
                if issue=='damage': (folder/('0'*64+'.json')).write_bytes(b'repaired')
                if issue=='inventory': value['saved_collection']['entries']=[]
                if issue=='extra': (folder/'extra.json').touch()
                if issue=='guards':
                    value=CollectionContracts().result(data);value['saved_collection']['guards_checked']=False
                    with self.assertRaises(ValueError): smoke.validate(value,'collection-fetch',data)
                    continue
                with self.assertRaises(ValueError): smoke.verify_saved_collection(data,pin,value)


class SavedCollectionUIProofs(unittest.TestCase):
    def test_each_rendered_confirmation_cancel_and_metadata_guard_is_required(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp).resolve()
            for phase in ['collection-fetch','collection-restore']:
                for key in smoke.SAVED_UI_CHECKS:
                    for missing in [True,False]:
                        value=CollectionContracts().result(data,phase)
                        if missing: del value['saved_collection_ui'][key]
                        else: value['saved_collection_ui'][key]=False
                        with self.subTest(phase=phase,key=key,missing=missing),self.assertRaises(ValueError): smoke.validate(value,phase,data)
                for session in [None,[],[['AANobbMI']],[[True,'VersionS'],['YL57xq9U','VersionI']]]:
                    value=CollectionContracts().result(data,phase);value['saved_collection_ui']['session']=session
                    with self.assertRaises(ValueError): smoke.validate(value,phase,data)
                value=CollectionContracts().result(data,phase);value['saved_collection_ui']['offline']=phase!='collection-restore'
                with self.assertRaises(ValueError): smoke.validate(value,phase,data)

    def test_rendered_session_is_bound_to_independently_pinned_versions(self):
        for session in [[['AANobbMI','WrongVer'],['YL57xq9U','VersionI']], [['AANobbMI','VersionS']]*2, [['YL57xq9U','VersionI'],['AANobbMI','VersionS']]]:
            with tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);pin,value,_,_=SavedCollectionProofs().fixture(data)
                value['saved_collection_ui']['session']=session
                with self.assertRaises(ValueError): smoke.verify_saved_collection(data,pin,value)


class PortableCollectionUIProofs(unittest.TestCase):
    def test_requires_native_preview_cancel_edit_and_confirmation_evidence_in_both_phases(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp).resolve()
            for phase in ['collection-fetch','collection-restore']:
                for key in smoke.PORTABLE_UI_CHECKS:
                    value=CollectionContracts().result(data,phase);value['portable_collection_ui'][key]=False
                    with self.subTest(phase=phase,key=key),self.assertRaises(ValueError): smoke.validate(value,phase,data)
                for key,changed in [('offline',phase!='collection-restore'),('id','../escape'),('exported',None)]:
                    value=CollectionContracts().result(data,phase);value['portable_collection_ui'][key]=changed
                    with self.assertRaises(ValueError): smoke.validate(value,phase,data)

    def test_export_content_identity_and_no_enriched_metadata_are_bound_to_independent_pins(self):
        for issue in ['pin','id','consent','license','session']:
            with tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);pin,value,_,_=SavedCollectionProofs().fixture(data)
                portable=value['portable_collection_ui']
                if issue=='pin': portable['exported']['selections'][0]['version_id']='Changed1'
                if issue=='id': portable['id']='f'*64
                if issue=='consent': portable['exported']['consent']=True
                if issue=='license': portable['exported']['selections'][0]['license']='trusted'
                if issue=='session': portable['session_after']=[[s['project_id'],s['version_id']] for s in portable['exported']['selections']]
                with self.assertRaises(ValueError): smoke.verify_saved_collection(data,pin,value)
