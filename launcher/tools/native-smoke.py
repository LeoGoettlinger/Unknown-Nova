#!/usr/bin/env python3
"""Exercise a real DEBUG launcher in fresh isolated data, then restart twice. Never logs in."""
import argparse
import json
import hashlib
import zipfile
import os
import io
from pathlib import Path
import subprocess

PHASES = {'fresh': (4096, False, 6144, True), 'restore': (6144, True, 7168, False), 'cli': (7168, True, 7168, True)}
SENTINEL = Path('instances/default/saves/foreign-world/sentinel.txt')


def validate(value, phase, data):
    before_ram, before_offline, after_ram, after_offline = PHASES[phase]
    if value.get('instance_dependencies_checked') is not True: raise ValueError('Missing selected instance dependency guards')
    if value.get('dependencies_checked') is not True: raise ValueError('Missing native offline dependency diagnosis')
    if value.get('removed_process_scan_checked') is not True or value.get('phase') != phase or value.get('offline_commands_blocked') != 12 or value.get('local_profile_checked') is not True or value.get('modpack_checked') is not True or value.get('library_checked') is not True or value.get('mrpack_checked') is not True or value.get('download_guards_checked') is not True or value.get('overrides_checked') is not True or value.get('instances_checked') is not True or value.get('optional_checked') is not True or value.get('plain_checked') is not True or value.get('recovery_checked') is not True or value.get('archive_checked') is not True:
        raise ValueError('Missing native offline gate checks')
    for name, ram, offline in [('initial', before_ram, before_offline), ('status', after_ram, after_offline)]:
        status = value[name]
        expected_name = ('Local_Nova' if phase == 'restore' else None) if name == 'initial' else {'fresh': 'Local_Nova', 'restore': 'SessionOnly', 'cli': None}[phase]
        expected_account = {'name': expected_name, 'microsoft': False} if expected_name else None
        if Path(status['data_path']).resolve() != data or status['account'] != expected_account or status['installed'] is not None:
            raise ValueError('Unexpected data/account/installation in native smoke')
        settings = status['settings']
        if settings['memory_mb'] != ram or settings['offline_mode'] is not offline or settings['java_path']:
            raise ValueError('Persisted native settings mismatch')
    if phase == 'fresh' and value.get('invalid_settings_rejected') != 2:
        raise ValueError('Missing invalid-settings rejection checks')


def verify_dependencies(value,pack,scope='saved_standard_selection'):
    report=value.get('dependencies',{})
    ordered={key:pack[key] for key in ['schema','name','minecraft','loader','mods']}
    ordered['mods']=[{key:mod[key] for key in ['file','sha256','size']} for mod in pack['mods']]
    pin=hashlib.sha256(json.dumps(ordered,ensure_ascii=False,separators=(',',':')).encode()).hexdigest()
    if report.get('scope')!=scope or report.get('selection_sha256')!=pin or report.get('pack_name')!=pack['name'] or report.get('target_versions')!={'java':'25','minecraft':'26.2','fabricloader':'0.19.3'}: raise ValueError('Dependency selection/target pin differs')
    identities={'Smoke-Extra.jar':'nova_smoke_extra','Optional-Local.jar':'nova_smoke_optional'}
    expected_mods=[{'file':mod['file'],'id':identities[mod['file']],'version':('1.0-rc.2+smoke.7' if mod['file']=='Smoke-Extra.jar' else '1.0'),'aliases':[],'nested_jars':0} for mod in sorted(pack['mods'],key=lambda mod:mod['file'])]
    if report.get('mods')!=expected_mods: raise ValueError('Unexpected dependency metadata sources')
    expected=[
      ('breaks','nova_smoke_extra',['=1.x'],'selected','Smoke-Extra.jar','1.0-rc.2+smoke.7','matches','declared_break'),
      ('conflicts','nova_smoke_extra',['1.X'],'selected','Smoke-Extra.jar','1.0-rc.2+smoke.7','matches','conflict_hint'),
      ('depends','absent_mod',['*'],'not_listed',None,None,'unknown','unresolved'),
      ('depends','fabric-api',['*'],'managed_unverified',None,None,'unknown','unresolved'),
      ('depends','fabricloader',['^0.18'],'target_runtime',None,'0.19.3','matches','satisfied_subset'),
      ('depends','java',['>=99'],'target_runtime',None,'25','does_not_match','version_mismatch'),
      ('depends','minecraft',['~26.2'],'target_runtime',None,'26.2','matches','satisfied_subset'),
      ('depends','nova_smoke_extra',['2','>=1.0-rc.1 <1.0'],'selected','Smoke-Extra.jar','1.0-rc.2+smoke.7','matches','satisfied_subset'),
      ('recommends','java',['~25.1'],'target_runtime',None,'25','does_not_match','advisory'),
      ('recommends','nova_smoke_extra',['=1.0'],'selected','Smoke-Extra.jar','1.0-rc.2+smoke.7','does_not_match','advisory'),
      ('suggests','minecraft',['26.x'],'target_runtime',None,'26.2','matches','advisory'),
      ('suggests','nova_smoke_extra',['=1.0-rc.2+other'],'selected','Smoke-Extra.jar','1.0-rc.2+smoke.7','matches','advisory'),
    ] if pack['mods'] else []
    fields=['kind','target','requirements','presence','provider_file','provider_version','version_match','assessment']
    rows=[{'file':'Smoke-Extra.jar',**dict(zip(fields,row))} for row in expected]
    counts=(1,1,1,2) if pack['mods'] else (0,0,0,0)
    if report.get('relations')!=rows or tuple(report.get(k) for k in ['version_mismatches','declared_breaks','conflict_hints','unresolved'])!=counts: raise ValueError('Native dependency declarations/assessments differ from independent fixture')


def verify_instance_dependencies(data,value,phase):
    selected=None if phase=='cli' else value['installed_instance']['id']
    for field,instance in [('selected_dependencies',selected),('optional_dependencies',value['optional_choice']['plan_sha256'])]:
        context=value.get(field,{})
        if context.get('instance_id')!=instance: raise ValueError('Dependency report selected a different instance')
        if instance is None: pack=json.loads((data/'active-modpack.json').read_text(encoding='utf-8'))
        else:
            base='archived-pack-instances' if phase=='fresh' and field=='optional_dependencies' else 'pack-instances'
            descriptor=data/base/instance/'installation.json'
            if descriptor.is_symlink(): raise ValueError('Linked dependency descriptor')
            pack=json.loads(descriptor.read_text(encoding='utf-8'))['pack']
        report=context.get('report',{})
        verify_dependencies({'dependencies':report},pack,scope='selected_game_selection')
        raw=json.dumps(['selected_game_selection',instance,report['selection_sha256']],ensure_ascii=False,separators=(',',':')).encode()
        if context.get('context_sha256')!=hashlib.sha256(raw).hexdigest(): raise ValueError('Dependency context pin does not bind selection identity')


def verify_preparation(data, prepared):
    plan = prepared['preview']; pin = plan.get('source_sha256', '')
    if len(pin) != 64 or any(c not in '0123456789abcdef' for c in pin): raise ValueError('Invalid override content pin')
    target = data/'pack-preparations'/pin
    if prepared.get('directory') != str(target) or (data/'pack-preparations').is_symlink() or target.is_symlink() or not target.is_dir(): raise ValueError('Wrong isolated preparation target')
    manifest = target/'preparation.json'
    if manifest.is_symlink() or json.loads(manifest.read_text(encoding='utf-8')) != plan: raise ValueError('Preparation manifest differs')
    raw = b'{"side":"client"}'
    expected = {'path': 'config/test.json', 'source': 'client-overrides/config/test.json', 'size': len(raw), 'sha256': hashlib.sha256(raw).hexdigest()}
    if plan.get('files') != [expected] or plan.get('client_replacements') != 1 or plan.get('server_files') != 1: raise ValueError('Wrong override precedence/server omission')
    with zipfile.ZipFile(data/'import-overrides.mrpack') as archive:
        source = sorted([[entry.filename, entry.file_size, hashlib.sha256(archive.read(entry)).hexdigest()] for entry in archive.infolist()])
    expected_pin = hashlib.sha256(json.dumps([source, [expected], 1, 1], separators=(',', ':')).encode()).hexdigest()
    if pin != expected_pin or plan.get('name') != 'Native Smoke Pack' or plan.get('version') != 'native-1': raise ValueError('Override pin differs from independently read archive content')
    actual = {p.relative_to(target).as_posix() for p in target.rglob('*') if p.is_file()}
    if actual != {'preparation.json', 'files/config/test.json'} or any(p.is_symlink() for p in target.rglob('*')): raise ValueError('Unexpected prepared payload/symlink')
    if (target/'files/config/test.json').read_bytes() != raw: raise ValueError('Prepared payload changed')
    if len(list((data/'pack-preparations').iterdir())) != 1: raise ValueError('Unexpected preparation/staging directory')
    if (data/'instances/default/config').exists(): raise ValueError('Overrides copied into active instance')


def plan_identity(plan):
    # The Tauri event is a serde_json::Value: its object keys are sorted. Rebuild
    # the typed Rust struct order rather than hashing the transport's key order.
    seed = plan['overrides']; pack = plan['pack']
    ordered_seed = {key: seed[key] for key in ('source_sha256','name','version','files','server_files','client_replacements')}
    ordered_seed['files'] = [{key: f[key] for key in ('path','source','size','sha256')} for f in seed['files']]
    ordered_pack = {key: pack[key] for key in ('schema','name','minecraft','loader','mods')}
    ordered_pack['mods'] = [{key: f[key] for key in ('file','sha256','size')} for f in pack['mods']]
    canonical = {'schema': plan['schema'], 'overrides': ordered_seed, 'pack': ordered_pack}
    if plan.get('data_files'):
        canonical['data_files'] = [{key: f[key] for key in ('file','size','sha256','sha512')} for f in plan['data_files']]
    raw = json.dumps(canonical, separators=(',', ':'), ensure_ascii=False).encode()
    return hashlib.sha256(raw).hexdigest()


def verify_instance(data, entry, plan, phase, expected_count=1):
    identity = plan_identity(plan)
    target = data/'pack-instances'/identity
    if entry != {'id': identity, 'name': plan['pack']['name'], 'directory': str(target/'game')}: raise ValueError('Wrong isolated instance identity/path')
    if (data/'pack-instances').is_symlink() or target.is_symlink() or any(p.is_symlink() for p in target.rglob('*')): raise ValueError('Symlink in installed instance')
    if json.loads((target/'installation.json').read_text(encoding='utf-8')) != plan: raise ValueError('Wrong installed descriptor')
    if plan['schema'] != 1 or plan['overrides'] != json.loads((data/'pack-preparations'/plan['overrides']['source_sha256']/'preparation.json').read_text(encoding='utf-8')): raise ValueError('Wrong installed seed plan')
    with zipfile.ZipFile(data/'import-overrides.mrpack') as archive:
        index = json.loads(archive.read('modrinth.index.json'))
        seed = archive.read('client-overrides/config/test.json')
    source = data/'custom-mods/26.2/Smoke-Extra.jar'; jar = source.read_bytes()
    expected_mod = {'file': source.name, 'sha256': hashlib.sha256(jar).hexdigest(), 'size': len(jar)}
    if plan['pack'] != {'schema': 1, 'name': index['name'], 'minecraft': '26.2', 'loader': 'fabric', 'mods': [expected_mod]}: raise ValueError('Wrong required/optional/server instance mods')
    expected = {'installation.json', 'game/config/test.json', 'custom-mods/26.2/Smoke-Extra.jar'}
    if {p.relative_to(target).as_posix() for p in target.rglob('*') if p.is_file()} != expected: raise ValueError('Unexpected instance files')
    if (target/'game/config/test.json').read_bytes() != seed or (target/'custom-mods/26.2/Smoke-Extra.jar').read_bytes() != jar: raise ValueError('Installed instance bytes differ')
    selection = json.loads((data/'selected-pack-instance.json').read_text(encoding='utf-8'))
    if selection != (None if phase == 'cli' else identity): raise ValueError('Instance selection persistence mismatch')
    if len(list((data/'pack-instances').iterdir())) != expected_count: raise ValueError('Unexpected instance directories')


def verify_optional_instance(data, entry, choice, archived=False, mutable_world=False):
    plan=choice['plan'];identity=plan_identity(plan);target=data/('archived-pack-instances' if archived else 'pack-instances')/identity
    if choice.get('plan_sha256') != identity: raise ValueError('Optional selection/plan pin differs')
    if entry != {'id':identity,'name':'Native Optional Pack','directory':str(target/'game')}: raise ValueError('Optional instance target differs')
    if target.parent.is_symlink() or target.is_symlink() or any(p.is_symlink() for p in target.rglob('*')): raise ValueError('Optional instance symlink')
    with zipfile.ZipFile(data/'import-options.mrpack') as archive:
        index=json.loads(archive.read('modrinth.index.json'))
        source=sorted([[e.filename,e.file_size,hashlib.sha256(archive.read(e)).hexdigest()] for e in archive.infolist()])
        seed=archive.read('overrides/config/optional.json')
    data_entries=[f for f in index['files'] if f['path'].startswith(('resourcepacks/','shaderpacks/')) and f.get('env',{}).get('client')!='unsupported']
    optional_names=['Optional-Local.jar']+sorted(f['path'] for f in data_entries if f.get('env',{}).get('client')=='optional')
    if choice.get('optional_files')!=optional_names: raise ValueError('Optional ZIP selection differs')
    expected_data=[]
    for item in data_entries:
        path=item['path'];digest=item['hashes']['sha512'];original=(data/'pack-data-cache'/digest).read_bytes()
        if len(original)!=item['fileSize'] or hashlib.sha512(original).hexdigest()!=digest: raise ValueError('ZIP cache differs from index')
        expected_data.append({'file':path,'size':len(original),'sha256':hashlib.sha256(original).hexdigest(),'sha512':digest})
        if (target/'game'/path).read_bytes()!=original: raise ValueError('Installed ZIP differs from cache/index')
        if (data/'instances/default'/path).exists(): raise ValueError('ZIP copied into default instance')
    if plan.get('data_files',[])!=expected_data: raise ValueError('ZIP seed plan differs')
    file={'path':'config/optional.json','source':'overrides/config/optional.json','size':len(seed),'sha256':hashlib.sha256(seed).hexdigest()}
    content_pin=hashlib.sha256(json.dumps([source,[file],0,0],separators=(',', ':')).encode()).hexdigest()
    if plan['overrides'] != {'source_sha256':content_pin,'name':index['name'],'version':index['versionId'],'files':[file],'server_files':0,'client_replacements':0}: raise ValueError('Optional content pin differs from ZIP')
    names=['Smoke-Extra.jar','Optional-Local.jar'];mods=[]
    for name in names:
        original=(data/'custom-mods/26.2'/name).read_bytes()
        item=next(f for f in index['files'] if f['path']=='mods/'+name)
        if len(original)!=item['fileSize'] or hashlib.sha512(original).hexdigest()!=item['hashes']['sha512']: raise ValueError('Optional source differs from indexed hash')
        if name=='Optional-Local.jar' and item.get('env',{}).get('client')!='optional': raise ValueError('Fixture is not optional')
        mods.append({'file':name,'sha256':hashlib.sha256(original).hexdigest(),'size':len(original)})
        if (target/'custom-mods/26.2'/name).read_bytes()!=original: raise ValueError('Optional copied mod differs')
    if plan['schema']!=1 or plan['pack']!={'schema':1,'name':'Native Optional Pack','minecraft':'26.2','loader':'fabric','mods':mods}: raise ValueError('Optional installed set differs')
    if json.loads((target/'installation.json').read_text(encoding='utf-8'))!=plan or (target/'game/config/optional.json').read_bytes()!=seed: raise ValueError('Optional seed/descriptor differs')
    expected={'installation.json','game/config/optional.json',*[f'custom-mods/26.2/{name}' for name in names]}
    expected.update('game/'+f['file'] for f in expected_data)
    if mutable_world:
        expected.add('game/saves/archive-world/sentinel.txt')
        if (target/'game/saves/archive-world/sentinel.txt').read_bytes()!=b'preserved mutable archive world': raise ValueError('Archived world changed')
    if {p.relative_to(target).as_posix() for p in target.rglob('*') if p.is_file()}!=expected: raise ValueError('Unexpected optional instance files')


def verify_plain_instance(data, entry, choice):
    plan=choice['plan'];identity=plan_identity(plan);target=data/'pack-instances'/identity
    if choice.get('optional_files')!=[] or choice.get('plan_sha256')!=identity: raise ValueError('Plain plan pin/options differ')
    if entry!={'id':identity,'name':'Native Plain Pack','directory':str(target/'game')}: raise ValueError('Plain target differs')
    if (data/'pack-instances').is_symlink() or target.is_symlink() or any(p.is_symlink() for p in target.rglob('*')): raise ValueError('Plain symlink')
    with zipfile.ZipFile(data/'import-plain.mrpack') as archive:
        if archive.namelist()!=['modrinth.index.json']: raise ValueError('Unexpected plain archive payload')
        raw=archive.read('modrinth.index.json');index=json.loads(raw)
    content_pin=hashlib.sha256(json.dumps([[['modrinth.index.json',len(raw),hashlib.sha256(raw).hexdigest()]],[],0,0],separators=(',', ':')).encode()).hexdigest()
    if plan['overrides']!={'source_sha256':content_pin,'name':index['name'],'version':index['versionId'],'files':[],'server_files':0,'client_replacements':0}: raise ValueError('Plain full content pin differs')
    jar=(data/'custom-mods/26.2/Smoke-Extra.jar').read_bytes();item=next(f for f in index['files'] if f['path']=='mods/Smoke-Extra.jar')
    if len(jar)!=item['fileSize'] or hashlib.sha512(jar).hexdigest()!=item['hashes']['sha512']: raise ValueError('Plain source hash differs')
    artifact={'file':'Smoke-Extra.jar','sha256':hashlib.sha256(jar).hexdigest(),'size':len(jar)}
    if plan['schema']!=1 or plan['pack']!={'schema':1,'name':index['name'],'minecraft':'26.2','loader':'fabric','mods':[artifact]}: raise ValueError('Plain mod selection differs')
    if json.loads((target/'installation.json').read_text(encoding='utf-8'))!=plan or (target/'custom-mods/26.2/Smoke-Extra.jar').read_bytes()!=jar: raise ValueError('Plain descriptor/copy differs')
    if {p.relative_to(target).as_posix() for p in target.rglob('*') if p.is_file()}!={'installation.json','custom-mods/26.2/Smoke-Extra.jar'}: raise ValueError('Unexpected plain files')
    if not (target/'game').is_dir() or list((target/'game').iterdir()): raise ValueError('Plain game directory not empty')


def verify_recovery(data,value,phase):
    before,after,final=(value[f'recovery_{name}'] for name in ('before','after','final'))
    expected_id=value['installed_instance']['id']
    expected_selected=None if phase=='fresh' else '0'*64 if phase=='restore' else expected_id
    if before['selected']!=expected_selected or bool(before['selection_error'])!=(phase!='cli'): raise ValueError('Initial damaged selection not diagnosed honestly')
    if len(before['entries'])!=(0 if phase=='fresh' else 2 if phase=='restore' else 3) or after['entries']!=before['entries']: raise ValueError('Recovery lost or invented healthy packs')
    for catalog in [before,after,final]:
        issues=catalog['issues']
        if len(issues)!=1 or issues[0]['id']!='0'*64 or not isinstance(issues[0]['message'],str) or not issues[0]['message']: raise ValueError('Incomplete tree diagnosis missing')
        if any(e['id']=='0'*64 for e in catalog['entries']): raise ValueError('Incomplete instance considered healthy')
    if after['selection_error'] is not None or after['selected']!=(None if phase=='fresh' else expected_id): raise ValueError('Explicit recovery did not resolve selection')
    if final['selection_error'] is not None or final['selected']!=(None if phase=='cli' else expected_id) or len(final['entries'])!=(2 if phase=='fresh' else 3): raise ValueError('Recovery state did not persist')
    broken=data/'pack-instances'/('0'*64)
    if broken.is_symlink() or {p.name for p in broken.iterdir()}!={'keep.txt'} or (broken/'keep.txt').is_symlink() or (broken/'keep.txt').read_bytes()!=b'incomplete fixture must remain unchanged': raise ValueError('Recovery deleted/repaired damaged tree')


def verify_archive(data,value,phase):
    start,before,moved,final=(value[f'archive_{name}'] for name in ('start','before','moved','final'))
    identity=value['optional_instance']['id'];entry=value['archive_entry']
    if entry!={'id':identity,'name':'Native Optional Pack','directory':str(data/'archived-pack-instances'/identity/'game')}: raise ValueError('Archive target/identity differs')
    if len(start['archived'])!=(1 if phase=='restore' else 0) or len(start['archive_issues'])!=0: raise ValueError('Persisted archive missing/changed')
    if len(before['entries'])!=3 or before['archived'] or before['selected']!=final['selected']: raise ValueError('Archive changed active selection')
    if moved['archived']!=[entry] or len(moved['entries'])!=2 or moved['selected']!=before['selected']: raise ValueError('Whole-instance archive not reflected in catalog')
    if len(final['entries'])!=(2 if phase=='fresh' else 3) or len(final['archived'])!=(1 if phase=='fresh' else 0) or final['archive_issues']: raise ValueError('Archive round trip not completed')
    folder=data/'archived-pack-instances'
    if folder.is_symlink() or {p.name for p in folder.iterdir()}!=({identity} if phase=='fresh' else set()): raise ValueError('Unexpected archive tree')
    if phase=='fresh' and (data/'pack-instances'/identity).exists(): raise ValueError('Archive left duplicate source instance')
    if phase!='fresh' and not (data/'pack-instances'/identity/'game/saves/archive-world/sentinel.txt').is_file(): raise ValueError('Restore lost mutable world')


def run(binary, data):
    binary = binary.resolve(strict=True)
    data = data.resolve()
    # Never run these mutation checks against an existing user's data.
    data.mkdir(parents=True, exist_ok=False)
    sentinel = data / SENTINEL
    sentinel.parent.mkdir(parents=True)
    sentinel.write_text('retain-user-data', encoding='utf-8')
    mods = data/'custom-mods/26.2'
    mods.mkdir(parents=True)
    for name, mod_id in [('Smoke-Extra.jar', 'nova_smoke_extra'), ('Protected.jar', 'unknown-nova'), ('Optional-Local.jar', 'nova_smoke_optional')]:
        with zipfile.ZipFile(mods/name, 'w', compression=zipfile.ZIP_DEFLATED) as archive:
            metadata={'schemaVersion':1,'id':mod_id,'version':'1.0','environment':'client'}
            if name=='Smoke-Extra.jar': metadata.update(version='1.0-rc.2+smoke.7',depends={'java':'>=99','minecraft':'~26.2','fabricloader':'^0.18','absent_mod':'*','fabric-api':'*','nova_smoke_extra':['2','>=1.0-rc.1 <1.0']},breaks={'nova_smoke_extra':'=1.x'},conflicts={'nova_smoke_extra':'1.X'},recommends={'java':'~25.1','nova_smoke_extra':'=1.0'},suggests={'minecraft':'26.x','nova_smoke_extra':'=1.0-rc.2+other'})
            archive.writestr('fabric.mod.json', json.dumps(metadata))
    originals = {p.name: p.read_bytes() for p in mods.iterdir()}
    index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': 'native-1', 'name': 'Native Smoke Pack',
             'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'}, 'files': [
                 {'path': 'mods/Smoke-Extra.jar', 'hashes': {'sha512': hashlib.sha512(originals['Smoke-Extra.jar']).hexdigest()},
                  'fileSize': len(originals['Smoke-Extra.jar']), 'downloads': ['https://cdn.modrinth.com/data/NovaTest/versions/NovaTest/Smoke-Extra.jar']},
                 {'path': 'mods/Optional.jar', 'hashes': {'sha512': '0' * 128}, 'fileSize': 100,
                  'downloads': ['https://cdn.modrinth.com/data/NovaTest/versions/NovaTest/Optional.jar'], 'env': {'client': 'optional', 'server': 'unsupported'}},
                 {'path': 'mods/Server.jar', 'hashes': {'sha512': '0' * 128}, 'fileSize': 100,
                  'downloads': ['https://cdn.modrinth.com/server-never-fetched.jar'], 'env': {'client': 'unsupported', 'server': 'required'}}]}
    for suffix, entries in {
        'valid': [('modrinth.index.json', json.dumps(index))],
        'overrides': [('modrinth.index.json', json.dumps(index)), ('overrides/config/test.json', '{"side":"common"}'), ('client-overrides/config/test.json', '{"side":"client"}'), ('server-overrides/config/server.json', '{}')],
        'override-unsupported': [('modrinth.index.json', json.dumps(index)), ('overrides/config/script.js', 'never execute')],
        'override-alias': [('modrinth.index.json', json.dumps(index)), ('overrides/config/test.json', '{}'), ('client-overrides/config/TEST.json', '{}')],
        'traversal': [('modrinth.index.json', json.dumps(index)), ('../escape', 'never extract')],
        'missing-index': [('notes.txt', 'no index')],
        'oversized-index': [('modrinth.index.json', ' ' * (512 * 1024 + 1))],
    }.items():
        with zipfile.ZipFile(data/f'import-{suffix}.mrpack', 'w', compression=zipfile.ZIP_DEFLATED) as archive:
            for name, value in entries: archive.writestr(name, value)
    with zipfile.ZipFile(data/'import-override-symlink.mrpack', 'w') as archive:
        archive.writestr('modrinth.index.json', json.dumps(index))
        link = zipfile.ZipInfo('overrides/config/link.json'); link.create_system = 3; link.external_attr = 0o120777 << 16
        archive.writestr(link, '../../foreign')
    optional_index = json.loads(json.dumps(index)); optional_index['name'] = 'Native Optional Pack'
    for name in ('Optional-Local.jar', 'Protected.jar'):
        optional_index['files'].append({'path':'mods/'+name, 'hashes':{'sha512':hashlib.sha512(originals[name]).hexdigest()}, 'fileSize':len(originals[name]), 'downloads':['https://cdn.modrinth.com/data/NovaTest/versions/NovaTest/'+name], 'env':{'client':'optional','server':'unsupported'}})
    cache=data/'pack-data-cache';cache.mkdir()
    for path,optional in [('resourcepacks/Native-Resources.zip',False),('shaderpacks/Native-Shaders.zip',True)]:
        output=io.BytesIO()
        with zipfile.ZipFile(output,'w') as seed_archive: seed_archive.writestr('fixture.txt',path)
        raw=output.getvalue();digest=hashlib.sha512(raw).hexdigest();(cache/digest).write_bytes(raw)
        item={'path':path,'hashes':{'sha512':digest},'fileSize':len(raw),'downloads':['https://cdn.modrinth.com/data/NovaTest/versions/NovaTest/'+path.split('/')[-1]]}
        if optional:item['env']={'client':'optional','server':'unsupported'}
        optional_index['files'].append(item)
    cache_originals={p.name:p.read_bytes() for p in cache.iterdir()}
    with zipfile.ZipFile(data/'import-options.mrpack','w',compression=zipfile.ZIP_DEFLATED) as archive:
        archive.writestr('modrinth.index.json',json.dumps(optional_index))
        archive.writestr('overrides/config/optional.json','{"optional":true}')
    plain_index=json.loads(json.dumps(index));plain_index['name']='Native Plain Pack'
    with zipfile.ZipFile(data/'import-plain.mrpack','w',compression=zipfile.ZIP_DEFLATED) as archive:
        archive.writestr('modrinth.index.json',json.dumps(plain_index))
    archive_originals = {p.name: p.read_bytes() for p in data.glob('*.mrpack')}

    broken=data/'pack-instances'/('0'*64);broken.mkdir(parents=True)
    (broken/'keep.txt').write_bytes(b'incomplete fixture must remain unchanged')
    (data/'selected-pack-instance.json').write_bytes(b'broken json')
    for phase in PHASES:
        if phase=='restore':
            (data/'selected-pack-instance.json').write_text(json.dumps('0'*64),encoding='utf-8')
            archived=list((data/'archived-pack-instances').iterdir())
            if len(archived)!=1: raise ValueError('Expected one persisted archive before restore')
            world=archived[0]/'game/saves/archive-world/sentinel.txt';world.parent.mkdir(parents=True);world.write_bytes(b'preserved mutable archive world')
        env = dict(os.environ, NOVA_NATIVE_SMOKE_DIR=str(data), NOVA_NATIVE_SMOKE_PHASE=phase)
        command = [str(binary)] + (['--offline'] if phase == 'cli' else [])
        completed = subprocess.run(command, env=env, capture_output=True, text=True, errors='replace', timeout=90)
        if completed.returncode:
            detail = (completed.stdout + '\n' + completed.stderr)[-12000:]
            error = data / 'native-smoke-error.json'
            if error.is_file(): detail += '\n' + error.read_text(encoding='utf-8')
            raise RuntimeError(f'Native phase {phase} exited {completed.returncode}: {detail}')
        value = json.loads((data / f'native-smoke-{phase}.json').read_text(encoding='utf-8'))
        validate(value, phase, data)
        persisted = json.loads((data / 'settings.json').read_text(encoding='utf-8'))
        if persisted['memory_mb'] != (6144 if phase == 'fresh' else 7168) or persisted['offline_mode'] is not (phase == 'fresh'):
            raise ValueError('CLI override leaked into disk settings / settings not persisted')
        selection = json.loads((data/'profile-selection.json').read_text(encoding='utf-8'))
        expected_selection = {'kind': 'offline', 'name': 'Local_Nova'} if phase == 'fresh' else {'kind': 'none'}
        if selection != {'schema': 1, 'profile': expected_selection}: raise ValueError('Local profile persistence/ephemeral selection mismatch')
        pack = json.loads((data/'active-modpack.json').read_text(encoding='utf-8'))
        expected_mods = [] if phase == 'cli' else [{'file': 'Smoke-Extra.jar', 'size': len(originals['Smoke-Extra.jar']), 'sha256': hashlib.sha256(originals['Smoke-Extra.jar']).hexdigest()}]
        verify_dependencies(value,pack)
        verify_instance_dependencies(data,value,phase)
        if pack['mods'] != expected_mods: raise ValueError('Modpack persistence mismatch')
        if {p.name: p.read_bytes() for p in data.glob('*.mrpack')} != archive_originals: raise ValueError('Import archives changed')
        if (data.parent/'escape').exists() or (data/'config/test.json').exists(): raise ValueError('Import extracted archive entries')
        snapshots = list((data/'modpacks').glob('*.json'))
        if len(snapshots) != (0 if phase == 'cli' else 2): raise ValueError('Library persistence/removal mismatch')
        for snapshot in snapshots:
            if hashlib.sha256(snapshot.read_bytes()).hexdigest() != snapshot.stem: raise ValueError('Library content hash mismatch')
        if {p.name: p.read_bytes() for p in mods.iterdir()} != originals: raise ValueError('Custom JARs changed')
        if sentinel.read_text(encoding='utf-8') != 'retain-user-data': raise ValueError('Foreign world changed')
        verify_preparation(data, value['override_prepared'])
        verify_instance(data, value['installed_instance'], value['instance_plan'], phase, expected_count=3 if phase=='fresh' else 4)
        verify_optional_instance(data, value['archive_entry'] if phase=='fresh' else value['optional_instance'], value['optional_choice'],archived=phase=='fresh',mutable_world=phase!='fresh')
        verify_plain_instance(data, value['plain_instance'], value['plain_choice'])
        if {p.name:p.read_bytes() for p in cache.iterdir()}!=cache_originals: raise ValueError('Inactive ZIP cache changed')
        verify_recovery(data,value,phase)
        verify_archive(data,value,phase)
        print(f'PASS real native UI/IPC: {phase}, persistent settings, local profiles and twelve offline gates', flush=True)


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--binary', type=Path, required=True)
    p.add_argument('--data', type=Path, required=True)
    a = p.parse_args()
    try:
        run(a.binary, a.data)
    except Exception as error:
        text = str(error)
        for i in range(0, len(text), 3000):
            print('::error::' + text[i:i+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
        raise SystemExit(1)
