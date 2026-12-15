#!/usr/bin/env python3
"""CI-only real native launcher -> production client -> saved world -> offline restart.

Uses new disposable data only, never logs in, never publishes, never fetches a release
from a substitute server. Fixture mode seeds a verified build; public mode uses
real nova_install against the published preview channel. Linux restore requires a
loopback-only OS namespace; other systems check native gates, NOT network isolation.
"""
import argparse
import hashlib
import json
import os
import platform
import re
import sys
from pathlib import Path
import shutil
import subprocess
import zipfile

OWNED = 'Unknown Nova disposable launcher-to-world CI data v1\n'
SENTINEL = Path('instances/default/saves/foreign-world/sentinel.txt')


def game_directory(data):
    pointer = data/'selected-pack-instance.json'
    if pointer.is_symlink(): raise ValueError('Symlink instance selection')
    if not pointer.exists(): return data/'instances/default'
    identity = json.loads(pointer.read_text(encoding='utf-8'))
    if identity is None: return data/'instances/default'
    if not isinstance(identity, str) or not re.fullmatch(r'[0-9a-f]{64}', identity): raise ValueError('Invalid selected game identity')
    game = data/'pack-instances'/identity/'game'
    if any(p.is_symlink() for p in [data/'pack-instances', game.parent, game]): raise ValueError('Symlink game target')
    return game



def proof_hash(path):
    if path.is_symlink() or not path.is_file():
        raise ValueError('Missing/linked world context proof')
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def world_context(data, source):
    """Independent create/restore binding; only disposable test data, never production IPC."""
    if source not in ('fixture','public'): raise ValueError('Unknown world context source')
    game=game_directory(data)
    identity=json.loads((data/'selected-pack-instance.json').read_text(encoding='utf-8')) if source=='fixture' else None
    if (source=='fixture' and (identity is None or game==data/'instances/default')) or (source=='public' and game!=data/'instances/default'):
        raise ValueError('World context instance/source mismatch')
    harness=data/'custom-mods/26.2/unknown-nova-launcher-harness.jar'
    harness_hash=proof_hash(harness)
    if source=='fixture' and proof_hash(game.parent/'custom-mods/26.2'/harness.name)!=harness_hash:
        raise ValueError('World context isolated mod copy changed')
    return {'schema':1,'source':source,'platform':list(host_platform()),'instance_id':identity,
            'game_directory':game.relative_to(data).as_posix(),'harness_sha256':harness_hash,
            'installed_sha256':proof_hash(data/'installed.json'),
            'create_native_sha256':proof_hash(data/'native-smoke-game-create.json'),
            'create_marker_sha256':proof_hash(game/'launcher-world-create-pass.txt'),
            'java_proof_sha256':proof_hash(data/'managed-java-proof.json'),
            'level_before_sha256':proof_hash(game/'saves/nova-launcher-disposable/level.dat')}


def validate_world_context(data, source, after_restart=False):
    path=data/'launcher-world-context.json'
    if path.is_symlink() or not path.is_file() or path.stat().st_size>4096:
        raise ValueError('Missing/linked/oversized saved world context')
    expected=json.loads(path.read_text(encoding='utf-8'));actual=world_context(data,source)
    if after_restart:
        expected={k:v for k,v in expected.items() if k!='level_before_sha256'}
        actual={k:v for k,v in actual.items() if k!='level_before_sha256'}
    if expected!=actual: raise ValueError('World context changed between launcher processes')
    return actual

def catalog_stdin(env, phase, source):
    """Do not put CI credentials in child args, files, webview or game environment."""
    token = env.pop('NOVA_CATALOG_JOB_TOKEN', None)
    env.pop('GH_TOKEN', None)
    env.pop('GITHUB_TOKEN', None)
    env.pop('NOVA_CATALOG_CI_AUTH', None)
    if token is None: return None
    if phase != 'create' or source != 'public':
        raise ValueError('CI catalog authorization requires public create phase')
    if env.get('GITHUB_ACTIONS') != 'true':
        raise ValueError('CI catalog authorization requires GitHub Actions')
    if not 16 <= len(token) <= 4096 or not re.fullmatch(r'[A-Za-z0-9._~+/-]+=*', token):
        raise ValueError('Unsupported CI bearer-token format/size (value not logged)')
    env['NOVA_CATALOG_CI_AUTH'] = 'stdin'  # Mode only, not the credential.
    return token


def validate(value, phase, data, source='fixture'):
    if value.get('phase') != f'game-{phase}' or value.get('launched') is not True:
        raise ValueError('Missing real launch result')
    for key in ('initial', 'status'):
        status = value[key]
        if Path(status['data_path']).resolve() != data:
            raise ValueError('Wrong native data directory')
        expected_account = None if key == 'initial' and phase == 'create' else {'name': 'Local_Nova', 'microsoft': False}
        expected_uninstalled = key == 'initial' and phase == 'create' and source == 'public'
        installation_ok = status['installed'] is None if expected_uninstalled else bool(status['installed'])
        if status['account'] != expected_account or not installation_ok:
            raise ValueError('Wrong profile or missing production client')
        if status['settings']['offline_mode'] is not (phase == 'restore') or status['settings']['auto_update'] is not False or status['settings']['java_path'] != '':
            raise ValueError('Wrong native offline/update mode')
    before_play = value.get('installed_before_play')
    if not before_play or before_play != value['status']['installed']:
        raise ValueError('Release changed during launch')
    if not (source == 'public' and phase == 'create') and value['initial']['installed'] != before_play:
        raise ValueError('Unexpected installation change')
    if value.get('modpack_checked') is not True or value.get('files_verified') is not True or value.get('mrpack_checked') is not True: raise ValueError('Missing real modpack selection proof')
    if source == 'fixture' and (value.get('optional_checked') is not True or value.get('plain_checked') is not True): raise ValueError('Missing explicit optional harness selection proof')
    if value.get('archive_checked') is not (source=='fixture' and phase=='restore'): raise ValueError('Missing real-world archive/restore proof')
    if value.get('source') != source or value.get('offline_commands_blocked') != (12 if phase == 'restore' else 0):
        raise ValueError('Missing input-source or native offline-gate proof')


def host_platform():
    os_name = {'linux': 'linux', 'darwin': 'osx', 'win32': 'windows'}.get(sys.platform)
    arch = {'x86_64': 'x64', 'amd64': 'x64', 'aarch64': 'aarch64', 'arm64': 'aarch64'}.get(platform.machine().lower())
    if os_name is None or arch is None:
        raise ValueError('Unsupported managed Java smoke platform')
    return os_name, arch


def validate_java_proof(data, phase, manifest):
    """Require the actual JVM to be the new pinned Temurin in this launcher's own cache."""
    proof = json.loads((game_directory(data)/f'launcher-java-{phase}.json').read_text(encoding='utf-8'))
    if proof.get('phase') != phase or proof.get('java_feature') != 25:
        raise ValueError('Wrong actual JVM phase or Java major')
    os_name, arch = host_platform()
    packages = [p for p in manifest['java_packages'] if p['vendor'] == 'temurin' and p['major'] == 25 and p['os'] == os_name and p['arch'] == arch]
    if len(packages) != 1 or not re.fullmatch(r'[0-9a-f]{64}', packages[0]['sha256']):
        raise ValueError('Missing/ambiguous pinned Java package')
    package = packages[0]
    root = (data/'minecraft-cache/runtimes').resolve(strict=True)
    if not root.is_relative_to(data):
        raise ValueError('Managed runtime escaped disposable data')
    cache = root/f'temurin_25_{os_name}_{arch}'
    installation = (cache/package['sha256']).resolve(strict=True)
    home = Path(proof['java_home']).resolve(strict=True)
    executable = Path(proof['java_executable']).resolve(strict=True)
    names = ['java.exe', 'javaw.exe'] if os_name == 'windows' else ['java']
    if (not installation.is_relative_to(root) or not home.is_relative_to(installation)
            or executable.parent != home/'bin' or executable.name not in names or not executable.is_file()):
        raise ValueError('Actual JVM is not the pinned managed runtime')
    if (cache/'active').read_text(encoding='utf-8').strip() != package['sha256']:
        raise ValueError('Managed Java active pointer mismatch')
    with executable.open('rb') as stream:
        digest = hashlib.file_digest(stream, 'sha256').hexdigest()
    return {'schema': 1, 'archive_sha256': package['sha256'], 'java_home': str(home),
            'java_executable': str(executable), 'executable_sha256': digest, 'java_feature': 25,
            'java_runtime_version': proof['java_runtime_version']}


def run(binary, data, phase, release=None, harness=None, source='fixture'):
    binary = binary.resolve(strict=True)
    data = data.resolve()
    if source not in ('fixture', 'public'): raise ValueError('Unknown input source')
    if phase == 'create':
        if harness is None or (source == 'fixture' and release is None) or (source == 'public' and release is not None):
            raise ValueError('Create needs --harness and either fixture --release or --source public, never both')
        harness = harness.resolve(strict=True)
        if release is not None: release = release.resolve(strict=True)
        # Never let input paths be interpreted as destinations inside new test data.
        data.mkdir(parents=True, exist_ok=False)
        (data/'launcher-smoke-owned.txt').write_bytes(OWNED.encode('utf-8'))
        (data/'launcher-smoke-source.txt').write_text(source, encoding='utf-8')
        if source == 'fixture':
            fixture = data/'fixture-release'
            fixture.mkdir()
            for name in ('unknown-nova-release.json', 'unknown-nova.jar', 'fabric-api.jar', 'fabric-profile.json', 'minecraft-profile.json'):
                shutil.copyfile(release/name, fixture/name)
        mods = data/'custom-mods/26.2'
        mods.mkdir(parents=True)
        shutil.copyfile(harness, mods/'unknown-nova-launcher-harness.jar')
        index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': 'ci-1', 'name': 'Launcher World Harness',
                 'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'},
                 'files': [{'path': 'mods/unknown-nova-launcher-harness.jar', 'hashes': {'sha512': hashlib.sha512(harness.read_bytes()).hexdigest()},
                            'fileSize': harness.stat().st_size, 'downloads': ['https://cdn.modrinth.com/fixture-never-fetched.jar']}]}
        if source == 'fixture': index['files'][0]['env'] = {'client':'optional','server':'unsupported'}
        with zipfile.ZipFile(data/'world-harness.mrpack', 'w', compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr('modrinth.index.json', json.dumps(index))

        sentinel = data/SENTINEL
        sentinel.parent.mkdir(parents=True)
        sentinel.write_text('retain-user-data', encoding='utf-8')
        (data/'settings.json').write_text(json.dumps({'memory_mb': 2048, 'java_path': '', 'auto_update': False, 'offline_mode': False}), encoding='utf-8')
    elif phase == 'restore':
        if (data/'launcher-smoke-owned.txt').read_text(encoding='utf-8') != OWNED:
            raise ValueError('Not our disposable smoke data')
        if not (data/'native-smoke-game-create.json').is_file():
            raise ValueError('Create phase has not passed')
        if not (game_directory(data)/'saves/nova-launcher-disposable/level.dat').is_file():
            raise ValueError('No saved world to reopen')
        saved_source = (data/'launcher-smoke-source.txt').read_text(encoding='utf-8')
        if saved_source not in ('fixture', 'public'): raise ValueError('Unknown saved source')
        source = saved_source
        # Linux proves OS network isolation. Windows/macOS here prove native gates only;
        # do NOT advertise those two as externally network-isolated acceptance.
        if sys.platform == 'linux':
            require_loopback_namespace()
        validate_world_context(data,source)
    else:
        raise ValueError('Invalid phase')
    return execute_phase(binary, data, phase, source)


def require_loopback_namespace():
    links = json.loads(subprocess.check_output(['ip', '-j', 'link', 'show'], text=True))
    routes = json.loads(subprocess.check_output(['ip', '-j', 'route', 'show', 'table', 'all'], text=True))
    if [link['ifname'] for link in links] != ['lo'] or any(r.get('dev') != 'lo' for r in routes):
        raise ValueError('Offline restore requires an OS namespace with loopback only')


def execute_phase(binary, data, phase, source):
    marker = data/f'native-smoke-game-{phase}.json'
    game_marker = game_directory(data)/f'launcher-world-{phase}-pass.txt'
    if marker.exists() or game_marker.exists():
        raise ValueError('Refusing stale launcher/game result')
    (game_directory(data)/'launcher-game-phase.txt').write_text(phase, encoding='utf-8')
    if phase == 'create' and ((data/'minecraft-cache').exists() or (data/'profile-selection.json').exists()):
        raise ValueError('Create must start without a Minecraft/Java cache or profile preference')
    before = (data/'installed.json').read_bytes() if phase == 'restore' else None
    env = dict(os.environ, NOVA_NATIVE_SMOKE_DIR=str(data), NOVA_NATIVE_SMOKE_PHASE=f'game-{phase}')
    catalog_input = catalog_stdin(env, phase, source)
    completed = subprocess.run([str(binary)] + (['--offline'] if phase == 'restore' else []), env=env,
                               input=catalog_input, capture_output=True, text=True, errors='replace', timeout=960)
    game = game_directory(data)
    game_marker = game/f'launcher-world-{phase}-pass.txt'
    log = completed.stdout + '\n' + completed.stderr
    (data/f'launcher-smoke-{phase}.log').write_text(log, encoding='utf-8')
    if completed.returncode:
        error = data/'native-smoke-error.json'
        if error.is_file(): log += '\n' + error.read_text(encoding='utf-8')
        game_log = game/'logs/latest.log'
        if game_log.is_file(): log += '\nGAME LOG:\n' + game_log.read_text(encoding='utf-8', errors='replace')[-16000:]
        reports = sorted((game/'crash-reports').glob('*-client.txt'))
        reports += sorted(game.glob('hs_err_pid*.log'))
        if sys.platform == 'darwin':
            diagnostics = Path.home()/'Library/Logs/DiagnosticReports'
            # Disposable CI runner only; native JVM failure may not make a Minecraft report.
            reports += sorted(diagnostics.glob('java*.ips'), key=lambda p: p.stat().st_mtime)[-1:]
        for report in reports[-2:]:
            log += '\nCRASH HEAD:\n' + report.read_text(encoding='utf-8', errors='replace')[:12000]
        raise RuntimeError(f'Native launcher game phase {phase} exited {completed.returncode}: {log[-30000:]}')
    value = json.loads(marker.read_text(encoding='utf-8'))
    validate(value, phase, data, source)
    proof = game_marker.read_text(encoding='utf-8')
    if f'phase={phase}' not in proof or 'server gold block verified' not in proof:
        raise ValueError('Missing server-side world persistence proof')
    if not (game_directory(data)/'saves/nova-launcher-disposable/level.dat').is_file():
        raise ValueError('Game did not save a real world')
    if (data/SENTINEL).read_text(encoding='utf-8') != 'retain-user-data':
        raise ValueError('Foreign world changed')
    pointer = (data/'installed.json').read_bytes()
    if before is not None and pointer != before:
        raise ValueError('Offline restart changed active release')
    installed = json.loads(pointer)
    selection = json.loads((data/'profile-selection.json').read_text(encoding='utf-8'))
    if selection != {'schema': 1, 'profile': {'kind': 'offline', 'name': 'Local_Nova'}}:
        raise ValueError('Profile created through native IPC was not persisted')
    if source == 'fixture':
        instance_id = json.loads((data/'selected-pack-instance.json').read_text(encoding='utf-8'))
        if value.get('instance_id') != instance_id or game == data/'instances/default': raise ValueError('Isolated world instance not selected')
        plan = json.loads((game.parent/'installation.json').read_text(encoding='utf-8'))
        if hashlib.sha256(json.dumps(plan, separators=(',', ':'), ensure_ascii=False).encode()).hexdigest() != instance_id: raise ValueError('Instance identity differs')
        pack = plan['pack']
        if (data/'active-modpack.json').exists(): raise ValueError('Isolated pack touched standard mod selection')
        if (data/'instances/default/saves/nova-launcher-disposable').exists(): raise ValueError('World created in default instead of isolated instance')
        if plan['overrides']['files'] or plan['overrides']['server_files'] or plan['overrides']['client_replacements']: raise ValueError('Plain pack unexpectedly contains seeds')
    else:
        pack = json.loads((data/'active-modpack.json').read_text(encoding='utf-8'))
    harness = data/'custom-mods/26.2/unknown-nova-launcher-harness.jar'
    expected = {'file': harness.name, 'sha256': hashlib.sha256(harness.read_bytes()).hexdigest(), 'size': harness.stat().st_size}
    if pack['mods'] != [expected] or value.get('modpack') != pack:
        raise ValueError('Harness not explicitly selected/persisted through modpack IPC')
    if source == 'fixture':
        copy = game.parent/'custom-mods/26.2'/harness.name
        if copy.read_bytes() != harness.read_bytes(): raise ValueError('Installed harness mod copy differs')
    with zipfile.ZipFile(data/'world-harness.mrpack') as archive:
        index = json.loads(archive.read('modrinth.index.json'))
        if source == 'fixture':
            if archive.namelist() != ['modrinth.index.json']: raise ValueError('Plain world archive contains extra payload')
            content = archive.read('modrinth.index.json')
            expected_pin = hashlib.sha256(json.dumps([[['modrinth.index.json',len(content),hashlib.sha256(content).hexdigest()]],[],0,0],separators=(',', ':')).encode()).hexdigest()
            if plan['overrides']['source_sha256'] != expected_pin: raise ValueError('Plain world content pin differs')
    entry = index['files'][0]
    if source == 'fixture' and entry.get('env') != {'client':'optional','server':'unsupported'}: raise ValueError('World harness was not explicitly optional')
    if entry['fileSize'] != harness.stat().st_size or entry['hashes']['sha512'] != hashlib.sha512(harness.read_bytes()).hexdigest():
        raise ValueError('mrpack index does not identify world harness')
    if (game/'mods/unknown-nova-launcher-harness.jar').exists():
        raise ValueError('Test harness bypassed modpack selection')
    java_proof = validate_java_proof(data, phase, installed['manifest'])
    java_state = data/'managed-java-proof.json'
    if phase == 'create':
        if java_state.exists(): raise ValueError('Refusing stale managed Java proof')
        java_state.write_text(json.dumps(java_proof, indent=2)+'\n', encoding='utf-8')
    elif json.loads(java_state.read_text(encoding='utf-8')) != java_proof:
        raise ValueError('Offline restart changed the actual Java executable or version')
    directory = data/'releases'/installed['manifest_sha256']
    for artifact in installed['manifest']['files']:
        content = (directory/artifact['name']).read_bytes()
        if len(content) != artifact['size'] or hashlib.sha256(content).hexdigest() != artifact['sha256']:
            raise ValueError('Managed production file changed')
    context_file=data/'launcher-world-context.json'
    if phase=='create':
        with context_file.open('x',encoding='utf-8') as output:
            json.dump(world_context(data,source),output,sort_keys=True);output.write('\n')
    else:
        context=validate_world_context(data,source,after_restart=True)
        evidence={'schema':1,'context':context,'world_saved':True,'server_gold_block_verified':True,
                  'archive_restored':source=='fixture','native_online_gates_blocked':12,
                  'os_network_isolated':sys.platform=='linux',
                  'restore_marker_sha256':proof_hash(game/'launcher-world-restore-pass.txt'),
                  'restore_native_sha256':proof_hash(data/'native-smoke-game-restore.json'),
                  'level_after_sha256':proof_hash(game/'saves/nova-launcher-disposable/level.dat')}
        with (data/'launcher-world-evidence.json').open('x',encoding='utf-8') as output:
            json.dump(evidence,output,sort_keys=True);output.write('\n')
    print(f'PASS real native nova_play -> pinned managed Java 25 -> production Nova -> IPC-created local profile -> world ({phase}); foreign data retained', flush=True)


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--binary', type=Path, required=True)
    p.add_argument('--data', type=Path, required=True)
    p.add_argument('--phase', choices=['create', 'restore'], required=True)
    p.add_argument('--release', type=Path)
    p.add_argument('--harness', type=Path)
    p.add_argument('--source', choices=['fixture', 'public'], default='fixture')
    a = p.parse_args()
    try:
        run(a.binary, a.data, a.phase, a.release, a.harness, a.source)
    except Exception as error:
        text = str(error)
        for i in range(0, len(text), 3000):
            print('::error::' + text[i:i+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
        raise SystemExit(1)
