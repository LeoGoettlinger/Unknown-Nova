#!/usr/bin/env python3
"""CI-only real native launcher -> production client -> saved world -> offline restart.

Uses new disposable data only, never logs in, never publishes, never fetches a release
from a substitute server. The verified build artifact is seeded by a debug-only hook.
The restore invocation MUST be wrapped in an OS network namespace by CI.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess

OWNED = 'Unknown Nova disposable launcher-to-world CI data v1\n'
SENTINEL = Path('instances/default/saves/foreign-world/sentinel.txt')


def validate(value, phase, data):
    if value.get('phase') != f'game-{phase}' or value.get('launched') is not True:
        raise ValueError('Missing real launch result')
    for key in ('initial', 'status'):
        status = value[key]
        if Path(status['data_path']).resolve() != data:
            raise ValueError('Wrong native data directory')
        if status['account'] != {'name': 'Local_Nova', 'microsoft': False} or not status['installed']:
            raise ValueError('Wrong profile or missing production client')
        if status['settings']['offline_mode'] is not (phase == 'restore') or status['settings']['auto_update'] is not False:
            raise ValueError('Wrong native offline/update mode')
    if value['initial']['installed'] != value['status']['installed']:
        raise ValueError('Release changed during launch')


def run(binary, data, phase, release=None, harness=None, java=None):
    binary = binary.resolve(strict=True)
    data = data.resolve()
    if phase == 'create':
        if not all((release, harness, java)):
            raise ValueError('Create needs --release, --harness and --java')
        release, harness, java = release.resolve(strict=True), harness.resolve(strict=True), java.resolve(strict=True)
        # Never let input paths be interpreted as destinations inside new test data.
        data.mkdir(parents=True, exist_ok=False)
        (data/'launcher-smoke-owned.txt').write_text(OWNED, encoding='utf-8')
        fixture = data/'fixture-release'
        fixture.mkdir()
        for name in ('unknown-nova-release.json', 'unknown-nova.jar', 'fabric-api.jar', 'fabric-profile.json', 'minecraft-profile.json'):
            shutil.copyfile(release/name, fixture/name)
        mods = data/'instances/default/mods'
        mods.mkdir(parents=True)
        shutil.copyfile(harness, mods/'unknown-nova-launcher-harness.jar')
        sentinel = data/SENTINEL
        sentinel.parent.mkdir(parents=True)
        sentinel.write_text('retain-user-data', encoding='utf-8')
        (data/'profile-selection.json').write_text(json.dumps({'schema': 1, 'profile': {'kind': 'offline', 'name': 'Local_Nova'}}), encoding='utf-8')
        (data/'settings.json').write_text(json.dumps({'memory_mb': 2048, 'java_path': str(java), 'auto_update': False, 'offline_mode': False}), encoding='utf-8')
    elif phase == 'restore':
        if (data/'launcher-smoke-owned.txt').read_text(encoding='utf-8') != OWNED:
            raise ValueError('Not our disposable smoke data')
        if not (data/'native-smoke-game-create.json').is_file():
            raise ValueError('Create phase has not passed')
        if not (data/'instances/default/saves/nova-launcher-disposable/level.dat').is_file():
            raise ValueError('No saved world to reopen')
        # Require a namespace actually containing loopback only, not just an environment claim.
        links = json.loads(subprocess.check_output(['ip', '-j', 'link', 'show'], text=True))
        routes = json.loads(subprocess.check_output(['ip', '-j', 'route', 'show', 'table', 'all'], text=True))
        if [link['ifname'] for link in links] != ['lo'] or any(r.get('dev') != 'lo' for r in routes):
            raise ValueError('Offline restore requires an OS namespace with loopback only')
    else:
        raise ValueError('Invalid phase')
    marker = data/f'native-smoke-game-{phase}.json'
    game_marker = data/f'instances/default/launcher-world-{phase}-pass.txt'
    if marker.exists() or game_marker.exists():
        raise ValueError('Refusing stale launcher/game result')
    (data/'instances/default/launcher-game-phase.txt').write_text(phase, encoding='utf-8')
    before = (data/'installed.json').read_bytes() if phase == 'restore' else None
    env = dict(os.environ, NOVA_NATIVE_SMOKE_DIR=str(data), NOVA_NATIVE_SMOKE_PHASE=f'game-{phase}')
    completed = subprocess.run([str(binary)] + (['--offline'] if phase == 'restore' else []), env=env,
                               capture_output=True, text=True, errors='replace', timeout=960)
    log = completed.stdout + '\n' + completed.stderr
    (data/f'launcher-smoke-{phase}.log').write_text(log, encoding='utf-8')
    if completed.returncode:
        error = data/'native-smoke-error.json'
        if error.is_file(): log += '\n' + error.read_text(encoding='utf-8')
        game_log = data/'instances/default/logs/latest.log'
        if game_log.is_file(): log += '\nGAME LOG:\n' + game_log.read_text(encoding='utf-8', errors='replace')[-16000:]
        raise RuntimeError(f'Native launcher game phase {phase} exited {completed.returncode}: {log[-22000:]}')
    value = json.loads(marker.read_text(encoding='utf-8'))
    validate(value, phase, data)
    proof = game_marker.read_text(encoding='utf-8')
    if f'phase={phase}' not in proof or 'server gold block verified' not in proof:
        raise ValueError('Missing server-side world persistence proof')
    if not (data/'instances/default/saves/nova-launcher-disposable/level.dat').is_file():
        raise ValueError('Game did not save a real world')
    if (data/SENTINEL).read_text(encoding='utf-8') != 'retain-user-data':
        raise ValueError('Foreign world changed')
    pointer = (data/'installed.json').read_bytes()
    if before is not None and pointer != before:
        raise ValueError('Offline restart changed active release')
    installed = json.loads(pointer)
    directory = data/'releases'/installed['manifest_sha256']
    for artifact in installed['manifest']['files']:
        content = (directory/artifact['name']).read_bytes()
        if len(content) != artifact['size'] or hashlib.sha256(content).hexdigest() != artifact['sha256']:
            raise ValueError('Managed production file changed')
    print(f'PASS real native nova_play -> production Nova -> local profile -> world ({phase}); foreign data retained', flush=True)


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--binary', type=Path, required=True)
    p.add_argument('--data', type=Path, required=True)
    p.add_argument('--phase', choices=['create', 'restore'], required=True)
    p.add_argument('--release', type=Path)
    p.add_argument('--harness', type=Path)
    p.add_argument('--java', type=Path)
    a = p.parse_args()
    try:
        run(a.binary, a.data, a.phase, a.release, a.harness, a.java)
    except Exception as error:
        text = str(error)
        for i in range(0, len(text), 3000):
            print('::error::' + text[i:i+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
        raise SystemExit(1)
