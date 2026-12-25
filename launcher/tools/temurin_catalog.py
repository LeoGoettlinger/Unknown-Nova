"""Official Temurin25 JRE catalog and explicit replay lock, not a JVM downloader.

The GitHub repository is the same repository already enforced by the launcher.
No credentials, Adoptium API fallback, arbitrary source URL or host override.
A lock is reviewed build input, not an authenticated signature or a full offline bundle.
"""
import hashlib
import json
import re
from urllib.parse import quote

REPOSITORY = 'adoptium/temurin25-binaries'
API = f'https://api.github.com/repos/{REPOSITORY}/releases'
WEB = f'https://github.com/{REPOSITORY}/releases'
METADATA_MAX = 4 * 1024 * 1024
DEPTH_MAX = 64
SIDECAR_MAX = 4096
ARCHIVE_MAX = 512 * 1024 * 1024
PLATFORMS = (('linux', 'x64', 'linux', 'tar.gz'),
             ('linux', 'aarch64', 'linux', 'tar.gz'),
             ('windows', 'x64', 'windows', 'zip'),
             ('osx', 'x64', 'mac', 'tar.gz'),
             ('osx', 'aarch64', 'mac', 'tar.gz'))
PACKAGE_FIELDS = {'vendor', 'os', 'arch', 'archive', 'major', 'version', 'url', 'sha256',
                  'asset_id', 'size', 'hash_source'}


def integer(value, maximum=2**63-1):
    return type(value) is int and 0 < value <= maximum


def version_for_tag(tag):
    if not isinstance(tag, str) or not re.fullmatch(r'jdk-(25(?:\.(?:0|[1-9][0-9]{0,2})){0,3}\+[1-9][0-9]{0,5})', tag):
        raise ValueError('Only a stable canonical Temurin25 release tag is allowed')
    return tag[4:]


def release_urls(tag, release_id):
    version_for_tag(tag)
    if not integer(release_id):
        raise ValueError('Invalid Temurin release identity')
    return {'repository': REPOSITORY, 'id': release_id, 'tag': tag,
            'api_url': f'{API}/{release_id}', 'html_url': f'{WEB}/tag/{quote(tag, safe="")}'}


def filename(version, arch, asset_os, archive):
    return f'OpenJDK25U-jre_{arch}_{asset_os}_hotspot_{version.replace("+", "_")}.{archive}'


def download_url(tag, name):
    return f'{WEB}/download/{quote(tag, safe="")}/{name}'


def checksum(value):
    if not isinstance(value, str) or not re.fullmatch('[0-9a-f]{64}', value):
        raise ValueError('Invalid canonical SHA-256 pin')
    return value


def asset_digest(value):
    if not isinstance(value, str) or not value.startswith('sha256:'):
        raise ValueError('Invalid GitHub asset SHA-256 digest')
    return checksum(value[7:])


def no_duplicate_keys(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError('Duplicate metadata key')
        result[key] = value
    return result


def json_bytes(data):
    if not isinstance(data, bytes) or not data or len(data) > METADATA_MAX:
        raise ValueError('Missing/oversized Java metadata')
    # Enforce our bound before parsing, independent of CPython's changing C recursion limit.
    depth, quoted, escaped = 0, False, False
    for byte in data:
        if quoted:
            if escaped:
                escaped = False
            elif byte == 92:
                escaped = True
            elif byte == 34:
                quoted = False
        elif byte == 34:
            quoted = True
        elif byte in (91, 123):
            depth += 1
            if depth > DEPTH_MAX:
                raise ValueError('Java metadata nesting exceeds64')
        elif byte in (93, 125):
            depth -= 1
            if depth < 0:
                raise ValueError('Invalid Java metadata structure')
    try:
        return json.loads(data.decode('utf-8'), object_pairs_hook=no_duplicate_keys,
                          parse_constant=lambda _: (_ for _ in ()).throw(ValueError('Nonfinite metadata')))
    except (UnicodeError, RecursionError) as error:
        raise ValueError('Invalid Java metadata encoding/depth') from error


def canonical(lock):
    return (json.dumps(validate_lock(lock), indent=2, sort_keys=True) + '\n').encode('utf-8')


def validate_lock(lock):
    """Closed schema, exact five-platform coverage and same release/version/origin throughout."""
    if not isinstance(lock, dict) or set(lock) != {'schema', 'release', 'packages'} or type(lock['schema']) is not int or lock['schema'] != 1:
        raise ValueError('Unsupported Java lock schema')
    source = lock['release']
    if not isinstance(source, dict) or set(source) != {'repository', 'id', 'tag', 'api_url', 'html_url'}:
        raise ValueError('Invalid Java lock release')
    expected = release_urls(source['tag'], source['id'])
    if source != expected:
        raise ValueError('Java lock release must belong to the official repository')
    version = version_for_tag(source['tag'])
    packages = lock['packages']
    if not isinstance(packages, list) or len(packages) != len(PLATFORMS):
        raise ValueError('Java lock requires exactly five JRE platforms')
    result, used = [], set()
    for os_name, arch, asset_os, archive in PLATFORMS:
        matches = [p for p in packages if isinstance(p, dict) and p.get('os') == os_name and p.get('arch') == arch]
        if len(matches) != 1:
            raise ValueError('Missing/duplicate Java platform')
        p = matches[0]
        if set(p) != PACKAGE_FIELDS:
            raise ValueError('Unknown/missing Java lock package fields')
        if p['vendor'] != 'temurin' or type(p['major']) is not int or p['major'] != 25 or p['version'] != version or p['archive'] != archive:
            raise ValueError('Java lock platform/version/type mismatch')
        if p['url'] != download_url(source['tag'], filename(version, arch, asset_os, archive)):
            raise ValueError('Unexpected JRE asset origin/name/release')
        checksum(p['sha256'])
        if not integer(p['asset_id']) or p['asset_id'] in used or not integer(p['size'], ARCHIVE_MAX):
            raise ValueError('Invalid/duplicate Java asset identity/size')
        if p['hash_source'] not in ('github-digest', 'official-sha256-sidecar'):
            raise ValueError('Unknown Java pin provenance')
        used.add(p['asset_id'])
        result.append(dict(p))
    return {'schema': 1, 'release': expected, 'packages': result}


def manifest_packages(lock):
    # Schema2 remains unchanged: source identities/sizes are build-only lock metadata.
    fields = ('vendor', 'os', 'arch', 'archive', 'major', 'version', 'url', 'sha256')
    return [{key: p[key] for key in fields} for p in validate_lock(lock)['packages']]


def validate_asset(asset, tag, name, maximum):
    if (not isinstance(asset, dict) or asset.get('name') != name or asset.get('state') != 'uploaded'
            or not integer(asset.get('id')) or not integer(asset.get('size'), maximum)
            or asset.get('browser_download_url') != download_url(tag, name)):
        raise ValueError('Invalid official Temurin asset identity/origin/size')


def sidecar_pin(data, name):
    if not isinstance(data, bytes) or not data or len(data) > SIDECAR_MAX:
        raise ValueError('Missing/oversized SHA-256 sidecar')
    try:
        text = data.decode('ascii').strip()
    except UnicodeError as error:
        raise ValueError('Non-ASCII SHA-256 sidecar') from error
    # Official checksum-only and sha256sum formats; never accept another filename or multiple lines.
    match = re.fullmatch(r'([0-9a-f]{64})(?:[ \t]+\*?' + re.escape(name) + r')?', text)
    if not match:
        raise ValueError('Malformed/misnamed SHA-256 sidecar')
    return match[1]


def resolve(fetch, tag=None):
    """Resolve one official stable release, never per-platform latest queries or silent fallback."""
    if tag is not None:
        version_for_tag(tag)  # reject user input before any request
    url = f'{API}/latest' if tag is None else f'{API}/tags/{quote(tag, safe="")}'
    release = json_bytes(fetch(url, limit=METADATA_MAX))
    if not isinstance(release, dict) or release.get('draft') is not False or release.get('prerelease') is not False:
        raise ValueError('Stable published Temurin release required')
    actual_tag = release.get('tag_name')
    version = version_for_tag(actual_tag)
    if tag is not None and actual_tag != tag:
        raise ValueError('Resolved Java release differs from requested tag')
    source = release_urls(actual_tag, release.get('id'))
    if release.get('url') != source['api_url'] or release.get('html_url') != source['html_url']:
        raise ValueError('Unexpected Temurin release origin/identity')
    assets = release.get('assets')
    if not isinstance(assets, list) or not 1 <= len(assets) <= 1000:
        raise ValueError('Missing/oversized release asset list')
    index = {}
    for asset in assets:
        if not isinstance(asset, dict) or not isinstance(asset.get('name'), str) or len(asset['name']) > 256 or asset['name'] in index:
            raise ValueError('Invalid/duplicate release asset name')
        index[asset['name']] = asset
    selected = []
    for os_name, arch, asset_os, archive in PLATFORMS:
        name = filename(version, arch, asset_os, archive)
        asset = index.get(name)
        validate_asset(asset, actual_tag, name, ARCHIVE_MAX)
        selected.append((os_name, arch, archive, name, asset))
    packages = []
    for os_name, arch, archive, name, asset in selected:
        if asset.get('digest') is not None:
            pin, provenance = asset_digest(asset['digest']), 'github-digest'
        else:
            sidecar = index.get(name + '.sha256.txt')
            validate_asset(sidecar, actual_tag, name + '.sha256.txt', SIDECAR_MAX)
            data = fetch(sidecar['browser_download_url'], limit=SIDECAR_MAX)
            if len(data) != sidecar['size']:
                raise ValueError('SHA-256 sidecar size mismatch')
            if sidecar.get('digest') is not None and hashlib.sha256(data).hexdigest() != asset_digest(sidecar['digest']):
                raise ValueError('SHA-256 sidecar integrity mismatch')
            pin, provenance = sidecar_pin(data, name), 'official-sha256-sidecar'
        packages.append({'vendor': 'temurin', 'os': os_name, 'arch': arch, 'archive': archive,
                         'major': 25, 'version': version, 'url': asset['browser_download_url'],
                         'sha256': pin, 'asset_id': asset['id'], 'size': asset['size'], 'hash_source': provenance})
    return validate_lock({'schema': 1, 'release': source, 'packages': packages})
