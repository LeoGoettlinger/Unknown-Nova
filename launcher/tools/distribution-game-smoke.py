#!/usr/bin/env python3
"""CI-only native IPC -> unchanged real client -> disposable world, then updated offline restart.
Unpublished local bundle transport replaces GitHub download, not the installer or JVM launcher.
"""
import argparse
import hashlib
import importlib.util
import json
import io
import os
from pathlib import Path
import shutil
import subprocess
import zipfile

OWNER=b'Unknown Nova disposable distribution-to-world CI v1\n'
TARGETS={'26.2':'0.19.3','26.3':'0.20.1'}
NAMES={'unknown-nova.jar','fabric-api.jar','fabric-profile.json','minecraft-profile.json'}

def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def write_json(path,value):path.write_text(json.dumps(value,indent=2)+'\n',encoding='utf-8')
def root_for(data,target):
    if target not in TARGETS:raise ValueError('Unsupported exact target')
    return data if target=='26.2' else data/'targets/26.3'
def load(path):return json.loads(path.read_text(encoding='utf-8'))
def prepare(bundle,probe,data,target):
    root=root_for(data,target)
    if data.exists():raise ValueError('Use a new disposable data directory')
    manifest=load(bundle/'unknown-nova-release.json')
    if manifest['minecraft']!=target or manifest['fabric_loader']!=TARGETS[target]:raise ValueError('Wrong bundle target')
    if {f['name'] for f in manifest['files']}!=NAMES or len(manifest['files'])!=4:raise ValueError('Wrong managed file set')
    for file in manifest['files']:
        path=bundle/file['name']
        if path.stat().st_size!=file['size'] or digest(path)!=file['sha256']:raise ValueError('Bundle integrity failure')
    # Share the strict production artifact boundary; never accept an instrumented substitute.
    verifier=Path(__file__).with_name('verify-client.py')
    spec=importlib.util.spec_from_file_location('boundary',verifier);module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    module.verify(bundle/'unknown-nova.jar',target)
    with zipfile.ZipFile(probe) as jar:
        names=set(jar.namelist())
        if len(names)!=len(jar.namelist()):raise ValueError('Duplicate companion entries')
        metadata=module.json_object(jar.read('fabric.mod.json'));module.archive_entries(jar)
        if metadata['id']!='nova-launcher-probe' or metadata['depends']['minecraft']!='='+target:raise ValueError('Wrong companion target')
        classes={n for n in names if n.endswith('.class')}
        if metadata.get('entrypoints') != {'fabric-client-gametest':['net.unknownnova.probe.LauncherDistributionProbe']} or metadata.get('depends',{}).get('spectre') != '*' or metadata.get('custom',{}).get('novaLauncherProbe') is not True:raise ValueError('Not the current test-only Spectre companion')
        if not classes or 'net/unknownnova/probe/LauncherDistributionProbe.class' not in classes or any(not (n=='net/unknownnova/probe/LauncherDistributionProbe.class' or n.startswith('net/unknownnova/probe/LauncherDistributionProbe$')) for n in classes):raise ValueError('Companion embeds production/foreign classes')
        nested=metadata.get('jars',[])
        nested_names=[entry['file'] for entry in nested]
        if len(nested_names)!=2 or len(set(nested_names))!=2:raise ValueError('Two separate test-only Fabric modules required')
        ids=set()
        for name in nested_names:
            if not name.startswith('META-INF/jars/') or not name.endswith('.jar') or '..' in name or jar.getinfo(name).file_size>2*1024*1024:raise ValueError('Invalid nested test dependency')
            with zipfile.ZipFile(io.BytesIO(jar.read(name))) as dependency:
                module.archive_entries(dependency);ids.add(module.json_object(dependency.read('fabric.mod.json'))['id'])
        if ids!={'fabric-client-gametest-api-v1','fabric-gametest-api-v1'}:raise ValueError('Foreign nested test dependency')
    root.mkdir(parents=True)
    (root/'distribution-owned.txt').write_bytes(OWNER)
    shutil.copytree(bundle,root/'bundle')
    shutil.copytree(bundle,root/'bundle-update')
    updated=json.loads(json.dumps(manifest));updated['sequence']+=1;updated['version']+='.update'
    for file in updated['files']:file['url']=f"https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/client-v{updated['version']}/{file['name']}"
    write_json(root/'bundle-update/unknown-nova-release.json',updated)
    (root/'probe').mkdir();shutil.copyfile(probe,root/'probe/nova-launcher-probe.jar')
    (root/'probe/sha256.txt').write_text(digest(probe),encoding='ascii')
    write_json(root/'settings.json',{'memory_mb':4096,'java_path':'','auto_update':False,'offline_mode':False})
    write_json(root/'profile-selection.json',{'schema':1,'profile':{'kind':'none'}})
    for base in {data,root}:
        sentinel=base/'instances/default/saves/foreign-world/sentinel.txt';sentinel.parent.mkdir(parents=True,exist_ok=True);sentinel.write_bytes(b'retain-user-data')
    return root

def validate(root,data,target,phase):
    first=phase=='distribution-create'
    value=load(root/f'native-{phase}.json')
    if value.get('native_validation_error') is not None:raise ValueError('Native evidence validator rejected IPC/JVM proof')
    ipc=value['ipc'];played=ipc['played'];status=ipc['status'];initial=ipc['initial']
    if ipc.get('phase')!=phase or ipc.get('launched') is not True or ipc.get('error') is not None:raise ValueError('No completed real IPC launch')
    expected=load(root/('bundle/unknown-nova-release.json' if first else 'bundle-update/unknown-nova-release.json'))
    updated=load(root/'bundle-update/unknown-nova-release.json')
    if played['manifest']!=expected or status['installed']['manifest']!=updated:raise ValueError('Actual install/update/play descriptors differ')
    if first and (initial['installed'] is not None or initial['account'] is not None):raise ValueError('Not a fresh installation/profile')
    if not first and initial['installed']!=played:raise ValueError('Restart did not preserve updated pointer')
    if status['minecraft']!=target or status['fabric_loader']!=TARGETS[target] or Path(status['data_path']).resolve()!=root:raise ValueError('Wrong actual target workspace')
    if status['account']!={'name':'Nova_World','microsoft':False}:raise ValueError('Wrong restored local profile')
    proof=load(root/'instances/default'/f'{phase}.json')
    client=next(f for f in expected['files'] if f['name']=='unknown-nova.jar')
    if proof.get('world_pass') is not True or proof['phase']!=phase or proof['minecraft']!=target or proof['fabric_loader']!=TARGETS[target] or proof['client_sha256']!=client['sha256'] or proof['manifest_sha256']!=played['manifest_sha256']:raise ValueError('JVM/world evidence differs from actual played artifact')
    if proof.get('spectre_gui_rendered') is not True or not isinstance(proof.get('checks'),int) or proof['checks'] <= 1000:raise ValueError('Missing actual Spectre GUI/terrain checks')
    terrain=proof.get('terrain',{})
    if not all(terrain.get(k) is True for k in ['real_registry_bootstrap','repeated_chunk_deterministic','sample_live_ore_tags_unchanged']) or terrain.get('non_air_blocks',0)<=1000 or terrain.get('ore_specifications',0)<=0:raise ValueError('Missing actual registry/terrain evidence')
    if target == '26.3':
        targets=terrain.get('ore_targets',{})
        if not isinstance(targets,dict) or not all(targets.get(k) is True for k in ['applicable','original_vanilla_rule_tests','all_world_heights','target_rng_unchanged','compressed_output_kinds']):raise ValueError('Missing original vanilla ore-target oracle checks')
        for key in ['comparisons','features','height_predicate_nodes']:
            if type(targets.get(key)) is not int or targets[key] <= 0:raise ValueError('Missing actual ore-target comparison counts')
        if type(targets.get('height_changing_tuff_profiles')) is not int or targets['height_changing_tuff_profiles'] < 0:raise ValueError('Invalid compressed Tuff profile count')
        if targets['features'] != terrain['ore_specifications'] or targets['comparisons'] != targets['features']*384*10:raise ValueError('Incomplete original ore-target comparison coverage')
        if targets.get('full_generation_parity') is not False:raise ValueError('Ore-target oracle is not full generation parity')
        clock=proof.get('display_clock',{})
        if not isinstance(clock,dict) or not all(clock.get(k) is True for k in ['applicable','isolated_client_instances','overworld_only','enabled_override','disabled_passthrough','identity_preserved','synchronized_fields_unchanged','partial_tick_and_rate_unchanged']):raise ValueError('Missing actual26.3 display-clock behavior checks')
        if clock.get('live_server_clock_tested') is not False:raise ValueError('Isolated clock check must not claim live server clock acceptance')
    actual_client=(root/'releases'/played['manifest_sha256']/'unknown-nova.jar').resolve(strict=True)
    if Path(proof['client_path']).resolve(strict=True)!=actual_client or digest(actual_client)!=client['sha256']:raise ValueError('Wrong executed production JAR')
    # Require the actual managed, checksum-addressed Java installation, not the CI JDK.
    cache=root/'minecraft-cache/runtimes'
    home=Path(proof['java_home']).resolve(strict=True)
    if proof['java_major']!=25 or not any(home.is_relative_to((cache/f"temurin_25_{p['os']}_{p['arch']}"/p['sha256']).resolve()) for p in expected['java_packages']):raise ValueError('Actual Java is not pinned managed runtime')
    if not (home/'bin/java').is_file() and not (home/'bin/java.exe').is_file():raise ValueError('Managed Java executable missing')
    pointer=load(root/'installed.json')
    if pointer!=status['installed']:raise ValueError('IPC and installed pointer differ')
    for file in updated['files']:
        path=root/'releases'/pointer['manifest_sha256']/file['name']
        if digest(path)!=file['sha256'] or path.stat().st_size!=file['size']:raise ValueError('Active release corrupted')
    if load(root/'profile-selection.json')!={'schema':1,'profile':{'kind':'offline','name':'Nova_World'}}:raise ValueError('Local profile not persisted')
    if load(root/'settings.json')['offline_mode'] is not True:raise ValueError('Offline settings not persisted')
    for base in {data,root}:
        if (base/'instances/default/saves/foreign-world/sentinel.txt').read_bytes()!=b'retain-user-data':raise ValueError('Foreign world changed')
    if target=='26.3' and (data/'installed.json').exists():raise ValueError('26.3 wrote a 26.2 pointer')
    return proof

def critical_game_log(path):
    """Bounded first/last distinct error contexts survive repetitive frame-log flooding."""
    if not path.is_file() or path.is_symlink():return ''
    with path.open('rb') as stream:
        lines=stream.read(8*1024*1024).decode('utf-8',errors='replace').splitlines()
    contexts=[];seen=set();disconnect=[]
    for index,line in enumerate(lines):
        if not (any(word in line for word in ['/ERROR]', 'Caused by:', 'Exception:', 'Failed to handle packet']) or any(word in line.lower() for word in ['disconnected:', 'disconnecting', 'lost connection', 'connection lost', 'failed to connect', 'disconnect reason'])):continue
        # Timestamps differ on repeated errors; compare only the actual error payload.
        key=line.split(']: ',1)[-1]
        if key in seen:continue
        seen.add(key)
        context='\n'.join(lines[max(0,index-2):index+17])[:1800]
        contexts.append(context)
        if 'NOVA_PROBE_DISCONNECT_REASON:' in line:disconnect.append(context)
    selected=contexts if len(contexts)<=8 else contexts[:4]+contexts[-4:]
    if disconnect and disconnect[-1] not in selected:selected.append(disconnect[-1])
    return '\nCritical game-log contexts (bounded; not acceptance):\n'+'\n---\n'.join(selected) if selected else ''

def packet_report_diagnostics(game):
    """Minecraft can store the underlying protocol exception in a separate packet report."""
    if not game.is_dir():return ''
    real=game.resolve();reports=[]
    for directory in ['debug', 'reports', 'logs']:
        folder=game/directory
        if folder.is_symlink() or not folder.is_dir():continue
        # Test-owned world only; bound directory traversal and number/size of reports.
        import itertools
        for path in itertools.islice(folder.rglob('*.txt'),256):
            if not any(word in path.name.lower() for word in ['packet','disconnect','network']):continue
            if path.is_symlink() or not path.is_file() or not path.resolve().is_relative_to(real):continue
            reports.append(path)
    if not reports:return ''
    newest=sorted(reports,key=lambda p:p.name)[-1]
    with newest.open('rb') as stream:content=stream.read(12000).decode('utf-8',errors='replace')
    return '\nMinecraft protocol diagnostic '+newest.relative_to(game).as_posix()+':\n'+content

def run(binary,data,target,phase,bundle=None,probe=None):
    binary=binary.resolve(strict=True);data=data.resolve();root=root_for(data,target)
    if phase=='create':
        if bundle is None or probe is None:raise ValueError('Create requires --bundle and --probe')
        root=prepare(bundle.resolve(strict=True),probe.resolve(strict=True),data,target)
    else:
        if (root/'distribution-owned.txt').read_bytes()!=OWNER:raise ValueError('Not an owned disposable fixture')
        validate(root,data,target,'distribution-create')
    native_phase='distribution-'+phase
    marker=root/f'native-{native_phase}.json'
    if marker.exists():raise ValueError('Refuse stale evidence')
    before=(root/'installed.json').read_bytes() if phase=='restart' else None
    env={**os.environ,'NOVA_NATIVE_SMOKE_DIR':str(data),'NOVA_NATIVE_SMOKE_PHASE':native_phase}
    try:
        result=subprocess.run([str(binary),f'--minecraft-target={target}']+(['--offline'] if phase=='restart' else []),env=env,capture_output=True,text=True,errors='replace',timeout=1230)
    except subprocess.TimeoutExpired as error:
        log=root/'instances/default/logs/latest.log'
        detail=log.read_text(encoding='utf-8',errors='replace')[-18000:] if log.is_file() else 'No game log; native preparation did not reach Minecraft'
        captured=(error.stdout or b'')+(error.stderr or b'') if isinstance(error.stdout or b'',bytes) else (error.stdout or '')+(error.stderr or '')
        if isinstance(captured,bytes):captured=captured.decode('utf-8',errors='replace')
        detail+='\n'+captured[-12000:]
        detail+=critical_game_log(log)
        detail+=packet_report_diagnostics(root/'instances/default')
        raise RuntimeError(f'Native distribution {phase} exceeded its time budget: {detail}') from error
    (root/f'{native_phase}.log').write_text(result.stdout+'\n'+result.stderr,encoding='utf-8')
    if result.returncode or not marker.is_file():
        detail=(result.stdout+result.stderr)[-18000:]
        if marker.is_file():detail+='\n'+marker.read_text(encoding='utf-8')
        game_log=root/'instances/default/logs/latest.log'
        if game_log.is_file():detail+='\n'+game_log.read_text(encoding='utf-8',errors='replace')[-18000:]
        game=root/'instances/default'
        reports=sorted([*game.glob('crash-reports/crash-*.txt'),*game.glob('hs_err_pid*.log')],key=lambda p:p.name)
        if reports:
            report=reports[-1]
            if report.is_file() and not report.is_symlink():
                with report.open('rb') as stream:
                    stream.seek(max(0,report.stat().st_size-16000));detail+='\nCrash diagnostic: '+stream.read(16000).decode('utf-8',errors='replace')
        detail+=critical_game_log(game_log)
        detail+=packet_report_diagnostics(game)
        raise RuntimeError(f'Native distribution phase {phase} exited {result.returncode}: {detail}')
    proof=validate(root,data,target,native_phase)
    if before is not None and (root/'installed.json').read_bytes()!=before:raise ValueError('Offline game restart changed active release')
    if phase=='restart':
        previous=load(root/'instances/default/distribution-create.json')
        if previous['java_home']!=proof['java_home'] or previous['client_sha256']!=proof['client_sha256']:raise ValueError('Restart changed runtime/client fixture bytes')
    print(f'PASS native {target} install/update/play and disposable world: {phase}; unpublished local transport, separate test companion, NOT production/hardware/account acceptance',flush=True)

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--binary',type=Path,required=True);p.add_argument('--data',type=Path,required=True)
    p.add_argument('--target',choices=TARGETS,required=True);p.add_argument('--phase',choices=['create','restart'],required=True)
    p.add_argument('--bundle',type=Path);p.add_argument('--probe',type=Path)
    a=p.parse_args()
    try:run(a.binary,a.data,a.target,a.phase,a.bundle,a.probe)
    except Exception as error:
        # Test-only local accounts, no credential/environment dump. Retain bounded game
        # diagnostics as annotations when artifact/log blob hosts cannot be read locally.
        if os.environ.get('GITHUB_ACTIONS')=='true':
            text=str(error)[-24000:]
            for start in range(0,len(text),3000):
                part=text[start:start+3000].replace('%','%25').replace('\r','%0D').replace('\n','%0A')
                print('::error::'+part,flush=True)
        raise
