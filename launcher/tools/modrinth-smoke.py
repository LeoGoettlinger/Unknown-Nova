#!/usr/bin/env python3
"""Opt-in CI: native Modrinth discovery/draft + CDN download + inactive offline restart.

Select one public Sodium release for 26.2/Fabric from Modrinth metadata, record its
immutable version/size/SHA-512/CDN URL BEFORE launching the native app. This helper
never downloads the JAR itself; the full-content nova_pack_instance_download
IPC must create it without installing/selecting the pack.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import urllib.parse
import urllib.request
import zipfile

OWNER = 'Unknown Nova disposable live Modrinth CDN test v1\n'
PROJECT = 'AANobbMI'
API = 'https://api.modrinth.com/v2/project/' + PROJECT + '/version?' + urllib.parse.urlencode({'game_versions': '["26.2"]', 'loaders': '["fabric"]'})
TARGET = 'Cdn-Sodium.jar'
MAX_JAR = 128 * 1024 * 1024


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def select_pin(versions):
    if not isinstance(versions, list): raise ValueError('Invalid Modrinth version list')
    compatible = [v for v in versions if isinstance(v, dict) and v.get('project_id') == PROJECT
                  and v.get('version_type') == 'release' and '26.2' in v.get('game_versions', []) and 'fabric' in v.get('loaders', [])]
    if not compatible: raise ValueError('No public stable Sodium 26.2/Fabric release available; no incompatible fallback')
    version = max(compatible, key=lambda v: (v.get('date_published', ''), v.get('id', '')))
    version_id = version.get('id', '')
    if not re.fullmatch(r'[A-Za-z0-9_-]{1,64}', version_id): raise ValueError('Invalid version ID')
    files = [f for f in version.get('files', []) if f.get('primary') is True and f.get('filename', '').endswith('.jar')]
    if len(files) != 1: raise ValueError('Missing/ambiguous primary Sodium JAR')
    file = files[0]
    size, sha512, url = file.get('size', 0), file.get('hashes', {}).get('sha512', ''), file.get('url', '')
    parsed = urllib.parse.urlsplit(url)
    parts = parsed.path.split('/')
    filename = urllib.parse.unquote(parts[-1])
    if not (parsed.scheme == 'https' and parsed.netloc == 'cdn.modrinth.com' and not parsed.query and not parsed.fragment
            and len(parts) == 6 and parts[:3] == ['', 'data', PROJECT] and parts[3:5] == ['versions', version_id]
            and filename == file['filename'] and len(filename) <= 160 and '..' not in filename
            and re.fullmatch(r'[A-Za-z0-9_+][A-Za-z0-9_.+-]*\.jar', filename)):
        raise ValueError('Unexpected CDN URL/filename')
    if not isinstance(size, int) or isinstance(size, bool) or not 0 < size <= MAX_JAR or not re.fullmatch(r'[a-f0-9]{128}', sha512):
        raise ValueError('Invalid immutable CDN size/hash pin')
    return {'schema': 1, 'project_id': PROJECT, 'version_id': version_id, 'version_number': version.get('version_number'),
            'minecraft': '26.2', 'loader': 'fabric', 'url': url, 'size': size, 'sha512': sha512, 'target': TARGET}


def fetch_pin():
    request = urllib.request.Request(API, headers={'User-Agent': 'UnknownNovaLauncher-CI/0.1.0 (github.com/LeoGoettlinger/Unknown-Nova)'})
    with urllib.request.build_opener(NoRedirect()).open(request, timeout=45) as response:
        if response.status != 200: raise ValueError('Modrinth metadata did not return HTTP 200')
        raw = response.read(2 * 1024 * 1024 + 1)
    if len(raw) > 2 * 1024 * 1024: raise ValueError('Modrinth metadata exceeds limit')
    return select_pin(json.loads(raw))


def validate(value, phase, data):
    if value.get('phase') != phase or value.get('inactive') is not True or value.get('download_checked') is not True or value.get('error'):
        raise ValueError('Missing native live-CDN/inactive proof')
    if value.get('offline_commands_blocked') != (12 if phase == 'cdn-restore' else 0): raise ValueError('Missing CDN offline gates')
    for name in ('initial', 'status'):
        status = value[name]
        if Path(status['data_path']).resolve() != data or status['account'] is not None or status['installed'] is not None:
            raise ValueError('CDN test used an account/game installation or wrong root')
        offline = phase == 'cdn-restore' or name == 'status'
        if status['settings']['offline_mode'] is not offline: raise ValueError('CDN offline persistence mismatch')
    if not re.fullmatch(r'[a-f0-9]{64}', value.get('source_sha256', '')): raise ValueError('Missing archive fingerprint')


def verify_draft(data, pin, discovery):
    """Independently read native ZIP output; never create a discovery archive here."""
    if not isinstance(discovery, dict): raise ValueError('Missing native discovery proof')
    for flag in ('consent_checked', 'stale_pin_rejected', 'repeat_unchanged', 'no_jar_before_download'):
        if discovery.get(flag) is not True: raise ValueError('Missing discovery guard: '+flag)
    if discovery.get('project_id') != pin['project_id'] or discovery.get('version_id') != pin['version_id']:
        raise ValueError('Discovery differs from independent project/version pin')
    metadata_hash = discovery.get('metadata_sha256', '')
    if not re.fullmatch(r'[a-f0-9]{64}', metadata_hash): raise ValueError('Invalid metadata pin')
    folder = data/'modrinth-packs'
    expected = folder/f"{pin['project_id']}-{pin['version_id']}-{metadata_hash}.mrpack"
    if discovery.get('archive_path') != str(expected): raise ValueError('Unexpected native draft path')
    if folder.is_symlink() or expected.is_symlink() or not expected.is_file() or expected.stat().st_size > 1024 * 1024:
        raise ValueError('Missing/nonregular/unbounded native draft')
    if list(folder.iterdir()) != [expected]: raise ValueError('Unexpected draft or staging files')
    with zipfile.ZipFile(expected) as archive:
        entries = archive.infolist()
        if len(entries) != 1 or entries[0].filename != 'modrinth.index.json' or entries[0].file_size > 512 * 1024:
            raise ValueError('Native draft must contain exactly one bounded index')
        with archive.open(entries[0]) as entry: raw = entry.read(512 * 1024 + 1)
    index = json.loads(raw)
    expected_index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': pin['version_id'],
        'name': 'Modrinth '+pin['project_id'], 'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'},
        'files': [{'path': f"mods/mr-{pin['project_id']}-{pin['version_id']}.jar", 'fileSize': pin['size'],
                   'hashes': {'sha512': pin['sha512']}, 'downloads': [pin['url']]}]}
    if index != expected_index: raise ValueError('Native index differs from independently pinned metadata')
    digest = hashlib.sha256(len(raw).to_bytes(8, 'little')+raw+b'["modrinth.index.json"]').hexdigest()
    if discovery.get('archive_source_sha256') != digest: raise ValueError('Native draft fingerprint mismatch')
    return hashlib.sha256(expected.read_bytes()).hexdigest()


def verify_disk(data, pin, value):
    jar = data/'custom-mods/26.2'/TARGET
    if jar.is_symlink() or not jar.is_file() or jar.stat().st_size != pin['size']: raise ValueError('Missing/nonregular/wrong-sized native CDN result')
    sha512, sha256 = hashlib.sha512(), hashlib.sha256()
    with jar.open('rb') as source:
        for block in iter(lambda: source.read(65536), b''):
            sha512.update(block); sha256.update(block)
    if sha512.hexdigest() != pin['sha512']: raise ValueError('Native result differs from immutable public CDN pin')
    if value.get('artifact') != {'file': TARGET, 'size': pin['size'], 'sha256': sha256.hexdigest()}: raise ValueError('Native artifact proof mismatch')
    with zipfile.ZipFile(jar) as archive:
        entries = [e for e in archive.infolist() if e.filename == 'fabric.mod.json']
        if len(entries) != 1 or entries[0].file_size > 256 * 1024: raise ValueError('Invalid Fabric metadata in CDN result')
        with archive.open(entries[0]) as entry: metadata = json.loads(entry.read(256 * 1024 + 1))
    if metadata.get('id') != 'sodium': raise ValueError('Downloaded JAR is not the expected Sodium mod')
    pointer = data/'active-modpack.json'
    if pointer.exists() and json.loads(pointer.read_text(encoding='utf-8'))['mods']: raise ValueError('CDN JAR automatically selected')
    jars = list((data/'custom-mods/26.2').iterdir())
    if len(jars) != 1 or jars[0].name != TARGET: raise ValueError('Unexpected JAR or staging files')
    if (data/'instances').exists() or (data/'releases').exists(): raise ValueError('CDN test installed/launched a game')
    return sha256.hexdigest()


def verify_override_sources(data, value):
    if value.get('override_download_checked') is not True: raise ValueError('Missing full-content pack download proof')
    with zipfile.ZipFile(data/'download.mrpack') as archive:
        source = sorted([[e.filename, e.file_size, hashlib.sha256(archive.read(e)).hexdigest()] for e in archive.infolist()])
        index = json.loads(archive.read('modrinth.index.json'))
        raw = archive.read('client-overrides/config/test.json')
    file = {'path':'config/test.json', 'source':'client-overrides/config/test.json', 'size':len(raw), 'sha256':hashlib.sha256(raw).hexdigest()}
    identity = hashlib.sha256(json.dumps([source, [file], 1, 1], separators=(',', ':')).encode()).hexdigest()
    expected = {'source_sha256':identity,'name':index['name'],'version':index['versionId'],'files':[file],'server_files':1,'client_replacements':1}
    if value.get('source_sha256') != identity or value.get('override_preview') != expected: raise ValueError('Pack content pin/precedence differs from independent archive bytes')
    for path in ('pack-instances','pack-preparations','selected-pack-instance.json','config','instances'):
        if (data/path).exists(): raise ValueError('Download installed/selected/extracted pack data')
    return identity


def verify_receipt(data, pin, value, phase):
    if value.get('provenance_checked') is not True: raise ValueError('Missing local provenance proof')
    folder = data/'modrinth-receipts'
    expected = folder/(hashlib.sha256(TARGET.encode()).hexdigest()+'.json')
    if folder.is_symlink() or expected.is_symlink() or not expected.is_file() or expected.stat().st_size > 16*1024:
        raise ValueError('Missing/nonregular/unbounded download receipt')
    if list(folder.iterdir()) != [expected]: raise ValueError('Unexpected receipt/staging file')
    raw = expected.read_bytes()
    receipt = json.loads(raw)
    if receipt != {'schema': 1, 'artifact': value['artifact'], 'project_id': pin['project_id'],
                   'version_id': pin['version_id'], 'url': pin['url'], 'sha512': pin['sha512']}:
        raise ValueError('Receipt does not match independent download pin')
    updates = value.get('updates')
    if phase == 'cdn-fetch':
        if not isinstance(updates, list) or len(updates) != 1: raise ValueError('Missing explicit native live update check')
        row = updates[0]
        if (row.get('project_id') != pin['project_id'] or row.get('current_version_id') != pin['version_id']
                or row.get('file') != TARGET or row.get('issue') is not None or not row.get('title')
                or not row.get('license') or not isinstance(row.get('candidates'), list)):
            raise ValueError('Native API did not confirm original download identity')
    elif updates is not None: raise ValueError('Offline restart must not invent live update results')
    return hashlib.sha256(raw).hexdigest()


def run(binary, data):
    binary, data = binary.resolve(strict=True), data.resolve()
    data.mkdir(parents=True, exist_ok=False)  # Never reuse user data or stale smoke output.
    (data/'cdn-smoke-owned.txt').write_bytes(OWNER.encode('utf-8'))
    pin = fetch_pin()
    (data/'cdn-pin.json').write_text(json.dumps(pin, indent=2)+'\n', encoding='utf-8')
    index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': pin['version_id'], 'name': 'Live CDN download only',
             'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'}, 'files': [
                 {'path': 'mods/'+TARGET, 'fileSize': pin['size'], 'hashes': {'sha512': pin['sha512']}, 'downloads': [pin['url']]}]}
    archive = data/'download.mrpack'
    with zipfile.ZipFile(archive, 'w', compression=zipfile.ZIP_DEFLATED) as output:
        output.writestr('modrinth.index.json', json.dumps(index))
        output.writestr('overrides/config/test.json', '{"side":"common"}')
        output.writestr('client-overrides/config/test.json', '{"side":"client"}')
        output.writestr('server-overrides/config/server.json', '{}')
    for suffix in ('changed','unsafe','symlink'):
        with zipfile.ZipFile(data/f'download-{suffix}.mrpack', 'w', compression=zipfile.ZIP_DEFLATED) as output:
            output.writestr('modrinth.index.json', json.dumps(index))
            if suffix == 'changed':
                output.writestr('overrides/config/test.json', '{"side":"common"}')
                output.writestr('client-overrides/config/test.json', '{"side":"changed"}')
                output.writestr('server-overrides/config/server.json', '{}')
            elif suffix == 'unsafe': output.writestr('overrides/config/script.js', 'never execute')
            else:
                link = zipfile.ZipInfo('overrides/config/test.json');link.create_system=3;link.external_attr=0o120777 << 16
                output.writestr(link, 'outside.json')
    originals = {p.name: hashlib.sha256(p.read_bytes()).hexdigest() for p in data.glob('download*.mrpack')}
    first = None
    discovery = None
    draft_hash = None
    receipt_hash = None
    for phase in ('cdn-fetch', 'cdn-restore'):
        env = dict(os.environ, NOVA_NATIVE_SMOKE_DIR=str(data), NOVA_NATIVE_SMOKE_PHASE=phase, NOVA_MODRINTH_LIVE_SMOKE='1')
        command = [str(binary)] + (['--offline'] if phase == 'cdn-restore' else [])
        completed = subprocess.run(command, env=env, capture_output=True, text=True, errors='replace', timeout=630)
        if completed.returncode:
            detail = (completed.stdout+'\n'+completed.stderr)[-12000:]
            error = data/'cdn-smoke-error.json'
            if error.is_file(): detail += '\n'+error.read_text(encoding='utf-8')
            raise ValueError(f'Real native {phase} exited {completed.returncode}: {detail}')
        value = json.loads((data/f'native-smoke-{phase}.json').read_text(encoding='utf-8'))
        validate(value, phase, data)
        if phase == 'cdn-fetch':
            discovery = value.get('discovery')
            draft_hash = verify_draft(data, pin, discovery)
        elif value.get('discovery') is not None:
            raise ValueError('Offline phase must not invent a live discovery proof')
        if verify_draft(data, pin, discovery) != draft_hash: raise ValueError('Draft changed after offline restart')
        verify_override_sources(data, value)
        digest = verify_disk(data, pin, value)
        receipt = verify_receipt(data, pin, value, phase)
        if receipt_hash and receipt != receipt_hash: raise ValueError('Download receipt changed after offline restart')
        receipt_hash = receipt
        if first and first != digest: raise ValueError('CDN JAR changed after offline restart')
        first = digest
        if {p.name: hashlib.sha256(p.read_bytes()).hexdigest() for p in data.glob('download*.mrpack')} != originals: raise ValueError('CDN test archives changed')
        print(f'PASS actual native {phase}: pinned public CDN bytes verified, inactive, no mod execution', flush=True)
    (data/'cdn-evidence.json').write_text(json.dumps({'schema': 4, 'full_content_override_download': True, 'override_content_pin': value['source_sha256'], 'live_updates_verified': True, 'receipt_sha256': receipt_hash, 'live_discovery_verified': True, 'draft_archive_sha256': draft_hash, 'discovery': discovery, 'live_cdn_verified': True, 'inactive': True,
        'mod_executed': False, 'jar_sha256': first, 'offline_gates': 12, 'os_network_isolation': False, 'pin': pin}, indent=2)+'\n', encoding='utf-8')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--binary', required=True, type=Path)
    parser.add_argument('--data', required=True, type=Path)
    args = parser.parse_args()
    try:
        run(args.binary, args.data)
    except Exception as error:
        text = str(error)
        for i in range(0, len(text), 3000):
            print('::error::'+text[i:i+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
        raise SystemExit(1)
