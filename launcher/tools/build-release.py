#!/usr/bin/env python3
"""Build a pinned, self-contained Nova release descriptor. No publication or stored credentials.
Minecraft binaries/assets are not bundled; only Mojang's public profile metadata.
"""
import argparse
import importlib.util
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import tempfile
import time
import urllib.error
import urllib.request
from urllib.parse import urlsplit
import zipfile

REPO = 'LeoGoettlinger/Unknown-Nova'
FILES = ('unknown-nova.jar', 'fabric-api.jar', 'fabric-profile.json', 'minecraft-profile.json')
MAX = 128 * 1024 * 1024
TARGETS = {'26.2': ('0.19.3','0.155.2+26.2'), '26.3': ('0.20.1','0.170.0+26.3')}

_spec = importlib.util.spec_from_file_location('nova_temurin_catalog', Path(__file__).with_name('temurin_catalog.py'))
temurin = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(temurin)


def client_verifier():
    path=Path(__file__).with_name('verify-client.py')
    spec=importlib.util.spec_from_file_location('nova_distribution_boundary',path)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    return module



class HttpsOnlyRedirect(urllib.request.HTTPRedirectHandler):
    max_redirections = 5

    def redirect_request(self, request, response, code, message, headers, new_url):
        parsed = urlsplit(new_url)
        if parsed.scheme != 'https' or not parsed.hostname or parsed.username is not None or parsed.password is not None or parsed.fragment:
            raise ValueError('Refusing an unsafe metadata/artifact redirect')
        return super().redirect_request(request, response, code, message, headers, new_url)


opener = urllib.request.build_opener(HttpsOnlyRedirect())


def get(url, *, limit=MAX):
    parsed = urlsplit(url)
    if parsed.scheme != 'https' or not parsed.hostname or parsed.username is not None or parsed.password is not None or parsed.fragment:
        raise ValueError('Only credential-free HTTPS sources')
    if type(limit) is not int or not 0 < limit <= MAX:
        raise ValueError('Invalid download bound')
    # Three attempts total; never retry denied requests, invalid metadata or integrity failures.
    headers = {'User-Agent': 'UnknownNovaReleaseBuilder/2'}
    if parsed.hostname == 'api.github.com':
        headers['Accept'] = 'application/vnd.github+json'
        headers['X-GitHub-Api-Version'] = '2022-11-28'
    for attempt in range(3):
        try:
            request=urllib.request.Request(url,headers=headers)
            # CI's short-lived read token avoids anonymous shared-runner rate limits.
            # Unredirected headers are never forwarded, even on same-host redirects.
            token=os.environ.get('GH_TOKEN') if parsed.netloc=='api.github.com' else None
            if token:request.add_unredirected_header('Authorization','Bearer '+token)
            with opener.open(request, timeout=120) as response:
                length = response.headers.get('Content-Length')
                if length is not None and (not length.isdecimal() or int(length) > limit):
                    raise ValueError('Invalid/oversized Content-Length')
                data = response.read(limit + 1)
            if not data or len(data) > limit:
                raise ValueError('Missing/oversized input')
            if length is not None and len(data) != int(length):
                raise ValueError('Truncated input')
            return data
        except urllib.error.HTTPError as error:
            retry = error.code in (429, 500, 502, 503, 504) and attempt < 2
            delay = error.headers.get('Retry-After', '') if error.headers else ''
            error.close()
            if not retry:
                raise
            time.sleep(min(5, int(delay)) if delay.isascii() and delay.isdecimal() else 0.25 * 2**attempt)
        except (TimeoutError, urllib.error.URLError):
            if attempt == 2:
                raise
            time.sleep(0.25 * 2**attempt)
    raise AssertionError('Unreachable request state')


def document(url):
    return temurin.json_bytes(get(url, limit=temurin.METADATA_MAX))


def maven_path(name):
    parts = name.split(':')
    if len(parts) not in (3, 4) or any(not re.fullmatch(r'[\w.\-+]+', p) for p in parts):
        raise ValueError('Unsupported Maven coordinate')
    group, artifact, version = parts[:3]
    classifier = '-' + parts[3] if len(parts) == 4 else ''
    return f'{group.replace(".", "/")}/{artifact}/{version}/{artifact}-{version}{classifier}.jar'


def artifact(version, path):
    data = path.read_bytes()
    if not data or len(data) > (temurin.METADATA_MAX if path.suffix == '.json' else MAX) or path.name not in FILES:
        raise ValueError('Invalid artifact')
    return {'name': path.name, 'size': len(data), 'sha256': hashlib.sha256(data).hexdigest(),
            'url': f'https://github.com/{REPO}/releases/download/client-v{version}/{path.name}'}


def publish(stage, out):
    """Exclusive fresh directory, no-clobber file links; manifest is the last commit marker.

    Staging and destination share a filesystem. On failure remove only our own
    published inodes; never recursively remove user output or foreign files.
    This is not a sandbox against hostile concurrent parent-directory replacement.
    """
    out.mkdir()  # refuses existing directories (even empty), files and symlinks
    identity = out.stat()
    linked = []
    names = [name for name in sorted(p.name for p in stage.iterdir()) if name != 'unknown-nova-release.json']
    names.append('unknown-nova-release.json')
    try:
        for name in names:
            destination = out / name
            os.link(stage / name, destination)  # exclusive, no overwriting a colliding foreign entry
            linked.append((destination, destination.stat()))
    except BaseException:
        try:
            current = out.stat(follow_symlinks=False)
            if (current.st_dev, current.st_ino) == (identity.st_dev, identity.st_ino):
                for path, original in reversed(linked):
                    try:
                        current = path.stat(follow_symlinks=False)
                        if (current.st_dev, current.st_ino) == (original.st_dev, original.st_ino):
                            path.unlink()
                    except OSError:
                        pass
                try:
                    out.rmdir()  # only succeeds if no foreign entries were added
                except OSError:
                    pass
        except OSError:
            pass
        raise


def validate_client_api(metadata, target):
    """Fail before network/staging rather than bundle an API rejected by this client.
    Explicit supported predicates only; not a permissive reimplementation of Fabric SemVer.
    """
    api = TARGETS[target][1]
    requirement = metadata.get('depends', {}).get('fabric-api')
    accepted = {'=' + api, '>=' + api}
    if not isinstance(requirement, str) or requirement not in accepted:
        raise ValueError('Client Fabric API requirement is incompatible with the pinned managed API ' + api)


def build(client, out, version, sequence, target="26.2", *, java_release=None, java_lock=None):
    client, out = Path(client), Path(out)
    if target not in TARGETS:
        raise ValueError('Unsupported exact Minecraft target')
    if not isinstance(version, str) or len(version) > 64 or not re.fullmatch(r'\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?', version) or type(sequence) is not int or not 0 < sequence < 2**64:
        raise ValueError('Use a release version and positive increasing sequence')
    if java_release is not None and java_lock is not None:
        raise ValueError('Choose a Java release or a reviewed Java lock, not both')
    if java_release is not None:
        temurin.version_for_tag(java_release)
    if os.path.lexists(out):
        raise ValueError('Output directory must not exist (never overwrite another release)')
    # No upstream request before the same current client/package/license/mixin/test-code boundary.
    metadata = client_verifier().verify(client, target)
    validate_client_api(metadata, target)
    lock = None
    if java_lock is not None:
        java_lock = Path(java_lock)
        if java_lock.is_symlink() or not java_lock.is_file():
            raise ValueError('Java lock must be an explicit regular file')
        with java_lock.open('rb') as stream:
            lock = temurin.validate_lock(temurin.json_bytes(stream.read(temurin.METADATA_MAX + 1)))
    with tempfile.TemporaryDirectory(prefix='.nova-release-', dir=out.parent) as staging:
        stage = Path(staging)
        _assemble(client, stage, version, sequence, target, lock, java_release)
        publish(stage, out)
    print(f'Prepared release {version}, sequence {sequence}; publish only after all game/platform gates pass.')


def _assemble(client, out, version, sequence, target, lock, java_release):
    loader, api_version = TARGETS[target]
    shutil.copyfile(client, out / FILES[0])
    # Revalidate the staged bytes, so a changed source path cannot evade the boundary.
    validate_client_api(client_verifier().verify(out / FILES[0], target), target)
    api = get(f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api_version}/fabric-api-{api_version}.jar')
    (out / FILES[1]).write_bytes(api)
    fabric = document(f'https://meta.fabricmc.net/v2/versions/loader/{target}/{loader}/profile/json')
    if fabric.get('inheritsFrom') != target or fabric.get('mainClass') != 'net.fabricmc.loader.impl.launch.knot.KnotClient':
        raise ValueError('Unexpected Fabric profile')
    # Pin every Fabric library rather than trusting unverified cached jars.
    for library in fabric['libraries']:
        path = maven_path(library['name'])
        base = library.get('url', 'https://maven.fabricmc.net/')
        if base not in ('https://maven.fabricmc.net/', 'https://libraries.minecraft.net/'):
            raise ValueError(f'Unexpected library origin: {base}')
        url = base + path
        contents = get(url)
        library['downloads'] = {'artifact': {'path': path, 'url': url, 'size': len(contents), 'sha1': hashlib.sha1(contents).hexdigest()}}
    (out / FILES[2]).write_text(json.dumps(fabric, indent=2) + '\n', encoding='utf-8')
    versions = document('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json')['versions']
    entry = next(v for v in versions if v['id'] == target)
    if not entry['url'].startswith('https://piston-meta.mojang.com/'):
        raise ValueError('Unexpected Mojang metadata origin')
    parent = get(entry['url'], limit=temurin.METADATA_MAX)
    if hashlib.sha1(parent).hexdigest() != entry['sha1'] or temurin.json_bytes(parent)['id'] != target:
        raise ValueError('Mojang metadata integrity failure')
    (out / FILES[3]).write_bytes(parent)
    lock = temurin.resolve(get, java_release) if lock is None else lock
    packages = temurin.manifest_packages(lock)
    lock_bytes = temurin.canonical(lock)
    (out / 'java-packages.lock.json').write_bytes(lock_bytes)
    manifest = {'schema': 2, 'version': version, 'sequence': sequence, 'minecraft': target, 'fabric_loader': loader, 'java_major': 25,
                'files': [artifact(version, out / name) for name in FILES], 'java_packages': packages}
    target = out / 'unknown-nova-release.json'
    target.write_text(json.dumps(manifest, indent=2) + '\n', encoding='utf-8')
    report = {'schema': 1, 'client_sha256': manifest['files'][0]['sha256'],
              'manifest_sha256': hashlib.sha256(target.read_bytes()).hexdigest(),
              'java_lock_sha256': hashlib.sha256(lock_bytes).hexdigest(),
              'java_release': lock['release'], 'files': manifest['files']}
    (out / 'release-build.json').write_text(json.dumps(report, indent=2, sort_keys=True) + '\n', encoding='utf-8')
    summary = f'JAVA_CATALOG_RESOLVED: official {lock["release"]["tag"]} id={lock["release"]["id"]}; five exact JRE platforms; lock SHA-256={report["java_lock_sha256"]}; metadata only, no publication'
    print(('::notice::' if os.environ.get('GITHUB_ACTIONS') == 'true' else '') + summary)




if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--client', required=True, type=Path)
    p.add_argument('--out', required=True, type=Path)
    p.add_argument('--version', required=True)
    p.add_argument('--target',choices=sorted(TARGETS),default='26.2')
    p.add_argument('--sequence', required=True, type=int)
    java = p.add_mutually_exclusive_group()
    java.add_argument('--java-release', help='Exact official stable Temurin25 tag (default: one latest stable release)')
    java.add_argument('--java-lock', type=Path, help='Reviewed java-packages.lock.json; no Java metadata lookup, other downloads remain online')
    args = p.parse_args()
    build(args.client, args.out, args.version, args.sequence, args.target, java_release=args.java_release, java_lock=args.java_lock)
