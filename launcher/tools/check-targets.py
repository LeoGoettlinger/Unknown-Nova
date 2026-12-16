#!/usr/bin/env python3
"""Read-only upstream availability report. Never widens Nova's supported Minecraft range."""
import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import urllib.request
import xml.etree.ElementTree as ET

TARGETS = ('26.2', '26.3')
MOJANG = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'
FABRIC = 'https://meta.fabricmc.net/v2/versions/loader/'
API = 'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml'
MCEF = 'https://maven.dimaskama.net/releases/net/dimaskama/mcef-modern/maven-metadata.xml'


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'UnknownNovaTargetCheck/1'}), timeout=20) as response:
        value = response.read(4 * 1024 * 1024 + 1)
    if len(value) > 4 * 1024 * 1024: raise ValueError('Oversized metadata')
    return value


def xml_versions(data):
    if b'<!DOCTYPE' in data.upper() or b'<!ENTITY' in data.upper(): raise ValueError('DTD/entity declarations rejected')
    return [v.text for v in ET.fromstring(data).findall('./versioning/versions/version') if v.text]


def check(fetch=get):
    sources = {}
    def read(name, url, parse):
        try:
            value = parse(fetch(url)); sources[name] = {'url': url, 'state': 'read'}; return value
        except Exception as error:
            # No access tokens/user URLs are accepted by this fixed-source probe.
            sources[name] = {'url': url, 'state': 'unknown', 'error_type': type(error).__name__}; return None
    manifest = read('mojang', MOJANG, lambda b: json.loads(b)['versions'])
    api = read('fabric_api', API, xml_versions)
    mcef = read('mcef', MCEF, xml_versions)
    targets = []
    for target in TARGETS:
        loaders = read('loader_' + target, FABRIC + target, json.loads)
        versions = None if loaders is None else [v['loader']['version'] for v in loaders if v.get('loader', {}).get('stable') is True]
        targets.append({'minecraft': target,
            'mojang_release_present': None if manifest is None else any(v['id'] == target and v['type'] == 'release' for v in manifest),
            'stable_fabric_loaders': None if versions is None else versions[:5],
            'fabric_api_versions': None if api is None else [v for v in api if v.endswith('+' + target)][-5:],
            'mcef_versions': None if mcef is None else [v for v in mcef if ('+mc' + target + '.') in v][-5:],
            'nova_compatibility_verified_by_this_probe': False})
    return {'schema': 1, 'checked_at': datetime.now(timezone.utc).isoformat(), 'sources': sources, 'targets': targets,
            'warning': 'Availability is not binary/API/mixin compatibility. No build, version range or launcher release is modified.'}


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__); p.add_argument('--out', required=True, type=Path); a = p.parse_args()
    if a.out.exists(): raise SystemExit('Refusing to overwrite report')
    value = check(); a.out.write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')
    for target in value['targets']:
        print(f"::notice title=Target availability::{target['minecraft']}: Mojang release={target['mojang_release_present']}, Fabric loaders={target['stable_fabric_loaders']}, Fabric API={target['fabric_api_versions']}, MCEF={target['mcef_versions']}. Nova compatibility NOT verified.")
