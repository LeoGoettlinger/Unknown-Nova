#!/usr/bin/env python3
"""Opt-in native Iris/Sodium collection acceptance: metadata only, never JARs/games.

The CI fixture explicitly selects these two public projects, honoring Iris's exact
Sodium dependency if present. It is not a product dependency resolver. Metadata
and all expected hashes are pinned BEFORE starting the native application.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import unicodedata
import urllib.parse
import urllib.request
import zipfile

IRIS = 'YL57xq9U'
SODIUM = 'AANobbMI'
FABRIC_API = 'P7dR8mSH'
OWNER = b'Unknown Nova disposable Modrinth collection test v1\n'
MAX_RESPONSE = 2 * 1024 * 1024
PORTABLE_UI_CHECKS = ('guards_checked','preview_only','cancelled','edit_invalidated','confirmation_required','metadata_only')
SAVED_UI_CHECKS = ('empty_on_start', 'damaged_disabled', 'confirmation_required', 'load_cancelled', 'replace_cancelled', 'replaced_not_merged', 'metadata_unverified', 'consent_not_restored', 'remove_cancelled', 'removed_metadata_only', 'saved_same_pins')
CHECKS = ('consent', 'stale_pin', 'missing_dependency', 'duplicate', 'canonical_repeat', 'exact_navigation', 'no_jars')


def canonical(value):
    return json.dumps(value, ensure_ascii=False, separators=(',', ':')).encode('utf-8')


def identifier(value):
    if not isinstance(value, str) or not re.fullmatch(r'[A-Za-z0-9]{8}', value): raise ValueError('Invalid fixture project/version ID')
    return value


def text(value, limit):
    if not isinstance(value, str): raise ValueError('Invalid metadata text')
    return ''.join(c for c in value if unicodedata.category(c) != 'Cc')[:limit]


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl): return None


def get(path, params=None):
    url = 'https://api.modrinth.com/v2/'+path
    if params: url += '?'+urllib.parse.urlencode(params)
    request = urllib.request.Request(url, headers={'User-Agent': 'UnknownNovaLauncher-Collection-CI/0.1.0 (github.com/LeoGoettlinger/Unknown-Nova)'})
    with urllib.request.build_opener(NoRedirect()).open(request, timeout=45) as response:
        if response.status != 200: raise ValueError('Collection metadata did not return HTTP 200')
        raw = response.read(MAX_RESPONSE+1)
    if len(raw) > MAX_RESPONSE: raise ValueError('Collection metadata exceeds limit')
    return json.loads(raw)


def normalize(raw, project):
    identifier(project)
    version = identifier(raw.get('id'))
    if (raw.get('project_id') != project or raw.get('version_type') != 'release'
            or '26.2' not in raw.get('game_versions', []) or 'fabric' not in raw.get('loaders', [])):
        raise ValueError('Fixture requires stable Fabric 26.2 versions of the selected projects')
    files, dependencies = raw.get('files', []), raw.get('dependencies', [])
    if len(files) > 32 or len(dependencies) > 128: raise ValueError('Oversized version metadata')
    primary = [f for f in files if f.get('primary') is True and f.get('filename', '').endswith('.jar')]
    if len(primary) != 1: raise ValueError('Missing/ambiguous primary fixture JAR')
    file = primary[0]
    name, url, size, sha512 = file.get('filename', ''), file.get('url', ''), file.get('size'), file.get('hashes', {}).get('sha512', '')
    parsed = urllib.parse.urlsplit(url)
    if (not 5 <= len(name) <= 160 or '..' in name or not re.fullmatch(r'[A-Za-z0-9_+][A-Za-z0-9_.+-]*\.jar', name)
            or parsed.scheme != 'https' or parsed.netloc != 'cdn.modrinth.com' or parsed.query or parsed.fragment
            or parsed.path.split('/')[:5] != ['', 'data', project, 'versions', version]
            or len(parsed.path.split('/')) != 6 or urllib.parse.unquote(parsed.path.split('/')[-1]) != name):
        raise ValueError('Unsafe fixture filename/CDN URL')
    if type(size) is not int or not 0 < size <= 128*1024*1024 or not re.fullmatch(r'[a-f0-9]{128}', sha512):
        raise ValueError('Invalid fixture size/SHA-512')
    deps = []
    for dep in dependencies:
        kind = dep.get('dependency_type')
        if kind not in ('required', 'optional', 'incompatible', 'embedded'): raise ValueError('Unknown dependency kind')
        p, v = dep.get('project_id'), dep.get('version_id')
        if p is not None: identifier(p)
        if v is not None: identifier(v)
        deps.append({'kind': kind, 'project_id': p, 'version_id': v})
    # Field order deliberately matches the public native Version serialization;
    # this independently pins the entire normalized metadata, not just JAR bytes.
    return {'project_id': project, 'id': version, 'number': text(raw.get('version_number'), 128),
            'published': text(raw.get('date_published'), 64), 'file': name, 'url': url, 'size': size,
            'sha512': sha512, 'dependencies': deps}


def latest(raw, project):
    if not isinstance(raw, list) or len(raw) > 512: raise ValueError('Invalid version listing')
    stable = [v for v in raw if v.get('project_id') == project and v.get('version_type') == 'release'
              and '26.2' in v.get('game_versions', []) and 'fabric' in v.get('loaders', [])]
    if not stable: raise ValueError('No stable Fabric 26.2 fixture version; no incompatible fallback')
    return normalize(max(stable, key=lambda v: (v.get('date_published', ''), v.get('id', ''))), project)


def fixture(iris, sodium):
    versions = sorted([iris, sodium], key=lambda v: v['project_id'])
    if {v['project_id'] for v in versions} != {IRIS, SODIUM}: raise ValueError('Fixture must explicitly contain Iris and Sodium')
    managed = False
    def matches(dep, v):
        return (dep['project_id'] is not None or dep['version_id'] is not None) and (dep['project_id'] is None or dep['project_id'] == v['project_id']) and (dep['version_id'] is None or dep['version_id'] == v['id'])
    edge = False
    for v in versions:
        for dep in v['dependencies']:
            provided = dep['project_id'] == FABRIC_API
            found = any(matches(dep, selected) for selected in versions)
            if dep['kind'] == 'required':
                if provided and dep['version_id'] is None: managed = True
                elif not found: raise ValueError('Selected fixture has unresolved required/exact dependency')
                if v['project_id'] == IRIS and matches(dep, sodium): edge = True
            elif dep['kind'] == 'incompatible':
                if provided or found or (dep['project_id'] is None and dep['version_id'] is None): raise ValueError('Incompatible fixture selection')
            elif dep['kind'] == 'embedded':
                if provided or found or any(dep['project_id'] == s['project_id'] for s in versions): raise ValueError('Embedded fixture duplicate')
            elif dep['kind'] == 'optional':
                if any(dep['project_id'] == s['project_id'] for s in versions) and not found: raise ValueError('Optional exact-version conflict')
    if not edge: raise ValueError('Iris fixture must declare a required reference to the selected Sodium version')
    pins = [{'metadata': v, 'source_sha256': hashlib.sha256(canonical(v)).hexdigest()} for v in versions]
    return {'schema': 1, 'pins': pins, 'set_sha256': hashlib.sha256(canonical(versions)).hexdigest(), 'managed_api': managed}


def fetch_fixture():
    params = {'game_versions': '["26.2"]', 'loaders': '["fabric"]'}
    iris = latest(get(f'project/{IRIS}/version', params), IRIS)
    refs = [d for d in iris['dependencies'] if d['kind'] == 'required' and d['project_id'] == SODIUM]
    if len(refs) != 1: raise ValueError('Expected one explicit Iris -> Sodium required reference')
    exact = refs[0]['version_id']
    sodium = normalize(get('version/'+identifier(exact)), SODIUM) if exact else latest(get(f'project/{SODIUM}/version', params), SODIUM)
    if exact and sodium['id'] != exact: raise ValueError('Exact Sodium dependency mismatch')
    return fixture(iris, sodium)


def validate(value, phase, data):
    if value.get('phase') != phase or value.get('metadata_only') is not True or value.get('error'): raise ValueError('Missing native collection proof')
    for name in ('initial', 'status'):
        status = value[name]
        if Path(status['data_path']).resolve() != data or status['account'] is not None or status['installed'] is not None: raise ValueError('Collection used an account/installation/foreign root')
        if status['settings']['offline_mode'] is not (phase == 'collection-restore' or name == 'status'): raise ValueError('Collection offline persistence mismatch')
    if value.get('offline_commands_blocked') != (12 if phase == 'collection-restore' else 0): raise ValueError('Missing collection offline gates')
    ui=value.get('suggestions_ui')
    if not isinstance(ui,dict) or sorted(ui.get('projects',[]))!=sorted([IRIS,SODIUM]) or ui.get('disabled_without_consent') is not True or ui.get('offline_blocked') is not (phase=='collection-restore'):
        raise ValueError('Missing rendered suggestion consent/offline proof')
    results=ui.get('results')
    if not isinstance(results,list) or len(results)!=(2 if phase=='collection-fetch' else 0): raise ValueError('Missing suggestion UI result proof')
    if results and sorted(r.get('project_id','') for r in results)!=sorted([IRIS,SODIUM]): raise ValueError('Wrong suggestion project identities')
    for result in results:
        versions=result.get('versions')
        if result.get('selected_version')!='' or not isinstance(result.get('license'),str) or not 1<=len(result['license'])<=512: raise ValueError('Implicit suggestion choice or missing license')
        if not isinstance(versions,list) or not 1<=len(versions)<=20 or any(not isinstance(v,str) or not re.fullmatch(r'[A-Za-z0-9]{8}',v) for v in versions) or len(set(versions))!=len(versions): raise ValueError('Invalid displayed suggestion versions')
    saved=value.get('saved_collection')
    if not isinstance(saved,dict) or saved.get('guards_checked') is not True or not isinstance(saved.get('snapshot'),dict): raise ValueError('Missing saved collection guards')
    saved_ui=value.get('saved_collection_ui')
    if not isinstance(saved_ui,dict) or any(saved_ui.get(k) is not True for k in SAVED_UI_CHECKS) or saved_ui.get('offline') is not (phase=='collection-restore'):
        raise ValueError('Missing rendered saved collection confirmation/offline proof')
    session=saved_ui.get('session')
    if not isinstance(session,list) or len(session)!=2 or any(not isinstance(row,list) or len(row)!=2 or any(not isinstance(v,str) or not re.fullmatch(r'[A-Za-z0-9]{8}',v) for v in row) for row in session):
        raise ValueError('Invalid rendered saved collection session')
    portable=value.get('portable_collection_ui')
    if not isinstance(portable,dict) or any(portable.get(k) is not True for k in PORTABLE_UI_CHECKS) or portable.get('offline') is not (phase=='collection-restore'):
        raise ValueError('Missing portable collection UI proof')
    if not isinstance(portable.get('exported'),dict) or not isinstance(portable.get('id'),str) or not re.fullmatch(r'[a-f0-9]{64}',portable['id']): raise ValueError('Invalid portable export receipt')
    if phase == 'collection-fetch':
        if not isinstance(value.get('checks'), dict) or any(value['checks'].get(k) is not True for k in CHECKS): raise ValueError('Missing collection guard proof')
    elif value.get('checks') is not None: raise ValueError('Offline phase invented fresh API proof')


def verify_saved_collection(data,pin,value):
    expected={'schema':1,'name':'Native saved pins','selections':[{'project_id':p['metadata']['project_id'],'version_id':p['metadata']['id'],'source_sha256':p['source_sha256']} for p in sorted(pin['pins'],key=lambda p:p['metadata']['project_id'])]}
    if value.get('saved_collection_ui',{}).get('session')!=[[p['project_id'],p['version_id']] for p in expected['selections']]: raise ValueError('Rendered restored session differs from independently pinned versions')
    raw=canonical(expected);identity=hashlib.sha256(raw).hexdigest()
    portable=value.get('portable_collection_ui',{})
    if portable.get('exported')!=expected or portable.get('id')!=identity: raise ValueError('Portable exported pins/identity differ from independent fixture')
    distinct_session=[[p['project_id'],p['version_id']] for p in expected['selections'][1:]]
    if portable.get('session_before')!=distinct_session or portable.get('session_after')!=distinct_session: raise ValueError('Portable import changed distinct session or silently loaded pins')
    proof=value['saved_collection'];folder=data/'modrinth-collections'
    if proof.get('id')!=identity or proof.get('snapshot')!=expected: raise ValueError('Saved pin snapshot identity/content differs')
    if folder.is_symlink() or {p.name for p in folder.iterdir()}!={identity+'.json','0'*64+'.json'}: raise ValueError('Unexpected saved collection files')
    for path in folder.iterdir():
        if path.is_symlink() or not path.is_file(): raise ValueError('Unsafe saved collection path')
    if (folder/(identity+'.json')).read_bytes()!=raw or (folder/('0'*64+'.json')).read_bytes()!=b'broken saved pins': raise ValueError('Saved/damaged pin bytes changed')
    entries=proof.get('entries')
    if not isinstance(entries,list) or len(entries)!=2: raise ValueError('Missing saved collection inventory')
    healthy=next((e for e in entries if e.get('id')==identity),{})
    damaged=next((e for e in entries if e.get('id')=='0'*64),{})
    if healthy!={'id':identity,'name':'Native saved pins','count':2,'issue':None} or damaged.get('name') is not None or damaged.get('count') is not None or not damaged.get('issue'): raise ValueError('Saved collection diagnosis differs')
    return identity


def verify_disk(data, pin, value):
    expected = data/'modrinth-packs'/f"selection-{pin['set_sha256']}.mrpack"
    if value.get('archive_path') != str(expected): raise ValueError('Unexpected collection archive path')
    folder = expected.parent
    if folder.is_symlink() or expected.is_symlink() or not expected.is_file() or expected.stat().st_size > 1024*1024: raise ValueError('Invalid collection archive')
    if list(folder.iterdir()) != [expected]: raise ValueError('Unexpected collection draft/staging file')
    with zipfile.ZipFile(expected) as archive:
        entries = archive.infolist()
        if len(entries) != 1 or entries[0].filename != 'modrinth.index.json' or entries[0].file_size > 512*1024: raise ValueError('Invalid collection ZIP entries')
        with archive.open(entries[0]) as stream: raw = stream.read(512*1024+1)
    files = [{'path': f"mods/mr-{p['metadata']['project_id']}-{p['metadata']['id']}.jar", 'fileSize': p['metadata']['size'],
              'hashes': {'sha512': p['metadata']['sha512']}, 'downloads': [p['metadata']['url']]} for p in pin['pins']]
    index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': 'set-'+pin['set_sha256'][:16], 'name': 'Modrinth-Sammlung',
             'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'}, 'files': files}
    if json.loads(raw) != index: raise ValueError('Collection index differs from independent immutable fixture')
    fingerprint = hashlib.sha256(len(raw).to_bytes(8, 'little')+raw+b'["modrinth.index.json"]').hexdigest()
    if value.get('archive_source_sha256') != fingerprint: raise ValueError('Collection fingerprint mismatch')
    managed = value.get('managed_dependencies')
    if value.get('phase') == 'collection-restore':
        if managed is not None: raise ValueError('Offline phase invented a fresh managed dependency proof')
    elif not isinstance(managed, list) or len(managed) != int(pin['managed_api']) or any(not isinstance(s, str) or not s.startswith('Fabric API') for s in managed): raise ValueError('Incorrect managed dependency proof')
    for path in data.rglob('*'):
        if path.is_symlink(): raise ValueError('Unexpected collection symlink')
        if path.is_file() and (path.suffix.lower() == '.jar' or path.name.endswith('.part')): raise ValueError('Collection downloaded a JAR or left staging')
    for name in ('instances', 'releases', 'minecraft-cache', 'installed.json'):
        if (data/name).exists(): raise ValueError('Collection installed/launched a game')
    custom = data/'custom-mods'
    if custom.exists() and any(p.is_file() for p in custom.rglob('*')): raise ValueError('Collection wrote extra mod files')
    active = data/'active-modpack.json'
    if active.exists() and json.loads(active.read_text(encoding='utf-8'))['mods']: raise ValueError('Collection activated mods')
    return hashlib.sha256(expected.read_bytes()).hexdigest()


def run(binary, data):
    binary, data = binary.resolve(strict=True), data.resolve()
    data.mkdir(parents=True, exist_ok=False)
    (data/'collection-smoke-owned.txt').write_bytes(OWNER)
    pin = fetch_fixture()
    pin['archive_path'] = str(data/'modrinth-packs'/f"selection-{pin['set_sha256']}.mrpack")
    (data/'collection-pin.json').write_bytes(canonical(pin))
    saved_folder=data/'modrinth-collections';saved_folder.mkdir()
    (saved_folder/('0'*64+'.json')).write_bytes(b'broken saved pins')
    original = None
    for phase in ('collection-fetch', 'collection-restore'):
        env = dict(os.environ, NOVA_NATIVE_SMOKE_DIR=str(data), NOVA_NATIVE_SMOKE_PHASE=phase, NOVA_MODRINTH_COLLECTION_SMOKE='1')
        result = subprocess.run([str(binary)]+(['--offline'] if phase == 'collection-restore' else []), env=env, capture_output=True, text=True, errors='replace', timeout=630)
        if result.returncode:
            detail = (result.stdout+'\n'+result.stderr)[-12000:]
            error = data/'collection-smoke-error.json'
            if error.is_file(): detail += '\n'+error.read_text(encoding='utf-8')
            raise ValueError(f'Native {phase} exited {result.returncode}: {detail}')
        value = json.loads((data/f'native-smoke-{phase}.json').read_text(encoding='utf-8'))
        validate(value, phase, data)
        saved_id=verify_saved_collection(data,pin,value)
        digest = verify_disk(data, pin, value)
        if original and original != digest: raise ValueError('Collection archive changed after offline restart')
        original = digest
        print(f'PASS native {phase}: two pinned projects, required dependency, no JARs or activation', flush=True)
    (data/'collection-evidence.json').write_bytes(canonical({'schema': 5, 'portable_collection_ui_verified': True, 'saved_collection_ui_verified': True, 'saved_collection_verified': True, 'saved_collection_id': saved_id, 'suggestions_ui_verified': True, 'live_collection_verified': True, 'jar_downloaded': False,
        'mod_executed': False, 'offline_gates': 12, 'os_network_isolation': False, 'archive_sha256': original, 'pin': pin}))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--binary', required=True, type=Path)
    parser.add_argument('--data', required=True, type=Path)
    args = parser.parse_args()
    try: run(args.binary, args.data)
    except Exception as error:
        message = str(error)
        for offset in range(0, len(message), 3000): print('::error::'+message[offset:offset+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
        raise SystemExit(1)
