import copy
import importlib.util
import hashlib
import json
import zipfile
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
        value = {'removed_process_scan_checked':True,'instance_dependencies_checked':True,'dependencies_checked':True,'phase': phase, 'local_profile_checked': True, 'modpack_checked': True, 'library_checked': True, 'mrpack_checked': True, 'download_guards_checked': True, 'overrides_checked': True, 'instances_checked': True, 'optional_checked': True, 'plain_checked': True, 'recovery_checked': True, 'archive_checked': True, 'offline_commands_blocked': 12, 'invalid_settings_rejected': 2 if phase == 'fresh' else 0,
                'initial': status(before_ram, before_offline), 'status': status(after_ram, after_offline)}
        if phase == 'restore': value['initial']['account'] = {'name': 'Local_Nova', 'microsoft': False}
        if phase != 'cli': value['status']['account'] = {'name': 'Local_Nova' if phase == 'fresh' else 'SessionOnly', 'microsoft': False}
        return value

    def test_accepts_only_expected_fresh_restore_and_cli_status(self):
        with tempfile.TemporaryDirectory() as d:
            data = Path(d).resolve()
            for phase in smoke.PHASES: smoke.validate(self.result(phase, data), phase, data)
            for change in [lambda v: v.update(removed_process_scan_checked=False),
                           lambda v: v.pop('removed_process_scan_checked'),
                           lambda v: v.update(offline_commands_blocked=0),
                           lambda v: v.update(modpack_checked=False),
                           lambda v: v.update(library_checked=False),
                           lambda v: v.update(mrpack_checked=False),
                           lambda v: v.update(download_guards_checked=False),
                           lambda v: v.update(overrides_checked=False),
                           lambda v: v.update(instances_checked=False),
                           lambda v: v.update(optional_checked=False),
                           lambda v: v.update(plain_checked=False),
                           lambda v: v.update(recovery_checked=False),
                           lambda v: v.update(archive_checked=False),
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


class OverridePreparationProofs(unittest.TestCase):
    def fixture(self, data):
        entries = [('modrinth.index.json', b'{}'), ('overrides/config/test.json', b'{"side":"common"}'), ('client-overrides/config/test.json', b'{"side":"client"}'), ('server-overrides/config/server.json', b'{}')]
        with zipfile.ZipFile(data/'import-overrides.mrpack', 'w') as archive:
            for name, content in entries: archive.writestr(name, content)
        raw = b'{"side":"client"}'
        file = {'path': 'config/test.json', 'source': 'client-overrides/config/test.json', 'size': len(raw), 'sha256': hashlib.sha256(raw).hexdigest()}
        source = sorted([[name, len(content), hashlib.sha256(content).hexdigest()] for name, content in entries])
        pin = hashlib.sha256(json.dumps([source, [file], 1, 1], separators=(',', ':')).encode()).hexdigest()
        plan = {'source_sha256': pin, 'name': 'Native Smoke Pack', 'version': 'native-1', 'files': [file], 'server_files': 1, 'client_replacements': 1}
        target = data/'pack-preparations'/pin; (target/'files/config').mkdir(parents=True)
        (target/'files/config/test.json').write_bytes(raw);(target/'preparation.json').write_text(json.dumps(plan))
        return {'directory': str(target), 'preview': plan}, target

    def test_independent_pin_payload_and_manifest_proof(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve(); prepared, target = self.fixture(data)
            smoke.verify_preparation(data, prepared)
            for alter in [lambda p: p.update(directory=str(data/'elsewhere')), lambda p: p['preview'].update(server_files=0), lambda p: p['preview']['files'][0].update(source='overrides/config/test.json')]:
                bad = copy.deepcopy(prepared);alter(bad)
                with self.assertRaises(ValueError): smoke.verify_preparation(data, bad)
            with zipfile.ZipFile(data/'import-overrides.mrpack', 'a') as archive: archive.writestr('overrides/config/extra.json', '{}')
            with self.assertRaises(ValueError): smoke.verify_preparation(data, prepared)

    def test_changed_missing_extra_payloads_or_active_instance_copy_are_not_accepted(self):
        for issue in ('changed','missing','extra','active'):
            with self.subTest(issue=issue), tempfile.TemporaryDirectory() as tmp:
                data = Path(tmp).resolve();prepared,target = self.fixture(data)
                if issue == 'changed': (target/'files/config/test.json').write_bytes(b'foreign')
                elif issue == 'missing': (target/'preparation.json').unlink()
                elif issue == 'extra': (target/'unexpected').touch()
                else: (data/'instances/default/config').mkdir(parents=True)
                with self.assertRaises((ValueError, FileNotFoundError)): smoke.verify_preparation(data, prepared)

    def test_native_fixture_contains_symlink_rejection_without_mutating_normal_data(self):
        root = Path(__file__).resolve().parents[3]
        helper = (root/'launcher/tools/native-smoke.py').read_text()
        self.assertIn('0o120777 << 16', helper)
        self.assertIn('verify_preparation(data', helper)
        script = (root/'launcher/crates/launcher/src/nova/native-smoke.js').read_text()
        for marker in ['nova_mrpack_overrides_preview', 'nova_mrpack_overrides_prepare', 'override-symlink', 'overrides_checked: true']:
            self.assertIn(marker, script)


class InstanceInstallationProofs(unittest.TestCase):
    def installation(self, data):
        prepared, _ = OverridePreparationProofs.fixture(self, data)
        # Use a real independently checkable required local mod in this proof fixture.
        jar = b'local-jar-fixture'
        mods = data/'custom-mods/26.2';mods.mkdir(parents=True)
        (mods/'Smoke-Extra.jar').write_bytes(jar)
        # Existing preparation pin is deliberately checked separately by verify_preparation.
        # verify_instance crosschecks this saved seed plan and index-derived pack name.
        with zipfile.ZipFile(data/'import-overrides.mrpack') as archive:
            content = [(e.filename, archive.read(e)) for e in archive.infolist()]
        with zipfile.ZipFile(data/'import-overrides.mrpack', 'w') as archive:
            for name, payload in content:
                archive.writestr(name, json.dumps({'name':'Native Smoke Pack'}) if name == 'modrinth.index.json' else payload)
        plan = {'schema': 1, 'overrides': prepared['preview'], 'pack': {'schema':1, 'name':'Native Smoke Pack', 'minecraft':'26.2', 'loader':'fabric', 'mods':[{'file':'Smoke-Extra.jar','sha256':hashlib.sha256(jar).hexdigest(),'size':len(jar)}]}}
        identity = hashlib.sha256(json.dumps(plan,separators=(',', ':')).encode()).hexdigest()
        target=data/'pack-instances'/identity
        (target/'game/config').mkdir(parents=True);(target/'game/config/test.json').write_bytes(b'{"side":"client"}')
        (target/'custom-mods/26.2').mkdir(parents=True);(target/'custom-mods/26.2/Smoke-Extra.jar').write_bytes(jar)
        (target/'installation.json').write_text(json.dumps(plan))
        (data/'selected-pack-instance.json').write_text(json.dumps(identity))
        entry={'id':identity,'name':plan['pack']['name'],'directory':str(target/'game')}
        return entry,plan,target

    def test_copied_bytes_identity_tree_and_selection_are_checked(self):
        for issue in ['none','jar','seed','extra','selection','descriptor','path']:
            with self.subTest(issue=issue), tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp).resolve();entry,plan,target=self.installation(data)
                if issue=='jar': (target/'custom-mods/26.2/Smoke-Extra.jar').write_bytes(b'bad')
                if issue=='seed': (target/'game/config/test.json').write_bytes(b'bad')
                if issue=='extra': (target/'extra').write_bytes(b'bad')
                if issue=='selection': (data/'selected-pack-instance.json').write_text('null')
                if issue=='descriptor': (target/'installation.json').write_text('{}')
                if issue=='path': entry['directory']=str(data/'instances/default')
                if issue=='none':
                    smoke.verify_instance(data,entry,plan,'fresh')
                    smoke.verify_instance(data,entry,json.loads(json.dumps(plan,sort_keys=True)),'fresh')
                else:
                    with self.assertRaises(ValueError): smoke.verify_instance(data,entry,plan,'fresh')


class OptionalInstanceProofs(unittest.TestCase):
    def fixture(self, data):
        original=data/'custom-mods/26.2';original.mkdir(parents=True)
        files=[];mods=[]
        for name in ['Smoke-Extra.jar','Optional-Local.jar']:
            raw=('fixture-'+name).encode();(original/name).write_bytes(raw)
            item={'path':'mods/'+name,'fileSize':len(raw),'hashes':{'sha512':hashlib.sha512(raw).hexdigest()}}
            if name=='Optional-Local.jar': item['env']={'client':'optional','server':'unsupported'}
            files.append(item);mods.append({'file':name,'sha256':hashlib.sha256(raw).hexdigest(),'size':len(raw)})
        index={'name':'Native Optional Pack','versionId':'native-1','files':files}
        raw=json.dumps(index).encode();seed=b'{"optional":true}'
        entries=[('modrinth.index.json',raw),('overrides/config/optional.json',seed)]
        with zipfile.ZipFile(data/'import-options.mrpack','w') as archive:
            for name,content in entries: archive.writestr(name,content)
        file={'path':'config/optional.json','source':'overrides/config/optional.json','size':len(seed),'sha256':hashlib.sha256(seed).hexdigest()}
        source=sorted([[name,len(raw),hashlib.sha256(raw).hexdigest()] for name,raw in entries])
        content_pin=hashlib.sha256(json.dumps([source,[file],0,0],separators=(',', ':')).encode()).hexdigest()
        plan={'schema':1,'overrides':{'source_sha256':content_pin,'name':index['name'],'version':index['versionId'],'files':[file],'server_files':0,'client_replacements':0},'pack':{'schema':1,'name':index['name'],'minecraft':'26.2','loader':'fabric','mods':mods}}
        identity=smoke.plan_identity(plan);target=data/'pack-instances'/identity
        (target/'game/config').mkdir(parents=True);(target/'game/config/optional.json').write_bytes(seed)
        (target/'custom-mods/26.2').mkdir(parents=True)
        for name in ['Smoke-Extra.jar','Optional-Local.jar']: (target/'custom-mods/26.2'/name).write_bytes((original/name).read_bytes())
        (target/'installation.json').write_text(json.dumps(plan))
        return {'id':identity,'name':index['name'],'directory':str(target/'game')},{'plan':plan,'plan_sha256':identity,'optional_files':['Optional-Local.jar']},target

    def test_optional_bytes_descriptor_plan_and_selected_subset_are_independently_checked(self):
        for issue in ['none','plan-pin','choice','copy','seed','extra','descriptor','path']:
            with self.subTest(issue=issue), tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp).resolve();entry,choice,target=self.fixture(data)
                if issue=='plan-pin': choice['plan_sha256']='f'*64
                if issue=='choice': choice['optional_files']=[]
                if issue=='copy': (target/'custom-mods/26.2/Optional-Local.jar').write_bytes(b'bad')
                if issue=='seed': (target/'game/config/optional.json').write_bytes(b'bad')
                if issue=='extra': (target/'custom-mods/26.2/Protected.jar').write_bytes(b'bad')
                if issue=='descriptor': (target/'installation.json').write_text('{}')
                if issue=='path': entry['directory']=str(data/'instances/default')
                if issue=='none':
                    smoke.verify_optional_instance(data,entry,choice)
                    smoke.verify_optional_instance(data,entry,json.loads(json.dumps(choice,sort_keys=True)))
                else:
                    with self.assertRaises(ValueError): smoke.verify_optional_instance(data,entry,choice)


class PlainInstanceInstallationProofs(unittest.TestCase):
    def fixture(self,data):
        jar=b'plain-jar-fixture';mods=data/'custom-mods/26.2';mods.mkdir(parents=True);(mods/'Smoke-Extra.jar').write_bytes(jar)
        index={'name':'Native Plain Pack','versionId':'native-1','files':[{'path':'mods/Smoke-Extra.jar','fileSize':len(jar),'hashes':{'sha512':hashlib.sha512(jar).hexdigest()}}]}
        raw=json.dumps(index).encode()
        with zipfile.ZipFile(data/'import-plain.mrpack','w') as archive: archive.writestr('modrinth.index.json',raw)
        pin=hashlib.sha256(json.dumps([[['modrinth.index.json',len(raw),hashlib.sha256(raw).hexdigest()]],[],0,0],separators=(',', ':')).encode()).hexdigest()
        plan={'schema':1,'overrides':{'source_sha256':pin,'name':index['name'],'version':index['versionId'],'files':[],'server_files':0,'client_replacements':0},'pack':{'schema':1,'name':index['name'],'minecraft':'26.2','loader':'fabric','mods':[{'file':'Smoke-Extra.jar','sha256':hashlib.sha256(jar).hexdigest(),'size':len(jar)}]}}
        identity=smoke.plan_identity(plan);target=data/'pack-instances'/identity;(target/'game').mkdir(parents=True)
        (target/'custom-mods/26.2').mkdir(parents=True);(target/'custom-mods/26.2/Smoke-Extra.jar').write_bytes(jar)
        (target/'installation.json').write_text(json.dumps(plan))
        return {'id':identity,'name':index['name'],'directory':str(target/'game')},{'plan':plan,'plan_sha256':identity,'optional_files':[]},target

    def test_plain_independent_archive_pin_plan_copy_and_empty_game_proof(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp).resolve();entry,choice,_=self.fixture(data)
            smoke.verify_plain_instance(data,entry,choice)
            smoke.verify_plain_instance(data,entry,json.loads(json.dumps(choice,sort_keys=True)))

    def test_plain_proof_rejects_invented_seeds_changed_pin_copy_descriptor_and_archive(self):
        for issue in ['game','missing-game','copy','descriptor','archive','choice','pin','path']:
            with self.subTest(issue=issue),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp).resolve();entry,choice,target=self.fixture(data)
                if issue=='game': (target/'game/invented-seed.txt').touch()
                if issue=='missing-game': (target/'game').rmdir()
                if issue=='copy': (target/'custom-mods/26.2/Smoke-Extra.jar').write_bytes(b'bad')
                if issue=='descriptor': (target/'installation.json').write_text('{}')
                if issue=='archive':
                    with zipfile.ZipFile(data/'import-plain.mrpack','a') as archive: archive.writestr('overrides/config/a.json','{}')
                if issue=='choice': choice['optional_files']=['Optional.jar']
                if issue=='pin': choice['plan']['overrides']['source_sha256']='0'*64
                if issue=='path': entry['directory']=str(data/'instances/default')
                with self.assertRaises(ValueError): smoke.verify_plain_instance(data,entry,choice)


class CatalogRecoveryProofs(unittest.TestCase):
    def fixture(self, data, phase):
        identity='a'*64;healthy=[{'id':identity,'name':'Healthy','directory':'unused'}, {'id':'b'*64}, {'id':'c'*64}]
        issues=[{'id':'0'*64,'message':'Incomplete instance'}]
        before={'selected':None if phase=='fresh' else '0'*64 if phase=='restore' else identity,'selection_error':'Invalid selection' if phase!='cli' else None,'issues':issues,'entries':[] if phase=='fresh' else healthy[:2] if phase=='restore' else healthy}
        after=dict(before,selected=None if phase=='fresh' else identity,selection_error=None)
        final=dict(after,selected=None if phase=='cli' else identity,entries=healthy[:2] if phase=='fresh' else healthy)
        broken=data/'pack-instances'/('0'*64);broken.mkdir(parents=True);(broken/'keep.txt').write_bytes(b'incomplete fixture must remain unchanged')
        return {'installed_instance':{'id':identity},'recovery_before':before,'recovery_after':after,'recovery_final':final},broken

    def test_recovery_diagnostics_explicit_choice_and_preserved_damage_are_independent(self):
        for phase in smoke.PHASES:
            with self.subTest(phase=phase),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);value,_=self.fixture(data,phase);smoke.verify_recovery(data,value,phase)

    def test_hidden_damage_fallback_lost_healthy_packs_and_automatic_repair_are_rejected(self):
        for issue in ['hidden','fallback','healthy','blocked','reset','repair','delete']:
            with self.subTest(issue=issue),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);value,broken=self.fixture(data,'restore')
                if issue=='hidden': value['recovery_before']['issues']=[]
                if issue=='fallback': value['recovery_before']['selection_error']=None
                if issue=='healthy': value['recovery_after']['entries']=[]
                if issue=='blocked': value['recovery_after']['selection_error']='Still blocked'
                if issue=='reset': value['recovery_after']['selected']=None
                if issue=='repair': (broken/'installation.json').write_text('{}')
                if issue=='delete': (broken/'keep.txt').write_bytes(b'changed')
                with self.assertRaises(ValueError): smoke.verify_recovery(data,value,'restore')


class InstanceArchiveProofs(unittest.TestCase):
    def fixture(self,data,phase):
        id='a'*64;entry={'id':id,'name':'Native Optional Pack','directory':str(data/'archived-pack-instances'/id/'game')}
        healthy=[{'id':'b'*64},{'id':'c'*64}];optional={'id':id};selected='b'*64
        folder=data/'archived-pack-instances';folder.mkdir()
        if phase=='fresh': (folder/id).mkdir()
        else:
            world=data/'pack-instances'/id/'game/saves/archive-world/sentinel.txt';world.parent.mkdir(parents=True);world.write_bytes(b'preserved mutable archive world')
        start={'archived':[entry] if phase=='restore' else [],'archive_issues':[]}
        before={'entries':healthy+[optional],'archived':[],'selected':selected}
        moved={'entries':healthy,'archived':[entry],'selected':selected}
        final=dict(moved if phase=='fresh' else before,archive_issues=[])
        return {'optional_instance':optional,'archive_entry':entry,'archive_start':start,'archive_before':before,'archive_moved':moved,'archive_final':final}

    def test_archive_identity_catalog_selection_and_persisted_paths_are_checked(self):
        for phase in smoke.PHASES:
            with self.subTest(phase=phase),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);value=self.fixture(data,phase);smoke.verify_archive(data,value,phase)

    def test_archive_proof_rejects_implicit_selection_missing_archive_and_duplicate_source(self):
        for issue in ['path','selection','missing','duplicate','extra']:
            with self.subTest(issue=issue),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);value=self.fixture(data,'fresh')
                if issue=='path': value['archive_entry']['directory']='wrong'
                if issue=='selection': value['archive_final']['selected']='a'*64
                if issue=='missing': value['archive_moved']['archived']=[]
                if issue=='duplicate': (data/'pack-instances'/('a'*64)).mkdir(parents=True)
                if issue=='extra': (data/'archived-pack-instances/foreign').touch()
                with self.assertRaises(ValueError): smoke.verify_archive(data,value,'fresh')

    def test_archived_mutable_world_bytes_mods_and_descriptor_are_independently_verified(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp).resolve();entry,choice,target=OptionalInstanceProofs.fixture(self,data)
            archive=data/'archived-pack-instances'/entry['id'];archive.parent.mkdir();target.rename(archive)
            world=archive/'game/saves/archive-world/sentinel.txt';world.parent.mkdir(parents=True);world.write_bytes(b'preserved mutable archive world')
            entry['directory']=str(archive/'game')
            smoke.verify_optional_instance(data,entry,choice,archived=True,mutable_world=True)
            world.write_bytes(b'changed')
            with self.assertRaises(ValueError): smoke.verify_optional_instance(data,entry,choice,archived=True,mutable_world=True)


class DependencyReportEvidence(unittest.TestCase):
    def fixture(self,nonempty=True):
        artifact={'file':'Smoke-Extra.jar','sha256':'a'*64,'size':7}
        pack={'schema':1,'name':'Diagnostic','minecraft':'26.2','loader':'fabric','mods':[artifact] if nonempty else []}
        report={'scope':'saved_standard_selection','selection_sha256':hashlib.sha256(json.dumps(pack,separators=(',',':')).encode()).hexdigest(),'pack_name':'Diagnostic','target_versions':{'java':'25','minecraft':'26.2','fabricloader':'0.19.3'},'mods':[{'file':'Smoke-Extra.jar','id':'nova_smoke_extra','version':'1.0-rc.2+smoke.7','aliases':[],'nested_jars':0}] if nonempty else [],'relations':[], 'version_mismatches':int(nonempty),'declared_breaks':int(nonempty),'conflict_hints':int(nonempty),'unresolved':2 if nonempty else 0}
        rows=[('breaks','nova_smoke_extra','=1.x','selected','Smoke-Extra.jar','1.0-rc.2+smoke.7','matches','declared_break'),('conflicts','nova_smoke_extra','1.X','selected','Smoke-Extra.jar','1.0-rc.2+smoke.7','matches','conflict_hint'),('depends','absent_mod','*','not_listed',None,None,'unknown','unresolved'),('depends','fabric-api','*','managed_unverified',None,None,'unknown','unresolved'),('depends','fabricloader','^0.18','target_runtime',None,'0.19.3','matches','satisfied_subset'),('depends','java','>=99','target_runtime',None,'25','does_not_match','version_mismatch'),('depends','minecraft','~26.2','target_runtime',None,'26.2','matches','satisfied_subset'),('recommends','java','~25.1','target_runtime',None,'25','does_not_match','advisory'),('suggests','minecraft','26.x','target_runtime',None,'26.2','matches','advisory')]
        if nonempty:
            for kind,target,req,presence,file,version,matched,assessment in rows:
                report['relations'].append({'file':'Smoke-Extra.jar','kind':kind,'target':target,'requirements':[req],'presence':presence,'provider_file':file,'provider_version':version,'version_match':matched,'assessment':assessment})
            report['relations'].append({'file':'Smoke-Extra.jar','kind':'depends','target':'nova_smoke_extra','requirements':['2','>=1.0-rc.1 <1.0'],'presence':'selected','provider_file':'Smoke-Extra.jar','provider_version':'1.0-rc.2+smoke.7','version_match':'matches','assessment':'satisfied_subset'})
            for kind,req,matched in [('recommends','=1.0','does_not_match'),('suggests','=1.0-rc.2+other','matches')]:
                report['relations'].append({'file':'Smoke-Extra.jar','kind':kind,'target':'nova_smoke_extra','requirements':[req],'presence':'selected','provider_file':'Smoke-Extra.jar','provider_version':'1.0-rc.2+smoke.7','version_match':matched,'assessment':'advisory'})
            report['relations'].sort(key=lambda row:(row['file'],row['kind'],row['target']))
        return {'dependencies':report},pack

    def test_saved_manifest_pin_and_all_declared_rows_are_independently_bound(self):
        for nonempty in [True,False]:
            value,pack=self.fixture(nonempty);smoke.verify_dependencies(value,pack)
            # Transport key order is not typed manifest order.
            value=json.loads(json.dumps(value,sort_keys=True));smoke.verify_dependencies(value,pack)

    def test_wrong_targets_hash_invented_compatibility_missing_rows_or_wrong_scope_fail(self):
        for issue in ['hash','target','scope','count','unknown','rows','provider','artifact']:
            value,pack=self.fixture();report=value['dependencies']
            if issue=='hash': report['selection_sha256']='0'*64
            if issue=='target': report['target_versions']['java']='99'
            if issue=='scope': report['scope']='all_game_mods'
            if issue=='count': report['unresolved']=0
            if issue=='unknown': report['relations'][2]['assessment']='satisfied_subset'
            if issue=='rows': report['relations'].pop()
            if issue=='provider': report['relations'][2]['provider_file']='Invented.jar'
            if issue=='artifact': pack['mods'][0]['sha256']='b'*64
            with self.subTest(issue=issue),self.assertRaises(ValueError):smoke.verify_dependencies(value,pack)

    def test_native_diagnosis_flag_is_mandatory(self):
        with tempfile.TemporaryDirectory() as tmp:
            value=NativeSmokeDriverChecks().result('fresh',Path(tmp).resolve());value['dependencies_checked']=False
            with self.assertRaises(ValueError):smoke.validate(value,'fresh',Path(tmp).resolve())


class SelectedDependencyEvidence(unittest.TestCase):
    def fixture(self,data,phase):
        selected='a'*64 if phase!='cli' else None;optional='b'*64
        value={'installed_instance':{'id':'a'*64},'optional_choice':{'plan_sha256':optional}}
        for field,identity in [('selected_dependencies',selected),('optional_dependencies',optional)]:
            result,pack=DependencyReportEvidence().fixture(identity is not None)
            if field=='optional_dependencies':
                pack['mods'].append({'file':'Optional-Local.jar','sha256':'b'*64,'size':8})
                result['dependencies']['mods'].insert(0,{'file':'Optional-Local.jar','id':'nova_smoke_optional','version':'1.0','aliases':[],'nested_jars':0})
                result['dependencies']['selection_sha256']=hashlib.sha256(json.dumps(pack,separators=(',',':')).encode()).hexdigest()
            report=result['dependencies'];report['scope']='selected_game_selection'
            pin=hashlib.sha256(json.dumps(['selected_game_selection',identity,report['selection_sha256']],separators=(',',':')).encode()).hexdigest()
            value[field]={'instance_id':identity,'context_sha256':pin,'report':report}
            if identity is None: (data/'active-modpack.json').write_text(json.dumps(pack))
            else:
                base='archived-pack-instances' if phase=='fresh' and field=='optional_dependencies' else 'pack-instances'
                folder=data/base/identity;folder.mkdir(parents=True);(folder/'installation.json').write_text(json.dumps({'pack':pack}))
        return value

    def test_selected_default_required_and_optional_contexts_are_independently_bound(self):
        for phase in smoke.PHASES:
            with self.subTest(phase=phase),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);value=self.fixture(data,phase);smoke.verify_instance_dependencies(data,value,phase)
                smoke.verify_instance_dependencies(data,json.loads(json.dumps(value,sort_keys=True)),phase)

    def test_wrong_instance_context_or_fallback_and_mismatched_copy_metadata_are_rejected(self):
        for issue in ['identity','context','scope','mods','descriptor']:
            with self.subTest(issue=issue),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp);value=self.fixture(data,'fresh');context=value['optional_dependencies']
                if issue=='identity': context['instance_id']='a'*64
                if issue=='context': context['context_sha256']=value['selected_dependencies']['context_sha256']
                if issue=='scope': context['report']['scope']='saved_standard_selection'
                if issue=='mods': context['report']['mods'].pop(0)
                if issue=='descriptor':
                    file=data/'archived-pack-instances'/('b'*64)/'installation.json';descriptor=json.loads(file.read_text());descriptor['pack']['mods'][0]['sha256']='f'*64;file.write_text(json.dumps(descriptor))
                with self.assertRaises(ValueError):smoke.verify_instance_dependencies(data,value,'fresh')

    def test_native_selected_guard_flag_is_mandatory(self):
        with tempfile.TemporaryDirectory() as tmp:
            data=Path(tmp).resolve();value=NativeSmokeDriverChecks().result('fresh',data);value['instance_dependencies_checked']=False
            with self.assertRaises(ValueError):smoke.validate(value,'fresh',data)


class FabricStableRangeEvidence(unittest.TestCase):
    def test_native_evidence_requires_fabric_zero_major_and_tilde_rules_and_or_alternatives(self):
        for target,field,changed in [('fabricloader','version_match','does_not_match'),('minecraft','requirements',['>=26.2']),('nova_smoke_extra','requirements',['1.0.*'])]:
            with self.subTest(target=target):
                value,pack=DependencyReportEvidence().fixture()
                row=next(r for r in value['dependencies']['relations'] if r['kind']=='depends' and r['target']==target)
                row[field]=changed
                with self.assertRaises(ValueError):smoke.verify_dependencies(value,pack)

    def test_advisory_range_mismatch_cannot_be_changed_into_a_hard_dependency_result(self):
        value,pack=DependencyReportEvidence().fixture()
        row=next(r for r in value['dependencies']['relations'] if r['kind']=='recommends')
        self.assertEqual((row['requirements'],row['version_match'],row['assessment']),(['~25.1'],'does_not_match','advisory'))
        row['assessment']='version_mismatch'
        with self.assertRaises(ValueError):smoke.verify_dependencies(value,pack)


class PrereleaseReportEvidence(unittest.TestCase):
    def test_actual_prerelease_and_build_metadata_must_not_be_replaced_by_stable_versions(self):
        for field in ['mods','relations']:
            value,pack=DependencyReportEvidence().fixture()
            if field=='mods': value['dependencies']['mods'][0]['version']='1.0'
            else:
                row=next(r for r in value['dependencies']['relations'] if r['target']=='nova_smoke_extra')
                row['provider_version']='1.0'
            with self.subTest(field=field),self.assertRaises(ValueError):smoke.verify_dependencies(value,pack)

    def test_stable_release_requirement_and_build_insensitive_equality_are_distinct_advice(self):
        value,pack=DependencyReportEvidence().fixture()
        advice=[r for r in value['dependencies']['relations'] if r['target']=='nova_smoke_extra' and r['assessment']=='advisory']
        self.assertEqual([(r['requirements'],r['version_match']) for r in advice],[(['=1.0'],'does_not_match'),(['=1.0-rc.2+other'],'matches')])
        advice[0]['version_match']='matches'
        with self.assertRaises(ValueError):smoke.verify_dependencies(value,pack)

class IndexedZipInstanceProofs(unittest.TestCase):
    def fixture(self, data):
        entry, choice, old = OptionalInstanceProofs().fixture(data)
        plan=choice['plan']
        with zipfile.ZipFile(data/'import-options.mrpack') as archive:
            index=json.loads(archive.read('modrinth.index.json'));seed=archive.read('overrides/config/optional.json')
        import io
        output=io.BytesIO()
        with zipfile.ZipFile(output,'w') as archive: archive.writestr('fixture.txt','resource')
        raw=output.getvalue();digest=hashlib.sha512(raw).hexdigest();cache=data/'pack-data-cache';cache.mkdir();(cache/digest).write_bytes(raw)
        path='shaderpacks/Native-Shaders.zip';index['files'].append({'path':path,'fileSize':len(raw),'hashes':{'sha512':digest},'env':{'client':'optional','server':'unsupported'}})
        content=json.dumps(index).encode();entries=[('modrinth.index.json',content),('overrides/config/optional.json',seed)]
        with zipfile.ZipFile(data/'import-options.mrpack','w') as archive:
            for name,value in entries:archive.writestr(name,value)
        source=sorted([[name,len(value),hashlib.sha256(value).hexdigest()] for name,value in entries])
        plan['overrides']['source_sha256']=hashlib.sha256(json.dumps([source,plan['overrides']['files'],0,0],separators=(',', ':')).encode()).hexdigest()
        plan['data_files']=[{'file':path,'size':len(raw),'sha256':hashlib.sha256(raw).hexdigest(),'sha512':digest}]
        identity=smoke.plan_identity(plan);target=old.parent/identity;old.rename(target)
        (target/'game/shaderpacks').mkdir();(target/'game'/path).write_bytes(raw);(target/'installation.json').write_text(json.dumps(plan))
        return {'id':identity,'name':entry['name'],'directory':str(target/'game')},{'plan':plan,'plan_sha256':identity,'optional_files':['Optional-Local.jar',path]},target

    def test_zip_descriptor_copy_cache_choice_and_default_instance_are_independently_bound(self):
        for issue in ('none','copy','cache','plan','choice','default'):
            with self.subTest(issue=issue),tempfile.TemporaryDirectory() as tmp:
                data=Path(tmp).resolve();entry,choice,target=self.fixture(data);seed=choice['plan']['data_files'][0]
                if issue=='copy':(target/'game'/seed['file']).write_bytes(b'changed')
                if issue=='cache':(data/'pack-data-cache'/seed['sha512']).write_bytes(b'changed')
                if issue=='plan':seed['size']+=1
                if issue=='choice':choice['optional_files']=['Optional-Local.jar']
                if issue=='default':
                    path=data/'instances/default'/seed['file'];path.parent.mkdir(parents=True);path.write_bytes(b'unexpected')
                if issue=='none':
                    smoke.verify_optional_instance(data,entry,choice)
                    smoke.verify_optional_instance(data,entry,json.loads(json.dumps(choice,sort_keys=True)))
                else:
                    with self.assertRaises(ValueError):smoke.verify_optional_instance(data,entry,choice)

    def test_new_data_fields_change_typed_plan_identity_but_empty_legacy_plans_do_not(self):
        with tempfile.TemporaryDirectory() as tmp:
            _,choice,_=self.fixture(Path(tmp).resolve());plan=choice['plan'];before=smoke.plan_identity(plan)
            plan['data_files'][0]['sha512']='a'*128;self.assertNotEqual(smoke.plan_identity(plan),before)
            plan.pop('data_files');legacy=smoke.plan_identity(plan);plan['data_files']=[];self.assertEqual(smoke.plan_identity(plan),legacy)

    def test_native_fixture_requires_required_and_optional_zip_copies_without_extra_network_gates(self):
        script=(Path(__file__).resolve().parents[2]/'crates/launcher/src/nova/native-smoke.js').read_text()
        self.assertIn('defaults.plan.data_files.length===1',script)
        self.assertIn('optionalChoice.plan.data_files.length===2',script)
        self.assertIn("'shaderpacks/Native-Shaders.zip'",script)
        driver=(Path(__file__).resolve().parents[1]/'native-smoke.py').read_text()
        self.assertIn("'Inactive ZIP cache changed'",driver)
        self.assertIn('verify_optional_instance(data',driver)
