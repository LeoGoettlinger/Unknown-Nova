#!/usr/bin/env python3
"""Read-only Spectre distribution boundary; static checks, never runtime/release acceptance.

This replaces the retired independent-client verifier, not the historical beta publisher.
All metadata is untrusted. Validate the exact target before any upstream request/staging.
"""
import io
import json
from pathlib import Path, PurePosixPath
import stat
import zipfile

ROOT = Path(__file__).resolve().parents[2]
RESOURCES = ROOT / 'unknown-nova/Spectre-26.2/src/main/resources'
TARGETS = {'26.2': ('0.19.3', '0.155.2+26.2'), '26.3': ('0.20.1', '0.170.0+26.3')}
MAX_ARCHIVE = 128 * 1024 * 1024
MAX_EXPANDED = 512 * 1024 * 1024
MAX_ENTRY = 128 * 1024 * 1024
MAX_JSON = 1024 * 1024
MAX_ENTRIES = 20000
REQUIRED_FILES = tuple('net/spectre/client/' + name + '.class' for name in (
    'SpectreClientMod', 'gui/ImGuiScreen', 'gui/ClickGuiRenderer', 'imgui/ImGuiManager',
    'module/ModuleRegistry', 'module/BuiltinModuleProvider',
    'security/ProtectedCredentialFiles', 'security/OsCredentialKeys', 'security/PrivacyPolicy', 'security/LocalFiles',
    'account/GameSession', 'util/seedscan/SeedWorldgen', 'util/seedscan/OreSpec',
    'module/impl/render/ProgressBarModule', 'module/impl/misc/SoundDetectorModule',
    'module/impl/render/ore/VanillaOreGenerator', 'module/impl/misc/staff/StaffRosterMonitor'))
LICENSES = ('LICENSE_spectre', 'GONUTS-LICENSE.txt', 'LICENSE_donut-client.txt')
FORBIDDEN = ('SmokeClient', 'SmokeBrandingCapture', 'SmokeBuilderCamera', 'DemoClient',
             'ShowcaseCapture', 'FoundationSmoke', '/fixtures/', 'DiscordPresenceModule', '/webhook/', '/discord/',
             'dev/unknownnova/fabric/', 'net/unknownnova/probe/')
PORT_FILES = ('net/spectre/client/input/LegacyKeys.class', 'net/spectre/client/imgui/SdlPlatform.class',
              'net/spectre/client/platform/NativeFileDialogs.class',
              'net/spectre/client/module/impl/render/DisplayedClock.class',
              'com/example/client/mixin/MixinTimeChangerClockInstance.class',
              'net/spectre/client/util/seedscan/OreTargetRules.class')


def require(condition, message):
    if not condition:
        raise ValueError(message)


def json_object(data):
    require(len(data) <= MAX_JSON, 'Oversized package metadata')
    def pairs(items):
        result = {}
        for key, value in items:
            require(key not in result, 'Duplicate metadata key')
            result[key] = value
        return result
    try:
        result = json.loads(data.decode('utf-8'), object_pairs_hook=pairs,
                            parse_constant=lambda _: require(False, 'Nonfinite metadata value'))
    except (UnicodeError, json.JSONDecodeError, RecursionError) as error:
        raise ValueError('Invalid package metadata') from error
    require(isinstance(result, dict), 'Package metadata must be an object')
    return result


def archive_entries(jar):
    infos = jar.infolist()
    require(0 < len(infos) <= MAX_ENTRIES, 'Invalid archive entry count')
    require(sum(i.file_size for i in infos) <= MAX_EXPANDED, 'Oversized expanded archive')
    result = {}
    for info in infos:
        name = info.filename
        parts = name.rstrip('/').split('/')
        require(name not in result and not name.startswith('/') and '\\' not in name
                and all(p and p not in ('.', '..') and ':' not in p for p in parts), 'Duplicate/unsafe JAR path')
        require(not any(ord(c) < 32 for c in name), 'Control character in JAR path')
        require(not info.flag_bits & 1 and not stat.S_ISLNK(info.external_attr >> 16), 'Encrypted/symlink JAR entry')
        require(0 <= info.file_size <= MAX_ENTRY, 'Oversized JAR entry')
        result[name] = info
    return result


def read(jar, name, limit=MAX_ENTRY):
    info = jar.getinfo(name)
    require(not info.is_dir() and info.file_size <= limit, 'Missing/oversized package member: ' + name)
    data = jar.read(name)
    require(len(data) == info.file_size and data, 'Empty/truncated package member: ' + name)
    return data


def nested_paths(metadata, names):
    entries = metadata.get('jars')
    require(isinstance(entries, list) and entries, 'Nested dependencies absent')
    paths = []
    for entry in entries:
        require(isinstance(entry, dict) and set(entry) == {'file'} and isinstance(entry['file'], str), 'Invalid nested dependency')
        name = entry['file']
        require(name.startswith('META-INF/jars/') and name.endswith('.jar') and name in names,
                'Missing/unsafe nested dependency')
        paths.append(name)
    require(len(set(paths)) == len(paths), 'Duplicate nested dependency')
    require(set(paths) == {n for n in names if n.endswith('.jar')}, 'Undeclared nested dependency')
    return paths


def _verify(path, target):
    require(target in TARGETS, 'Unsupported exact Minecraft target')
    require(not path.is_symlink() and path.is_file() and 0 < path.stat().st_size <= MAX_ARCHIVE,
            'Client must be a bounded regular JAR')
    loader, api = TARGETS[target]
    with zipfile.ZipFile(path) as jar:
        names = archive_entries(jar)
        meta = json_object(read(jar, 'fabric.mod.json', MAX_JSON))
        require(meta.get('id') == 'spectre' and meta.get('name') == 'Unknown Nova'
                and meta.get('environment') == 'client', 'Wrong Spectre/Nova client identity')
        require(isinstance(meta.get('version'), str) and 0 < len(meta['version']) <= 128, 'Missing client version')
        require(meta.get('authors') == ['cody-raves'] and meta.get('license') == 'GPL-3.0-only', 'Lost upstream attribution')
        require(meta.get('entrypoints') == {'client': ['net.spectre.client.SpectreClientMod']}, 'Unexpected production entrypoints')
        custom, depends = meta.get('custom'), meta.get('depends')
        require(isinstance(custom, dict) and custom.get('unknownnova:target') == target, 'Wrong target marker')
        require(isinstance(depends, dict) and depends.get('minecraft') == '=' + target
                and depends.get('java') == '>=25' and depends.get('fabricloader') == '>=' + loader,
                'Wrong exact target, Java or loader requirement')
        require(depends.get('fabric-api') in ('=' + api, '>=' + api), 'Client Fabric API requirement incompatible with pinned managed API')
        require(meta.get('mixins') == json_object((RESOURCES / 'fabric.mod.json').read_bytes())['mixins'], 'Unexpected mixin declarations')
        require(meta.get('accessWidener') == 'spectre.accesswidener', 'Missing production access widener')
        require(read(jar, 'spectre.accesswidener') == (RESOURCES / 'spectre.accesswidener').read_bytes(), 'Modified production access widener')
        for config in ('spectre.mixins.json', 'spectre.indigo.mixins.json'):
            expected = json_object((RESOURCES / config).read_bytes())
            if target == '26.3' and config == 'spectre.mixins.json':
                expected['client'].extend(['MixinSdlEvents', 'MixinTimeChangerClockInstance'])
            actual = json_object(read(jar, config, MAX_JSON))
            require(actual == expected, 'Production mixin configuration drift: ' + config)
            for name in actual['client'] + ([actual['plugin']] if 'plugin' in actual else []):
                qualified = name if name == actual.get('plugin') else actual['package'] + '.' + name
                require(qualified.replace('.', '/') + '.class' in names, 'Missing production mixin class')
        for name in REQUIRED_FILES + LICENSES:
            read(jar, name)
        icon = 'assets/unknownnova/icons/icon_128.png'
        require(meta.get('icon') == icon and read(jar, icon).startswith(b'\x89PNG\r\n\x1a\n'), 'Nova icon absent/invalid')
        require(not any(marker in n for n in names for marker in FORBIDDEN), 'Test/retired/removed classes packaged')
        require(all((name in names) == (target == '26.3') for name in PORT_FILES), 'Foreign/missing target-specific platform adapter')
        for name in names:
            if name.endswith('.class'):
                content = read(jar, name)
                require(content.startswith(b'\xca\xfe\xba\xbe'), 'Invalid class header')
                lowered = content.lower()
                require(b'discord.gg/' not in lowered and b'discordapp.com/api/webhooks/' not in lowered,
                        'Removed invite/webhook URL packaged')
        nested = nested_paths(meta, names)
        for component in ('credential-secure-storage-', 'jna-platform-'):
            require(sum(component in PurePosixPath(n).name for n in nested) == 1, 'Missing/ambiguous native vault library')
        browsers = [n for n in nested if PurePosixPath(n).name.startswith('mcef-modern-nova-source-')]
        require(len(browsers) == 1 and PurePosixPath(browsers[0]).name.startswith('mcef-modern-nova-source-' + target + '-'),
                'Missing/foreign source-built browser')
        # Check each nested ZIP structurally; inspect the browser's actual target and JCEF packaging, not just its filename.
        for name in nested:
            with zipfile.ZipFile(io.BytesIO(read(jar, name))) as dependency:
                dependency_names = archive_entries(dependency)
                if name == browsers[0]:
                    browser = json_object(read(dependency, 'fabric.mod.json', MAX_JSON))
                    require(browser.get('depends', {}).get('minecraft') == '=' + target, 'Foreign-target MCEF metadata')
                    read(dependency, 'LICENSE_mcef-modern')
                    browser_nested = nested_paths(browser, dependency_names)
                    require(any(PurePosixPath(n).name.startswith('jcef-api-') for n in browser_nested), 'JCEF API absent')
    return meta


def verify(path, target):
    """Return checked metadata. No writes, downloads, execution or acceptance-marker changes."""
    try:
        return _verify(Path(path), target)
    except (OSError, KeyError, TypeError, AttributeError, zipfile.BadZipFile, RuntimeError, NotImplementedError) as error:
        raise ValueError('Invalid Spectre distribution package: ' + type(error).__name__) from error


if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--target', required=True, choices=TARGETS)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument('--client', type=Path)
    source.add_argument('--client-dir', type=Path)
    args = parser.parse_args()
    client = args.client
    if args.client_dir is not None:
        candidates = [p for p in args.client_dir.glob('*.jar') if not p.name.endswith('-sources.jar')]
        require(len(candidates) == 1, 'Expected exactly one fresh production client JAR')
        client = candidates[0]
    metadata = verify(client, args.target)
    print('NOVA_SPECTRE_DISTRIBUTION_STATIC_PASS: ' + args.target + ' ' + metadata['version']
          + '; not runtime, signature or release acceptance')
