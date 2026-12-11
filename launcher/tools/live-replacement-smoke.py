#!/usr/bin/env python3
"""Opt-in real two-version API/CDN acceptance; never executes downloaded mods.

Only Other.jar is synthetic (retained unrelated selection). Python fetches metadata,
not JARs; native prepare/download/apply/replacement paths must create all other files.
"""
import argparse
from datetime import datetime
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import re
import subprocess
import urllib.request
import zipfile

spec = importlib.util.spec_from_file_location('cdn_driver', Path(__file__).with_name('modrinth-smoke.py'))
cdn = importlib.util.module_from_spec(spec)
spec.loader.exec_module(cdn)
OWNER = b'Unknown Nova disposable live Modrinth replacement test v1\n'
PHASES = ('live-replacement-forward', 'live-replacement-rollback', 'live-replacement-restore')


def timestamp(value):
    if not isinstance(value, str) or len(value) > 64: raise ValueError('Invalid publication timestamp')
    date = datetime.fromisoformat(value.replace('Z', '+00:00'))
    if date.tzinfo is None: raise ValueError('Publication timestamp must include timezone')
    return date


def select_pair(versions):
    if not isinstance(versions, list) or len(versions) > 512: raise ValueError('Invalid/big version list')
    candidates = [v for v in versions if isinstance(v, dict) and v.get('project_id') == cdn.PROJECT and v.get('version_type') == 'release'
                  and '26.2' in v.get('game_versions', []) and 'fabric' in v.get('loaders', [])]
    candidates.sort(key=lambda v: (timestamp(v.get('date_published')), v.get('id', '')), reverse=True)
    if len(candidates) < 2: raise ValueError('Two real stable Sodium Fabric-26.2 versions required; no synthetic fallback')
    newer, older = candidates[:2]
    if timestamp(newer['date_published']) <= timestamp(older['date_published']): raise ValueError('Two strictly ordered real publication dates required')
    pair = {'schema': 1, 'project_id': cdn.PROJECT}
    for key, raw in [('old', older), ('new', newer)]:
        pin = cdn.select_pin([raw])
        if not re.fullmatch(r'[A-Za-z0-9]{8}', pin['version_id']): raise ValueError('Exact Modrinth ID required')
        pin['published'] = raw['date_published']; pin['target'] = f"mr-{cdn.PROJECT}-{pin['version_id']}.jar"
        pair[key] = pin
    if pair['old']['version_id'] == pair['new']['version_id'] or pair['old']['sha512'] == pair['new']['sha512']:
        raise ValueError('Two distinct IDs and real JAR hashes required')
    return pair


def fetch_pair():
    request = urllib.request.Request(cdn.API, headers={'User-Agent': 'UnknownNovaLauncher-CI/0.1.0 (github.com/LeoGoettlinger/Unknown-Nova)'})
    with urllib.request.build_opener(cdn.NoRedirect()).open(request, timeout=45) as response:
        if response.status != 200: raise ValueError('Metadata HTTP status not 200')
        raw = response.read(2*1024*1024+1)
    if len(raw) > 2*1024*1024: raise ValueError('Metadata exceeds limit')
    return select_pair(json.loads(raw))


def seed(data, pin):
    data.mkdir(parents=True, exist_ok=False)
    (data/'live-replacement-owned.txt').write_bytes(OWNER)
    (data/'live-replacement-pin.json').write_text(json.dumps(pin, indent=2)+'\n')
    (data/'settings.json').write_text(json.dumps({'memory_mb': 4096, 'java_path': '', 'auto_update': False, 'offline_mode': False}))
    sentinel = data/'instances/default/saves/foreign-world/sentinel.txt'; sentinel.parent.mkdir(parents=True); sentinel.write_bytes(b'retain-user-data')
    folder = data/'custom-mods/26.2'; folder.mkdir(parents=True)
    with zipfile.ZipFile(folder/'Other.jar', 'w') as archive:
        archive.writestr('fabric.mod.json', json.dumps({'schemaVersion': 1, 'id': 'nova_retained_fixture', 'version': '1', 'environment': 'client'}))
    other = artifact(folder/'Other.jar')
    (data/'active-modpack.json').write_text(json.dumps(pack(other)))
    return other


def artifact(path):
    return {'file': path.name, 'sha256': digest(path), 'size': path.stat().st_size}


def digest(path):
    sha = hashlib.sha256()
    with path.open('rb') as stream:
        for block in iter(lambda: stream.read(65536), b''): sha.update(block)
    return sha.hexdigest()


def pack(other, selected=None):
    return {'schema': 1, 'name': 'Real replacement acceptance', 'minecraft': '26.2', 'loader': 'fabric', 'mods': [other]+([selected] if selected else [])}


def verify_downloads(data, pin, downloads, updates):
    if not isinstance(downloads, list) or len(downloads) != 2 or not isinstance(updates, list) or len(updates) != 2:
        raise ValueError('Missing two native download/API identity proofs')
    expected_receipts, expected_archives, artifacts = set(), set(), {}
    for key, proof, update in zip(('old', 'new'), downloads, updates):
        entry = pin[key]; version = entry['version_id']; target = entry['target']
        jar = data/'custom-mods/26.2'/target
        if jar.is_symlink() or not jar.is_file() or jar.stat().st_size != entry['size']: raise ValueError('Missing/nonregular/wrong-sized real JAR')
        sha512 = hashlib.sha512()
        with jar.open('rb') as stream:
            for block in iter(lambda: stream.read(65536), b''): sha512.update(block)
        if sha512.hexdigest() != entry['sha512']: raise ValueError('Real JAR differs from independent public pin')
        actual = artifact(jar); artifacts[key] = actual
        if proof.get('artifact') != actual or proof.get('version_id') != version: raise ValueError('Native artifact proof differs')
        with zipfile.ZipFile(jar) as archive:
            entries = [e for e in archive.infolist() if e.filename == 'fabric.mod.json']
            if len(entries) != 1 or entries[0].file_size > 256*1024: raise ValueError('Invalid real Fabric metadata')
            with archive.open(entries[0]) as stream: metadata = json.loads(stream.read(256*1024+1))
        if metadata.get('id') != 'sodium': raise ValueError('Not the independently expected Sodium mod')
        receipt = data/'modrinth-receipts'/(hashlib.sha256(target.encode()).hexdigest()+'.json'); expected_receipts.add(receipt)
        if receipt.is_symlink() or not receipt.is_file() or receipt.stat().st_size > 16*1024: raise ValueError('Invalid receipt')
        if json.loads(receipt.read_text()) != {'schema': 1, 'artifact': actual, 'project_id': pin['project_id'], 'version_id': version, 'url': entry['url'], 'sha512': entry['sha512']}:
            raise ValueError('Receipt differs from independent public pin')
        fingerprint = proof.get('metadata_sha256', '')
        if not re.fullmatch(r'[a-f0-9]{64}', fingerprint): raise ValueError('Invalid metadata fingerprint')
        path = data/'modrinth-packs'/f"{pin['project_id']}-{version}-{fingerprint}.mrpack"; expected_archives.add(path)
        if proof.get('archive_path') != str(path) or path.is_symlink() or not path.is_file() or path.stat().st_size > 1024*1024: raise ValueError('Invalid draft path')
        with zipfile.ZipFile(path) as archive:
            entries = archive.infolist()
            if len(entries) != 1 or entries[0].filename != 'modrinth.index.json' or entries[0].file_size > 512*1024: raise ValueError('Invalid draft members')
            with archive.open(entries[0]) as stream: raw = stream.read(512*1024+1)
        expected = {'formatVersion': 1, 'game': 'minecraft', 'versionId': version, 'name': 'Modrinth '+pin['project_id'], 'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'}, 'files': [{'path': 'mods/'+target, 'fileSize': entry['size'], 'hashes': {'sha512': entry['sha512']}, 'downloads': [entry['url']]}]}
        if json.loads(raw) != expected or proof.get('source_sha256') != hashlib.sha256(len(raw).to_bytes(8, 'little')+raw+b'["modrinth.index.json"]').hexdigest(): raise ValueError('Draft/fingerprint differs from independent pin')
        if update.get('project_id') != pin['project_id'] or update.get('current_version_id') != version or update.get('file') != target or update.get('issue') is not None or not update.get('title') or not update.get('license'):
            raise ValueError('API did not confirm original downloaded file identity')
    if not any(c['version']['id'] == pin['new']['version_id'] for c in updates[0].get('candidates', [])): raise ValueError('Expected later release absent')
    if set((data/'modrinth-receipts').iterdir()) != expected_receipts or set((data/'modrinth-packs').iterdir()) != expected_archives:
        raise ValueError('Unexpected receipt/draft/staging files')
    return artifacts


def validate(value, phase, data, other, artifacts):
    if value.get('phase') != phase or value.get('error') or value.get('live_downloads') is not True or value.get('replacement_checked') is not True or value.get('mod_executed') is not False or value.get('offline_commands_blocked') != 12:
        raise ValueError('Missing native live-replacement guards')
    for label in ('initial', 'status'):
        status = value[label]
        offline = label == 'status' or phase != PHASES[0]
        if Path(status['data_path']).resolve() != data or status['account'] is not None or status['installed'] is not None or status['settings']['offline_mode'] is not offline: raise ValueError('Wrong root/account/installation/offline state')
    old, new = pack(other, artifacts['old']), pack(other, artifacts['new'])
    before, after = (old, new) if phase == PHASES[0] else (new, old) if phase == PHASES[1] else (old, old)
    if value.get('before') != before or value.get('after') != after or json.loads((data/'active-modpack.json').read_text()) != after: raise ValueError('Selection/order/restart persistence differs')
    if phase != PHASES[0] and (value.get('downloads') is not None or value.get('updates') is not None): raise ValueError('Offline process invented live results')
    if phase != PHASES[2]:
        raw = json.dumps(before, separators=(',', ':'), ensure_ascii=False).encode(); expected = hashlib.sha256(raw).hexdigest()
        snapshot = data/'modpacks'/f'{expected}.json'
        if value.get('backup_id') != expected or snapshot.is_symlink() or snapshot.read_bytes() != raw: raise ValueError('Wrong immutable original-selection backup')
    elif value.get('backup_id') is not None: raise ValueError('Read-only restart mutated selection')


def inventory(data):
    result = {}
    for folder in ('custom-mods', 'modrinth-receipts', 'modrinth-packs'):
        base = data/folder
        if base.is_symlink(): raise ValueError('Symlink inventory directory')
        for path in base.rglob('*'):
            if path.is_symlink(): raise ValueError('Symlink inventory file')
            if path.is_file(): result[str(path.relative_to(data))] = digest(path)
    return result


def run(binary, data):
    binary, data = binary.resolve(strict=True), data.resolve()
    if data.exists(): raise ValueError('Refusing existing data root')
    pin = fetch_pair(); other = seed(data, pin); originals = None; downloads = updates = None
    for phase in PHASES:
        env = dict(os.environ, NOVA_NATIVE_SMOKE_DIR=str(data), NOVA_NATIVE_SMOKE_PHASE=phase, NOVA_MODRINTH_REPLACEMENT_SMOKE='1')
        result = subprocess.run([str(binary)]+([] if phase == PHASES[0] else ['--offline']), env=env, capture_output=True, text=True, errors='replace', timeout=630)
        if result.returncode:
            error = data/'live-replacement-error.json'
            raise ValueError(f'Native {phase} exited {result.returncode}: '+(error.read_text() if error.is_file() else result.stdout+result.stderr)[-12000:])
        value = json.loads((data/f'native-smoke-{phase}.json').read_text())
        if phase == PHASES[0]: downloads, updates = value.get('downloads'), value.get('updates')
        artifacts = verify_downloads(data, pin, downloads, updates)
        validate(value, phase, data, other, artifacts)
        if set(p.name for p in (data/'custom-mods/26.2').iterdir()) != {'Other.jar', pin['old']['target'], pin['new']['target']}: raise ValueError('Unexpected jar/staging files')
        current = inventory(data)
        if originals is not None and current != originals: raise ValueError('JARs/receipts/drafts changed after restart or rollback')
        originals = current
        if artifact(data/'custom-mods/26.2/Other.jar') != other or (data/'instances/default/saves/foreign-world/sentinel.txt').read_bytes() != b'retain-user-data': raise ValueError('Unrelated jar/world changed')
        if (data/'releases').exists() or (data/'minecraft-cache').exists(): raise ValueError('Unexpected game installation')
        print(f'PASS actual native {phase}: independently pinned real downloads/identity, one-slot switch, backup, no mod execution', flush=True)
    (data/'live-replacement-evidence.json').write_text(json.dumps({'schema': 1, 'real_api_cdn_versions': True, 'retained_mod_is_synthetic': True, 'mod_executed': False, 'os_network_isolation': False, 'offline_gates': 12, 'pin': pin, 'inventory_sha256': originals}, indent=2)+'\n')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--binary', required=True, type=Path); parser.add_argument('--data', required=True, type=Path)
    args = parser.parse_args()
    run(args.binary, args.data)
