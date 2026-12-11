#!/usr/bin/env python3
"""Real native offline fixture acceptance: switch one mod, restart, roll back, restart.

Synthetic JARs/receipts test local selection mechanics, NOT real API identity,
newer-release discovery, actual downloads, compatibility or mod/game execution.
Never use an existing user data root.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import zipfile

OWNER = b'Unknown Nova disposable offline replacement fixture v1\n'
PHASES = ('replacement-forward', 'replacement-rollback', 'replacement-restore')


def seed(data):
    data.mkdir(parents=True, exist_ok=False)
    (data/'replacement-smoke-owned.txt').write_bytes(OWNER)
    (data/'settings.json').write_text(json.dumps({'memory_mb': 4096, 'java_path': '', 'auto_update': False, 'offline_mode': True}))
    sentinel = data/'instances/default/saves/foreign-world/sentinel.txt'
    sentinel.parent.mkdir(parents=True); sentinel.write_bytes(b'retain-user-data')
    folder = data/'custom-mods/26.2'; folder.mkdir(parents=True)
    receipts = data/'modrinth-receipts'; receipts.mkdir()
    artifacts = {}
    for name, version, project, mod_id, provides in [
        ('Old.jar', 'Version1', 'Proj1234', 'example', []), ('New.jar', 'Version2', 'Proj1234', 'example', []),
        ('Other.jar', 'Version3', 'Else1234', 'other', []), ('Alias.jar', 'Version4', 'Proj1234', 'alias', ['example']),
        ('Duplicate.jar', 'Version5', 'Proj1234', 'example', ['other']),
        ('OtherProject.jar', 'Version6', 'Else1234', 'example', []), ('SameVersion.jar', 'Version1', 'Proj1234', 'wrong', [])]:
        jar = folder/name
        with zipfile.ZipFile(jar, 'w', compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr('fabric.mod.json', json.dumps({'schemaVersion': 1, 'id': mod_id, 'version': version, 'environment': 'client', 'provides': provides}))
        raw = jar.read_bytes()
        artifact = {'file': name, 'sha256': hashlib.sha256(raw).hexdigest(), 'size': len(raw)}
        artifacts[name] = artifact
        receipt = {'schema': 1, 'artifact': artifact, 'project_id': project, 'version_id': version,
                   'url': f'https://cdn.modrinth.com/data/{project}/versions/{version}/{name}', 'sha512': hashlib.sha512(raw).hexdigest()}
        (receipts/(hashlib.sha256(name.encode()).hexdigest()+'.json')).write_text(json.dumps(receipt))
    pack = {'schema': 1, 'name': 'Replacement fixture', 'minecraft': '26.2', 'loader': 'fabric', 'mods': [artifacts['Other.jar'], artifacts['Old.jar']]}
    (data/'active-modpack.json').write_text(json.dumps(pack))
    return artifacts, pack


def validate(value, phase, data, artifacts, original):
    if value.get('phase') != phase or value.get('error') or value.get('replacement_checked') is not True or value.get('fixture_only') is not True:
        raise ValueError('Missing actual native fixture acceptance')
    if value.get('network_used') is not False or value.get('mod_executed') is not False: raise ValueError('Fixture claims unexpected network/mod execution')
    status = value['status']
    if Path(status['data_path']).resolve() != data or status['account'] is not None or status['installed'] is not None or status['settings']['offline_mode'] is not True:
        raise ValueError('Wrong root/account/installation/offline status')
    switched = dict(original, mods=[artifacts['Other.jar'], artifacts['New.jar']])
    before, after = (original, switched) if phase == 'replacement-forward' else (switched, original) if phase == 'replacement-rollback' else (original, original)
    if value.get('before') != before or value.get('after') != after: raise ValueError('Native switch lost unrelated selection/order or restart persistence')
    if json.loads((data/'active-modpack.json').read_text()) != after: raise ValueError('Disk active selection differs')
    if phase != 'replacement-restore':
        raw = json.dumps(before, separators=(',', ':'), ensure_ascii=False).encode()
        expected = hashlib.sha256(raw).hexdigest()
        if value.get('backup_id') != expected: raise ValueError('Wrong original-selection backup ID')
        snapshot = data/'modpacks'/f'{expected}.json'
        if snapshot.is_symlink() or snapshot.read_bytes() != raw: raise ValueError('Original selection not immutably snapshotted')
    elif value.get('backup_id') is not None: raise ValueError('Read-only restart invented a mutation')


def run(binary, data):
    binary, data = binary.resolve(strict=True), data.resolve()
    artifacts, original = seed(data)
    immutable = {p.relative_to(data): p.read_bytes() for folder in ('custom-mods', 'modrinth-receipts') for p in (data/folder).rglob('*') if p.is_file()}
    for phase in PHASES:
        env = dict(os.environ, NOVA_NATIVE_SMOKE_DIR=str(data), NOVA_NATIVE_SMOKE_PHASE=phase, NOVA_REPLACEMENT_SMOKE='1')
        result = subprocess.run([str(binary), '--offline'], env=env, capture_output=True, text=True, errors='replace', timeout=120)
        if result.returncode:
            error = data/'replacement-smoke-error.json'
            raise ValueError(f'Native {phase} exited {result.returncode}: '+(error.read_text() if error.is_file() else result.stdout+result.stderr)[-10000:])
        value = json.loads((data/f'native-smoke-{phase}.json').read_text())
        validate(value, phase, data, artifacts, original)
        current = {p.relative_to(data): p.read_bytes() for folder in ('custom-mods', 'modrinth-receipts') for p in (data/folder).rglob('*') if p.is_file()}
        if current != immutable: raise ValueError('JARs/receipts changed or files added/deleted')
        if (data/'instances/default/saves/foreign-world/sentinel.txt').read_bytes() != b'retain-user-data': raise ValueError('Foreign world changed')
        if (data/'releases').exists() or (data/'minecraft-cache').exists(): raise ValueError('Fixture installed/executed game')
        print(f'PASS actual native {phase}: offline one-slot selection, preserved files, backup, no mod execution', flush=True)
    (data/'replacement-evidence.json').write_text(json.dumps({'schema': 1, 'fixture_only': True, 'native_phases': list(PHASES), 'network_used': False, 'os_network_isolation': False, 'mod_executed': False}, indent=2)+'\n')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--binary', required=True, type=Path)
    parser.add_argument('--data', required=True, type=Path)
    args = parser.parse_args()
    run(args.binary, args.data)
