#!/usr/bin/env python3
"""Fail-closed unsigned beta staging/publication. Stable channels and old releases are untouched."""
import argparse
import hashlib
import importlib.util
import json
import os
import platform
from pathlib import Path
import re
import shutil
import subprocess
import struct
import tempfile
import tomllib
import traceback

ROOT = Path(__file__).resolve().parents[2]
REPO = 'LeoGoettlinger/Unknown-Nova'
PLATFORMS = ('linux-x86_64', 'windows-x86_64', 'macos-aarch64', 'macos-x86_64')
CLIENT_FILES = {'unknown-nova.jar', 'fabric-api.jar', 'fabric-profile.json', 'minecraft-profile.json',
                'unknown-nova-release.json', 'java-packages.lock.json', 'release-build.json'}
COMMON = {'unknown-nova-source.tar.gz', 'INSTALLATION.md', 'RELEASE-NOTES.md',
          'LAUNCHER-LICENSE.txt', 'CLIENT-LICENSE.txt', 'NOTICE_clients', 'BETA-COMMIT.txt', 'SHA256SUMS.txt'}


def load(path, name):
    spec = importlib.util.spec_from_file_location(name, ROOT/path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def config():
    data = json.loads((ROOT/'beta-release.json').read_text())
    if (set(data) != {'schema', 'version', 'targets', 'launcher_platforms', 'prerelease'}
            or type(data['schema']) is not int or data['schema'] != 1 or data['prerelease'] is not True
            or data['targets'] != ['26.2', '26.3'] or data['launcher_platforms'] != list(PLATFORMS)
            or not isinstance(data['version'], str)
            or not re.fullmatch(r'(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)-beta\.[1-9][0-9]*', data['version'])
            or len(data['version']) > 48):
        raise ValueError('Only exact supported beta versions/targets/platforms may be published')
    return data


def commit():
    sha = subprocess.check_output(['git', 'rev-parse', 'HEAD'], cwd=ROOT, text=True).strip()
    if not re.fullmatch(r'[0-9a-f]{40}', sha) or os.environ.get('GITHUB_SHA', sha) != sha:
        raise ValueError('Checkout is not the dispatched immutable commit')
    if subprocess.check_output(['git', 'status', '--porcelain', '--untracked-files=no'], cwd=ROOT, text=True):
        raise ValueError('Tracked source changes after checkout')
    return sha


def publication_authorized(version):
    event = os.environ.get('GITHUB_EVENT_NAME', '')
    if event == 'workflow_dispatch':
        value = os.environ.get('NOVA_BETA_PUBLISH', '')
        if value not in ('true', 'false'):
            raise ValueError('Explicit boolean publication input required')
        return value == 'true'
    if event != 'push':
        raise ValueError('Only explicit dispatch or committed beta request may authorize publication')
    request = json.loads((ROOT/'.github/beta-release-request.json').read_text())
    branch = 'arena/3456389a-unknown-nova'
    if (set(request) != {'schema', 'version', 'branch', 'publish', 'request_id'}
            or type(request['schema']) is not int or request['schema'] != 1
            or request['version'] != version or request['branch'] != branch
            or request['publish'] is not True
            or os.environ.get('GITHUB_REF') != 'refs/heads/'+branch
            or not isinstance(request['request_id'], str)
            or not re.fullmatch(r'[0-9a-f]{32}', request['request_id'])):
        raise ValueError('Request must explicitly authorize this beta on the fixed working branch')
    return True


def restore_unused_yarn_mirror():
    # npm ci consumes package-lock.json. Yarn's Flatpak/Bun compatibility export
    # is NOT an input to this npm build, but CLI preparation can regenerate its
    # optional platform entries on macOS. Restore ONLY that proven output; never
    # a runtime dependency lock, Cargo file, source or unknown tracked change.
    mirror = 'launcher/ui/yarn.lock'
    dirty = subprocess.check_output(['git', 'diff', '--name-only', '-z', 'HEAD', '--'], cwd=ROOT).decode().rstrip('\0').split('\0')
    if dirty == ['']:
        return
    if dirty != [mirror]:
        status = subprocess.check_output(['git', 'status', '--porcelain', '--untracked-files=no'], cwd=ROOT, text=True)
        text = ('Unexpected tracked build changes; nothing restored: '+status)[-12000:]
        print('::error::'+text.replace('%','%25').replace('\r','%0D').replace('\n','%0A'), flush=True)
        raise ValueError('Build changed source or an authoritative dependency lock')
    # Apply the same checkout filters/EOL rules as actions/checkout. Restoring
    # raw LF blob bytes under core.autocrlf=true leaves Git status dirty.
    original = subprocess.check_output(['git', 'cat-file', '--filters', 'HEAD:'+mirror], cwd=ROOT)
    path = ROOT/mirror
    if path.is_symlink() or not path.is_file():
        raise ValueError('Compatibility mirror is not a regular file')
    generated = digest(path)
    path.write_bytes(original)
    print('::notice::Restored unused platform-generated Yarn compatibility mirror only; generated SHA-256='
          +generated+'; restored checkout SHA-256='+hashlib.sha256(original).hexdigest()
          +'; npm package-lock, Cargo lock and all other tracked files were unchanged.', flush=True)


def tags(version):
    return [f'client-v{version}.mc26.2', f'client-v{version}.mc26.3', f'launcher-v{version}']


def synchronized(version):
    if 'beta-release.json' not in (ROOT/'unknown-nova/build.gradle').read_text():
        raise ValueError('Client build must consume the reviewed beta config')
    workspace = tomllib.loads((ROOT/'launcher/Cargo.toml').read_text())['workspace']['package']['version']
    if workspace != version:
        raise ValueError('Cargo and beta versions differ')
    for name in ('crates/launcher/tauri.conf.json', 'ui/package.json', 'ui/package-lock.json'):
        data = json.loads((ROOT/'launcher'/name).read_text())
        if data['version'] != version or (name.endswith('package-lock.json') and data['packages']['']['version'] != version):
            raise ValueError('Launcher/UI version mismatch: '+name)
    packages = tomllib.loads((ROOT/'launcher/Cargo.lock').read_text())['package']
    owned = {'liquidbounce', 'liquidlauncher-gui', 'liquidlauncher-minecraft', 'unknown-nova-launcher'}
    found = {p['name'] for p in packages if p['name'] in owned and p['version'] == version}
    if found != owned:
        raise ValueError('Cargo lock workspace versions differ')


def api(path):
    return json.loads(subprocess.check_output(['gh', 'api', f'repos/{REPO}/{path}'], text=True))


def release_catalog():
    # Explicit pagination works with older gh clients too (no --slurp flag).
    releases = []
    for page in range(1, 101):
        batch = api(f'releases?per_page=100&page={page}')
        if not isinstance(batch, list) or len(batch) > 100 or any(not isinstance(r, dict) or not isinstance(r.get('tag_name'), str) for r in batch):
            raise ValueError('Invalid GitHub release catalog')
        releases.extend(batch)
        if len(batch) < 100:
            return releases
    raise ValueError('Release catalog pagination bound exceeded; refuse ambiguous publication')


def absent(version):
    # Successful reads are required: auth/network errors must never mean "not found".
    existing = {r['tag_name'] for r in release_catalog()}
    for tag in tags(version):
        references = api('git/matching-refs/tags/'+tag)
        if tag in existing or any(r['ref'] == 'refs/tags/'+tag for r in references):
            raise ValueError('Refusing existing release/tag (never clobber): '+tag)


def digest(path):
    if path.is_symlink() or not path.is_file() or path.stat().st_size == 0:
        raise ValueError('Missing/empty/symlink asset: '+str(path))
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def checksum_text(folder, names):
    return ''.join(f'{digest(folder/name)}  {name}\n' for name in sorted(names))


def exact(folder, expected):
    if folder.is_symlink() or not folder.is_dir() or {p.name for p in folder.iterdir()} != set(expected):
        raise ValueError('Unexpected/missing asset inventory: '+str(folder))
    for name in expected:
        digest(folder/name)


def verify_client(folder, target, version):
    builder = load('launcher/tools/build-release.py', 'beta_builder')
    metadata = builder.client_verifier().verify(folder/'unknown-nova.jar', target)
    if metadata['version'] != version+'+mc'+target:
        raise ValueError('Wrong embedded beta client version')
    manifest = json.loads((folder/'unknown-nova-release.json').read_text())
    expected_version = version+'.mc'+target
    if (manifest['schema'] != 2 or manifest['minecraft'] != target or manifest['version'] != expected_version
            or manifest['fabric_loader'] != builder.TARGETS[target][0] or manifest['java_major'] != 25
            or type(manifest['sequence']) is not int or manifest['sequence'] <= 0
            or {f['name'] for f in manifest['files']} != set(builder.FILES) or len(manifest['files']) != 4):
        raise ValueError('Wrong beta distribution schema/version/target/files')
    for item in manifest['files']:
        path = folder/item['name']
        if (item['sha256'] != digest(path) or item['size'] != path.stat().st_size
                or item['url'] != f'https://github.com/{REPO}/releases/download/client-v{expected_version}/{path.name}'):
            raise ValueError('Manifest asset does not match local bytes/target release')
    lock = builder.temurin.validate_lock(json.loads((folder/'java-packages.lock.json').read_text()))
    if manifest['java_packages'] != builder.temurin.manifest_packages(lock):
        raise ValueError('Java lock and manifest packages differ')
    report = json.loads((folder/'release-build.json').read_text())
    if (report['client_sha256'] != digest(folder/'unknown-nova.jar')
            or report['manifest_sha256'] != digest(folder/'unknown-nova-release.json')
            or report['java_lock_sha256'] != digest(folder/'java-packages.lock.json') or report['files'] != manifest['files']):
        raise ValueError('Release build report differs from assets')


def prepare_client(version, sha):
    target = os.environ['BETA_TARGET']
    if target not in config()['targets'] or os.environ.get('BETA_VERSION') != version:
        raise ValueError('Wrong dispatched target/version')
    candidates = [p for p in (ROOT/'beta-client-input').rglob('*.jar') if not p.name.endswith('-sources.jar')]
    if len(candidates) != 1 or candidates[0].is_symlink():
        raise ValueError('Expected exactly one accepted production client JAR')
    builder = load('launcher/tools/build-release.py', 'beta_builder_prepare')
    builder.build(candidates[0], ROOT/'beta-client', version+'.mc'+target, int(os.environ['GITHUB_RUN_ID']), target)
    folder = ROOT/'beta-client'
    verify_client(folder, target, version)
    (folder/'BETA-COMMIT.txt').write_text(sha+'\n', encoding='utf-8')


def platform_check(expected, build_target=None):
    system = platform.system()
    machine = platform.machine().lower()
    actual = {('Linux', 'x86_64'): 'linux-x86_64', ('Windows', 'amd64'): 'windows-x86_64',
              ('Darwin', 'arm64'): 'macos-aarch64', ('Darwin', 'x86_64'): 'macos-x86_64'}.get((system, machine))
    if build_target:
        if (actual, expected, build_target) != ('macos-x86_64', 'macos-aarch64', 'aarch64-apple-darwin'):
            raise ValueError('Only explicit Intel-macOS to ARM64-macOS cross compilation is supported')
        return
    if actual != expected:
        raise ValueError('Native runner architecture differs from advertised installer: '+str((system, machine, expected)))


def arm64_executable(path):
    digest_value = digest(path)
    with path.open('rb') as stream:
        header = stream.read(32)
    if (len(header) != 32 or header[:4] != b'\xcf\xfa\xed\xfe'
            or struct.unpack_from('<I', header, 4)[0] != 0x0100000c
            or struct.unpack_from('<I', header, 12)[0] != 2):
        raise ValueError('Expected a thin ARM64 Mach-O executable, not Intel/fat/debug metadata')
    return digest_value


def verify_arm_package(version, sha):
    platform_check('macos-aarch64', os.environ.get('BETA_BUILD_TARGET') or None)
    bundle = ROOT/'launcher/target/aarch64-apple-darwin/release/bundle'
    # DMG-only bundling may remove the intermediate .app directory. The Cargo
    # executable is retained; verify it independently against the real DMG.
    binary = Path('Contents/MacOS/unknown-nova-launcher')
    expected = arm64_executable(bundle.parent/'unknown-nova-launcher')
    staged = ROOT/'beta-launcher'
    name = next(iter(installer_names(version, 'macos-aarch64')))
    image = staged/name
    image_digest = digest(image)
    # Inspect the application INSIDE the actual staged DMG, mounted read-only in
    # a fresh owned directory. Never infer architecture from a filename/host.
    with tempfile.TemporaryDirectory(prefix='nova-arm64-dmg-') as temp:
        mount = Path(temp)
        # Match the established package-smoke installer: the retained GPL
        # license embedded in our DMG must be explicitly accepted in CI.
        subprocess.run(['hdiutil', 'attach', '-readonly', '-nobrowse', '-mountpoint', str(mount), str(image)],
                       input='Y\n', text=True, check=True, timeout=120)
        try:
            mounted = list(mount.glob('*.app'))
            if len(mounted) != 1 or mounted[0].is_symlink() or arm64_executable(mounted[0]/binary) != expected:
                raise ValueError('Staged DMG does not contain the verified ARM64 executable')
        finally:
            subprocess.run(['hdiutil', 'detach', str(mount)], check=True, timeout=120)
    proof = {'schema': 1, 'source_commit': sha, 'kind': 'cross-built-on-intel-macos',
             'target': 'aarch64-apple-darwin', 'executable_sha256': expected,
             'dmg_sha256': image_digest, 'dmg_executable_matches': True}
    path = staged/'ARM64-VERIFICATION.json'
    if path.exists():
        raise ValueError('Refusing existing architecture evidence')
    path.write_text(json.dumps(proof, indent=2)+'\n', encoding='utf-8')


def verify_arm_proof(folder, version, sha):
    proof = json.loads((folder/'ARM64-VERIFICATION.json').read_text())
    expected = {'schema': 1, 'source_commit': sha, 'kind': 'cross-built-on-intel-macos',
                'target': 'aarch64-apple-darwin', 'executable_sha256': proof.get('executable_sha256'),
                'dmg_sha256': digest(folder/next(iter(installer_names(version, 'macos-aarch64')))),
                'dmg_executable_matches': True}
    if (proof != expected or type(proof['schema']) is not int or proof['dmg_executable_matches'] is not True
            or not isinstance(proof['executable_sha256'], str) or not re.fullmatch('[0-9a-f]{64}', proof['executable_sha256'])):
        raise ValueError('ARM64 proof does not bind the exact staged DMG/source/architecture')


def installer_names(version, platform):
    stage = load('launcher/tools/stage-preview.py', 'beta_installer')
    return {f'unknown-nova-launcher-{version}-{platform}{suffix}' for _, suffix in stage.TARGETS[platform]}


def assemble(version, sha):
    incoming, output = ROOT/'beta-input', ROOT/'beta-output'
    expected_dirs = {'beta-client-'+t for t in config()['targets']} | {'beta-launcher-'+p for p in PLATFORMS}
    if {p.name for p in incoming.iterdir()} != expected_dirs or output.exists():
        raise ValueError('Incomplete beta artifacts or existing output')
    # Validate ALL inputs before staging even one release directory.
    for target in config()['targets']:
        folder = incoming/('beta-client-'+target)
        exact(folder, CLIENT_FILES | {'BETA-COMMIT.txt'})
        if (folder/'BETA-COMMIT.txt').read_text() != sha+'\n':
            raise ValueError('Client package commit mismatch')
        verify_client(folder, target, version)
    for platform in PLATFORMS:
        folder = incoming/('beta-launcher-'+platform)
        names = installer_names(version, platform)
        checksums = f'SHA256SUMS-{platform}.txt'
        exact(folder, names | {checksums, 'BETA-COMMIT.txt'} | ({'ARM64-VERIFICATION.json'} if platform == 'macos-aarch64' else set()))
        if platform == 'macos-aarch64':
            verify_arm_proof(folder, version, sha)
        if (folder/'BETA-COMMIT.txt').read_text() != sha+'\n':
            raise ValueError('Installer package commit mismatch')
        if (folder/checksums).read_text() != checksum_text(folder, names):
            raise ValueError('Installer checksum mismatch')
    output.mkdir()
    source = output/'unknown-nova-source.tar.gz'
    subprocess.run(['git', 'archive', '--format=tar.gz', '--prefix=unknown-nova/', '-o', str(source), sha], cwd=ROOT, check=True)
    for tag in tags(version):
        folder = output/tag
        folder.mkdir()
        if tag.startswith('client-'):
            target = tag.rsplit('.mc', 1)[1]
            for name in CLIENT_FILES:
                shutil.copyfile(incoming/('beta-client-'+target)/name, folder/name)
        else:
            for platform in PLATFORMS:
                for name in installer_names(version, platform):
                    shutil.copyfile(incoming/('beta-launcher-'+platform)/name, folder/name)
            shutil.copyfile(incoming/'beta-launcher-macos-aarch64/ARM64-VERIFICATION.json', folder/'ARM64-VERIFICATION.json')
        shutil.copyfile(source, folder/source.name)
        for src, name in [('BETA-RELEASE.md', 'INSTALLATION.md'), ('BETA-CHANGELOG.md', 'RELEASE-NOTES.md'),
                          ('launcher/LICENSE', 'LAUNCHER-LICENSE.txt'), ('unknown-nova/LICENSE', 'CLIENT-LICENSE.txt'),
                          ('unknown-nova/NOTICE_clients', 'NOTICE_clients')]:
            shutil.copyfile(ROOT/src, folder/name)
        (folder/'BETA-COMMIT.txt').write_text(sha+'\n', encoding='utf-8')
        (folder/'SHA256SUMS.txt').write_text(checksum_text(folder, {p.name for p in folder.iterdir()}), encoding='utf-8')
    source.unlink()
    verify_output(version, sha)


def verify_output(version, sha):
    output = ROOT/'beta-output'
    if {p.name for p in output.iterdir()} != set(tags(version)):
        raise ValueError('Wrong output releases')
    for tag in tags(version):
        folder = output/tag
        names = CLIENT_FILES if tag.startswith('client-') else set().union(*(installer_names(version, p) for p in PLATFORMS)) | {'ARM64-VERIFICATION.json'}
        exact(folder, names | COMMON)
        if ((folder/'BETA-COMMIT.txt').read_text() != sha+'\n'
                or (folder/'SHA256SUMS.txt').read_text() != checksum_text(folder, (names | COMMON)-{'SHA256SUMS.txt'})):
            raise ValueError('Changed release bytes/checksums/commit')
        if tag.startswith('client-'):
            verify_client(folder, tag.rsplit('.mc', 1)[1], version)
        else:
            verify_arm_proof(folder, version, sha)


def validate_remote(release, tag, sha, folder, draft):
    verifier = load('launcher/tools/verify-preview-publication.py', 'beta_remote')
    names = {p.name for p in folder.iterdir()}
    verifier.validate(release, tag, sha, draft, names)
    if {a['name'] for a in release['assets']} != names:
        raise ValueError('Unexpected remote assets')
    for asset in release['assets']:
        path = folder/asset['name']
        if asset['size'] != path.stat().st_size or asset['digest'] != 'sha256:'+digest(path):
            raise ValueError('GitHub asset digest/size differs from verified local bytes')


def publish(version, sha):
    if os.environ.get('GITHUB_ACTIONS') != 'true':
        raise ValueError('Publication is CI-only')
    if not publication_authorized(version):
        raise ValueError('Publication was not explicitly authorized')
    synchronized(version)
    verify_output(version, sha)
    absent(version)
    releases = []
    # Stage and validate every draft before publishing any. Existing drafts/tags
    # are never edited or reused; failed drafts remain private for inspection.
    for tag in tags(version):
        folder = ROOT/'beta-output'/tag
        notes = (ROOT/'BETA-CHANGELOG.md').read_text()+f'\n\nVerified source: `{sha}`. CI: https://github.com/{REPO}/actions/runs/{os.environ["GITHUB_RUN_ID"]}\n'
        subprocess.run(['gh', 'release', 'create', tag, '--repo', REPO, '--target', sha, '--draft', '--prerelease',
                        '--title', 'Unknown Nova '+tag+' — unsigned beta', '--notes', notes,
                        *[str(p) for p in sorted(folder.iterdir())]], check=True)
        candidates = release_catalog()
        matches = [r for r in candidates if r['tag_name'] == tag]
        if len(matches) != 1:
            raise ValueError('Draft is missing or ambiguous')
        release = api('releases/'+str(matches[0]['id']))
        validate_remote(release, tag, sha, folder, True)
        releases.append((tag, release['id']))
    # GitHub has no multi-release atomic transaction. All drafts have passed; a
    # later API failure may leave a partial set public, never a falsely stable tag.
    for tag, release_id in releases:
        subprocess.run(['gh', 'release', 'edit', tag, '--repo', REPO, '--draft=false', '--prerelease', '--latest=false'], check=True)
        validate_remote(api('releases/'+str(release_id)), tag, sha, ROOT/'beta-output'/tag, False)
        reference = api('git/ref/tags/'+tag)['object']
        if reference != {'sha': sha, 'type': 'commit', 'url': f'https://api.github.com/repos/{REPO}/git/commits/{sha}'}:
            raise ValueError('Published tag does not resolve directly to the verified commit')
        print('BETA_PUBLISHED: https://github.com/'+REPO+'/releases/tag/'+tag, flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command', choices=['preflight', 'platform', 'source-check', 'arm-package', 'client', 'assemble', 'publish'])
    args = parser.parse_args()
    migration = ROOT / 'migration/SOURCE-IMPORT.json'
    if migration.exists() and not json.loads(migration.read_text())['acceptance']['release_authorized']:
        raise ValueError('Spectre migration: publication/legacy packaging is locked pending new three-target acceptance and explicit release authorization')

    if args.command == 'source-check':
        if os.environ.get('GITHUB_ACTIONS') != 'true':
            raise ValueError('Build-output normalization is CI-only; never rewrite a local working tree')
        restore_unused_yarn_mirror()
        commit()
        return
    version, sha = config()['version'], commit()
    if args.command == 'preflight':
        authorized = publication_authorized(version)
        synchronized(version)
        absent(version)
        with open(os.environ['GITHUB_OUTPUT'], 'a', encoding='utf-8') as stream:
            stream.write('version='+version+'\npublish='+str(authorized).lower()+'\n')
    elif args.command == 'platform':
        platform_check(os.environ['BETA_PLATFORM'], os.environ.get('BETA_BUILD_TARGET') or None)
    elif args.command == 'arm-package':
        verify_arm_package(version, sha)
    elif args.command == 'client':
        prepare_client(version, sha)
    elif args.command == 'assemble':
        assemble(version, sha)
    else:
        publish(version, sha)


if __name__ == '__main__':
    try:
        main()
    except Exception:
        # Keep failures diagnosable when GitHub's full-log download is unavailable.
        text = traceback.format_exc(limit=12)[-18000:]
        for offset in range(0, len(text), 3000):
            print('::error::Beta release failure: '+text[offset:offset+3000].replace('%','%25').replace('\r','%0D').replace('\n','%0A'), flush=True)
        raise SystemExit(1)
