#!/usr/bin/env python3
"""Build a pinned, self-contained Nova release descriptor. No publication or credentials.
Minecraft binaries/assets are not bundled; only Mojang's public profile metadata.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import urllib.request
import zipfile

REPO = 'LeoGoettlinger/Unknown-Nova'
FILES = ('unknown-nova.jar', 'fabric-api.jar', 'fabric-profile.json', 'minecraft-profile.json')
MAX = 128 * 1024 * 1024


def get(url):
    if not url.startswith('https://'):
        raise ValueError('Only HTTPS sources')
    with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'UnknownNovaReleaseBuilder/1'}), timeout=120) as response:
        data = response.read(MAX + 1)
    if len(data) > MAX:
        raise ValueError('Oversized input')
    return data


def document(url):
    return json.loads(get(url))


def maven_path(name):
    parts = name.split(':')
    if len(parts) not in (3, 4) or any(not re.fullmatch(r'[\w.\-+]+', p) for p in parts):
        raise ValueError('Unsupported Maven coordinate')
    group, artifact, version = parts[:3]
    classifier = '-' + parts[3] if len(parts) == 4 else ''
    return f'{group.replace(".", "/")}/{artifact}/{version}/{artifact}-{version}{classifier}.jar'


def artifact(version, path):
    data = path.read_bytes()
    if not data or len(data) > MAX or path.name not in FILES:
        raise ValueError('Invalid artifact')
    return {'name': path.name, 'size': len(data), 'sha256': hashlib.sha256(data).hexdigest(),
            'url': f'https://github.com/{REPO}/releases/download/client-v{version}/{path.name}'}


def build(client, out, version, sequence):
    if not re.fullmatch(r'\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?', version) or sequence <= 0:
        raise ValueError('Use a release version and positive increasing sequence')
    if out.exists() and any(out.iterdir()):
        raise ValueError('Output directory must be empty (never overwrite another release)')
    out.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(client) as jar:
        metadata = json.loads(jar.read('fabric.mod.json'))
        if (metadata.get('id') != 'unknown-nova' or metadata.get('environment') != 'client'
                or metadata.get('depends', {}).get('minecraft') != '=26.2'
                or metadata.get('custom', {}).get('novaFoundation') != 1
                or metadata.get('entrypoints', {}).get('client') != ['dev.unknownnova.fabric.NovaClient']):
            raise ValueError('Not the independent Unknown Nova 26.2 foundation')
        names = jar.namelist()
        if (any('spectre' in name.lower() for name in names)
                or 'dev/unknownnova/core/ModuleRegistry.class' not in names
                or 'dev/unknownnova/fabric/NovaClient.class' not in names or 'LICENSE' not in names):
            raise ValueError('Legacy or incomplete client; independent foundation required')
    shutil.copyfile(client, out / FILES[0])
    api_version = '0.155.2+26.2'
    api = get(f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api_version}/fabric-api-{api_version}.jar')
    (out / FILES[1]).write_bytes(api)
    fabric = document('https://meta.fabricmc.net/v2/versions/loader/26.2/0.19.3/profile/json')
    if fabric.get('inheritsFrom') != '26.2' or fabric.get('mainClass') != 'net.fabricmc.loader.impl.launch.knot.KnotClient':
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
    entry = next(v for v in versions if v['id'] == '26.2')
    if not entry['url'].startswith('https://piston-meta.mojang.com/'):
        raise ValueError('Unexpected Mojang metadata origin')
    parent = get(entry['url'])
    if hashlib.sha1(parent).hexdigest() != entry['sha1'] or json.loads(parent)['id'] != '26.2':
        raise ValueError('Mojang metadata integrity failure')
    (out / FILES[3]).write_bytes(parent)
    packages = []
    for os_name, api_os, arch, api_arch in [('linux', 'linux', 'x64', 'x64'), ('linux', 'linux', 'aarch64', 'aarch64'),
                                           ('windows', 'windows', 'x64', 'x64'), ('osx', 'mac', 'x64', 'x64'), ('osx', 'mac', 'aarch64', 'aarch64')]:
        assets = document(f'https://api.adoptium.net/v3/assets/latest/25/hotspot?architecture={api_arch}&image_type=jre&os={api_os}&vendor=eclipse')
        binary = assets[0]['binary']; package = binary['package']
        if not package['link'].startswith('https://github.com/adoptium/temurin25-binaries/releases/download/'):
            raise ValueError('Unexpected Temurin origin')
        packages.append({'vendor': 'temurin', 'os': os_name, 'arch': arch, 'archive': 'zip' if os_name == 'windows' else 'tar.gz',
                         'major': 25, 'version': assets[0]['version']['openjdk_version'], 'url': package['link'], 'sha256': package['checksum']})
    manifest = {'schema': 2, 'version': version, 'sequence': sequence, 'minecraft': '26.2', 'fabric_loader': '0.19.3', 'java_major': 25,
                'files': [artifact(version, out / name) for name in FILES], 'java_packages': packages}
    target = out / 'unknown-nova-release.json'
    target.write_text(json.dumps(manifest, indent=2) + '\n', encoding='utf-8')
    print(f'Prepared release {version}, sequence {sequence}; publish only after all game/platform gates pass.')


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--client', required=True, type=Path)
    p.add_argument('--out', required=True, type=Path)
    p.add_argument('--version', required=True)
    p.add_argument('--sequence', required=True, type=int)
    args = p.parse_args()
    build(args.client, args.out, args.version, args.sequence)
