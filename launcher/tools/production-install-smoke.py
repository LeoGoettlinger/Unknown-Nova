#!/usr/bin/env python3
"""Disposable hosted-CI production installation/removal, never launcher execution.

Only same-run downloaded, source-bound candidates after payload/transport checks.
No debug hooks, login, OS trust-policy changes, signing or release publication.
"""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import shutil
import sys
import tarfile
import tempfile


def module(name, file):
    spec = importlib.util.spec_from_file_location(name, Path(__file__).with_name(file))
    result = importlib.util.module_from_spec(spec); spec.loader.exec_module(result)
    return result


PAYLOAD = module('production_payload', 'verify-installer-payloads.py')
DOWNLOAD = module('production_download', 'verify-candidate-download.py')
BRANCH = 'refs/heads/arena/3456389a-unknown-nova'
PACKAGE = 'unknown-nova-launcher'
# Pinned Tauri CLI2.13.0 / tauri-bundler linux/gst_plugin.rs, commit
# 9379ff12ec0d87b969bb3e845acc5e34f19f5b31: reviewed per-app plugin, NOT
# arbitrary /usr/lib writes or a system-wide GStreamer search directory.
GST_PATH = 'usr/lib/Unknown Nova Launcher/gstreamer-1.0/libgsttauriasset.so'
GST_DIRS = {'usr/lib', 'usr/lib/Unknown Nova Launcher', 'usr/lib/Unknown Nova Launcher/gstreamer-1.0'}
GST_SHA256 = '7e94585bd146e20022df4fee574f10967840bae9ded3b5099a13b182cdb0d2f8'
PLATFORMS = {'linux-x86_64': 'linux', 'windows-x86_64': 'win32', 'macos-aarch64': 'darwin'}
FIXTURE = {
    'settings.json': b'{"memory_mb":7168,"java_path":"","auto_update":false,"offline_mode":true}',
    'instances/default/saves/foreign-world/sentinel.txt': b'preserve existing 26.2 world',
    'targets/26.3/instances/default/saves/foreign-world/sentinel.txt': b'preserve existing 26.3 world',
    'production-install-owned.txt': b'CI-created fixture, not actual customer data',
}


def command(args, **kwargs):
    return PAYLOAD.command_output(args, limit=8 * 1024**2, timeout=300, **kwargs)


def new_child(path, root):
    if path.is_symlink() or path.exists() or path.resolve().parent != root:
        raise ValueError('Require a fresh direct child of RUNNER_TEMP')
    return path.resolve()


def user_directory(target):
    if target == 'windows-x86_64':
        base = Path(os.environ['LOCALAPPDATA'])
    elif target == 'macos-aarch64':
        base = Path.home() / 'Library/Application Support'
    else:
        base = Path(os.environ.get('XDG_DATA_HOME', str(Path.home() / '.local/share')))
    if not base.is_absolute() or base.is_symlink() or not base.resolve().is_relative_to(Path.home().resolve()):
        raise ValueError('Require hosted-runner standard per-user data directory')
    path = base / 'UnknownNovaLauncher'
    if path.is_symlink() or path.exists():
        raise ValueError('Refuse to touch pre-existing launcher user data')
    return path


def make_fixture(path):
    path.mkdir(parents=True)
    for name, contents in FIXTURE.items():
        file = path / name; file.parent.mkdir(parents=True, exist_ok=True)
        with file.open('xb') as stream: stream.write(contents)


def preserved(path):
    if path.is_symlink() or not path.is_dir():
        raise ValueError('Installation/removal damaged user data directory')
    files = {p.relative_to(path).as_posix(): p for p in path.rglob('*') if not p.is_dir() or p.is_symlink()}
    if set(files) != set(FIXTURE):
        raise ValueError('Installation/removal changed fixture user-data inventory')
    for name, file in files.items():
        if file.is_symlink() or not file.is_file() or file.read_bytes() != FIXTURE[name]:
            raise ValueError('Installation/removal changed fixture settings/world data')


def cleanup_fixture(path):
    # Never recursively delete unknown/new data after a failure.
    try: preserved(path)
    except (ValueError, OSError): return
    for name in FIXTURE: (path / name).unlink()
    for directory in sorted(path.rglob('*'), key=lambda p: len(p.parts), reverse=True):
        if directory.is_dir() and not directory.is_symlink(): directory.rmdir()
    path.rmdir()


def package_digest(path, record):
    if PAYLOAD.regular(path, PAYLOAD.MAX_PACKAGE) != record['size'] or PAYLOAD.digest_file(path) != record['sha256']:
        raise ValueError('Downloaded installer changed before/after use')


def installed_binary(path, record, target):
    actual = PAYLOAD.file_digest(path, target)
    PAYLOAD.compare(actual, record['payload'])
    return actual


def deb_preflight(package, version):
    for field, expected in [('Package', PACKAGE), ('Version', version), ('Architecture', 'amd64')]:
        if command(['dpkg-deb', '--field', package, field]).decode().strip() != expected:
            raise ValueError('Unexpected DEB identity/version/architecture')
    inventory = command(['dpkg-query', '-W', '-f=${binary:Package}\n']).decode().splitlines()
    if any(name.split(':')[0] == PACKAGE for name in inventory):
        raise ValueError('Refuse pre-existing Debian package or residual configuration')
    files = []
    with tempfile.TemporaryFile() as stream:
        PAYLOAD.stream_command(['dpkg-deb', '--fsys-tarfile', package], stream, PAYLOAD.MAX_TAR)
        stream.seek(0)
        with tarfile.open(fileobj=stream, mode='r:') as archive:
            seen = set()
            for index, entry in enumerate(archive):
                if index >= 10000: raise ValueError('Too many DEB install entries')
                name = PAYLOAD.safe_tar_path(entry.name)
                if name in seen: raise ValueError('Duplicate DEB install entry')
                seen.add(name)
                if not name: continue
                if not (name in ('usr', 'usr/bin', 'usr/share') or name.startswith(('usr/bin/', 'usr/share/'))
                        or name == GST_PATH or (entry.isdir() and name in GST_DIRS)):
                    raise ValueError('DEB would write outside reviewed /usr application paths: ' + name[:500])
                path = Path('/') / name
                # Do not allow a symlinked ancestor to redirect privileged install.
                if path.resolve() != path or path.is_symlink():
                    raise ValueError('Redirected DEB install path')
                if entry.isdir(): continue
                if not entry.isfile() or path.exists():
                    raise ValueError('DEB would overwrite existing file or install a link')
                if name == GST_PATH:
                    if not 0 < entry.size <= 32 * 1024**2:
                        raise ValueError('Unexpected asset GStreamer plugin size')
                    digest = PAYLOAD.Digest()
                    with archive.extractfile(entry) as plugin:
                        while chunk := plugin.read(65536):
                            if digest.size + len(chunk) > entry.size:
                                raise ValueError('Asset GStreamer plugin exceeded declared size')
                            digest.write(chunk)
                    result = digest.result('linux-x86_64')
                    if result['size'] != entry.size or result['sha256'] != GST_SHA256:
                        raise ValueError('Asset GStreamer plugin differs from pinned Tauri x86_64 SHA256')
                files.append(path)
    if not {Path('/usr/bin/unknown-nova-launcher'), Path('/') / GST_PATH}.issubset(files):
        raise ValueError('DEB main executable or pinned asset GStreamer plugin missing')
    return files


def linux_install(folder, records, install, data, version):
    record = records['deb']; package = folder / record['file']
    package_digest(package, record)
    files = deb_preflight(package, version)
    attempted = False
    try:
        attempted = True
        command(['sudo', '-n', 'apt-get', 'install', '--yes', '--no-install-recommends', '--no-remove', str(package.resolve())])
        status = command(['dpkg-query', '-W', '-f=${Status}\n${Version}\n${Architecture}\n', PACKAGE]).decode().splitlines()
        if status != ['install ok installed', version, 'amd64'] or not all(p.is_file() and not p.is_symlink() for p in files):
            raise ValueError('DEB installation inventory/status mismatch')
        actual = installed_binary(Path('/usr/bin/unknown-nova-launcher'), record, 'linux-x86_64')
        if PAYLOAD.digest_file(Path('/') / GST_PATH) != GST_SHA256:
            raise ValueError('Installed asset GStreamer plugin differs from pinned SHA256')
        preserved(data)
    finally:
        if attempted: command(['sudo', '-n', 'dpkg', '--remove', PACKAGE])
    if any(p.exists() or p.is_symlink() for p in files):
        raise ValueError('Debian removal left package files behind')
    preserved(data); package_digest(package, record)
    deb = {'format': 'deb', 'installer_process_executed': True, 'installed_binary': actual,
           'installed_and_removed': True, 'fixture_user_data_preserved': True}
    # AppImage has no system installer: test portable file placement/permissions,
    # exact container copy and extracted payload, NOT AppImage runtime execution.
    record = records['appimage']; package = folder / record['file']; package_digest(package, record)
    install.mkdir(); portable = install / 'UnknownNovaLauncher.AppImage'
    try:
        shutil.copyfile(package, portable); portable.chmod(0o755)
        package_digest(portable, record)
        if not os.access(portable, os.X_OK): raise ValueError('Portable AppImage is not executable')
        actual = PAYLOAD.appimage_payload(portable, record['payload'], 'linux-x86_64')
    finally:
        if portable.is_file() and not portable.is_symlink(): portable.unlink()
        install.rmdir()
    preserved(data); package_digest(package, record)
    return [deb, {'format': 'appimage', 'installer_process_executed': False, 'portable_placement_and_removal': True,
                  'installed_binary': actual, 'fixture_user_data_preserved': True, 'appimage_executed': False}]


def windows_install(folder, records, install, data, version):
    record = records['nsis']; package = folder / record['file']; package_digest(package, record)
    if any(c.isspace() for c in str(install)):
        raise ValueError('NSIS /D requires a whitespace-free disposable install path')
    uninstaller = install / 'uninstall.exe'
    copy = new_child(install.parent / 'nova-production-uninstall.exe', install.parent)
    try:
        command([package, '/S', f'/D={install}'])
        actual = installed_binary(install / 'unknown-nova-launcher.exe', record, 'windows-x86_64')
        PAYLOAD.regular(uninstaller, 64 * 1024**2)
        preserved(data)
    finally:
        if uninstaller.exists() or uninstaller.is_symlink():
            PAYLOAD.regular(uninstaller, 64 * 1024**2)
            shutil.copyfile(uninstaller, copy)
            try:
                if PAYLOAD.digest_file(copy) != PAYLOAD.digest_file(uninstaller):
                    raise ValueError('Uninstaller copy changed')
                # Standard NSIS synchronous cleanup, outside the locked install
                # directory; no trust-policy change or deletion of app data.
                command([copy, '/S', f'_?={install}'])
            finally:
                copy.unlink()
    if (install / 'unknown-nova-launcher.exe').exists() or uninstaller.exists():
        raise ValueError('NSIS removal left application executables behind')
    preserved(data); package_digest(package, record)
    return [{'format': 'nsis', 'installer_process_executed': True, 'installed_binary': actual,
             'installed_and_removed': True, 'fixture_user_data_preserved': True}]


def mac_install(folder, records, install, data, version):
    record = records['dmg']; package = folder / record['file']; package_digest(package, record)
    install.mkdir()
    try:
        with PAYLOAD.mounted_dmg(package) as (app, _):
            destination = install / app.name
            shutil.copytree(app, destination, symlinks=True)
        executable = destination / 'Contents/MacOS/unknown-nova-launcher'
        if not executable.resolve().is_relative_to(install.resolve()):
            raise ValueError('Installed DMG executable escapes private install')
        actual = installed_binary(executable, record, 'macos-aarch64')
        preserved(data)
    finally:
        # Only the fresh owned app-copy directory, never /Applications/customer data.
        if install.is_symlink(): raise ValueError('Install root redirected during copy')
        shutil.rmtree(install)
    if install.exists(): raise ValueError('App bundle removal failed')
    preserved(data); package_digest(package, record)
    return [{'format': 'dmg', 'installer_process_executed': False, 'installed_binary': actual,
             'disposable_app_copy_and_removal': True, 'fixture_user_data_preserved': True}]


def run(download, transport_report, install, target, report):
    if (os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted'
            or os.environ.get('GITHUB_REF') != BRANCH or PLATFORMS.get(target) != sys.platform):
        raise ValueError('Production install tests require the exact branch on a disposable matching GitHub-hosted runner')
    root = Path(os.environ['RUNNER_TEMP']).resolve(strict=True)
    install = new_child(install, root)
    report = new_child(report, root)
    data = user_directory(target)
    if download.resolve().is_relative_to(install) or install.is_relative_to(download.resolve()):
        raise ValueError('Install must be separate from downloaded artifacts')
    source = os.environ['GITHUB_SHA']; version = PAYLOAD.CANDIDATE.versions()
    if command(['git', 'rev-parse', 'HEAD']).decode().strip() != source:
        raise ValueError('Checkout does not match the expected candidate source')
    rehash = DOWNLOAD.verify(download, source, version, root / f'INSTALL-REHASH-{target}.json')
    transport = DOWNLOAD.metadata(transport_report)
    # Compare entire scoped report, not just an unbound success boolean.
    if transport != rehash:
        raise ValueError('Earlier fresh-runner transport report disagrees with current downloaded bytes')
    folder = download / f'launcher-current-{target}-UNSIGNED-NOT-A-RELEASE'
    proof = DOWNLOAD.metadata(folder / 'INSTALLER-PAYLOADS.json')
    records = {p['format']: p for p in proof['packages']}
    make_fixture(data)
    try:
        results = {'linux-x86_64': linux_install, 'windows-x86_64': windows_install, 'macos-aarch64': mac_install}[target](
            folder, records, install, data, version)
        preserved(data)
        result = {'schema': 1, 'source_commit': source, 'version': version, 'target': target,
                  'scope': 'hosted-production-install-remove-roundtrip-NOT-A-RELEASE', 'packages': results,
                  'installation_roundtrip_verified': True, 'launcher_executed': False,
                  'installed_game_account_restart_accepted': False, 'real_user_machine_accepted': False,
                  'signing_accepted': False, 'publish_ready': False}
        with report.open('x', encoding='utf-8') as stream: stream.write(json.dumps(result, indent=2) + '\n')
        print('::notice::NOVA_PRODUCTION_INSTALL=' + json.dumps(result, separators=(',', ':')))
        return result
    finally:
        cleanup_fixture(data)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['download', 'transport-report', 'install', 'report']:
        parser.add_argument('--' + name, required=True, type=Path)
    parser.add_argument('--target', required=True, choices=PLATFORMS)
    args = parser.parse_args()
    try: run(args.download, args.transport_report, args.install, args.target, args.report)
    except Exception as error:
        message = str(error)[:6000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')
        print('::error::Production install roundtrip failed: ' + message, flush=True)
        raise SystemExit(1)
