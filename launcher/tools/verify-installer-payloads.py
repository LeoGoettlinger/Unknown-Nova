#!/usr/bin/env python3
"""Inspect self-built unsigned installer payloads without running a launcher/installer.

Require exact bytes predicted from the checked release binary and pinned Tauri
bundle-type stamping (never normalize the extracted payload). Never signs, publishes,
normalizes a binary, disables OS policy, or substitutes a format-only pass.
"""
import argparse
from contextlib import contextmanager
import hashlib
import importlib.util
import io
import json
import os
from pathlib import Path, PurePosixPath
import plistlib
import re
import shutil
import struct
import subprocess
import tarfile
import tempfile
import threading

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('payload_candidate', Path(__file__).with_name('check-candidate-package.py'))
CANDIDATE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CANDIDATE)
MAX_PACKAGE = 2 * 1024**3
MAX_BINARY = 256 * 1024**2
MAX_TAR = 512 * 1024**2
HEADER = 4 * 1024**2
# Tauri CLI2.13.0, commit9379ff12ec0d87b969bb3e845acc5e34f19f5b31,
# crates/tauri-bundler/src/bundle.rs: patch_binary() replaces the FIRST marker
# then bundle_project() restores the raw binary after every format. No skip flag.
BUNDLE_TOKEN = b'__TAURI_BUNDLE_TYPE_VAR_UNK'
BUNDLE_TYPES = {'deb': b'DEB', 'appimage': b'APP', 'nsis': b'NSS'}
PATHS = {
    'linux-x86_64': [('deb', '*.deb'), ('appimage', '*.AppImage')],
    'windows-x86_64': [('nsis', '*-setup.exe')],
    'macos-aarch64': [('dmg', '*.dmg')],
}


def regular(path, limit):
    if path.is_symlink() or not path.is_file() or not 0 < path.stat().st_size <= limit:
        raise ValueError('Require a bounded, nonempty regular file: ' + path.name)
    return path.stat().st_size


class Digest:
    def __init__(self):
        self.size = 0
        self.hash = hashlib.sha256()
        self.header = bytearray()

    def write(self, data):
        self.size += len(data)
        self.hash.update(data)
        self.header.extend(data[:max(0, HEADER - len(self.header))])

    def result(self, target):
        CANDIDATE.architecture(bytes(self.header), target)
        return {'size': self.size, 'sha256': self.hash.hexdigest()}


def file_digest(path, target):
    regular(path, MAX_BINARY)
    result = Digest()
    with path.open('rb') as stream:
        while data := stream.read(65536):
            if result.size + len(data) > MAX_BINARY:
                raise ValueError('Binary exceeded size bound')
            result.write(data)
    return result.result(target)


def expected_payload(binary, target, kind):
    raw = file_digest(binary, target)
    if kind == 'dmg' and target == 'macos-aarch64':
        return raw, {'type': 'none', 'raw_binary': raw}
    if kind not in BUNDLE_TYPES or (kind == 'nsis') != (target == 'windows-x86_64'):
        raise ValueError('Unsupported bundle-type prediction')
    # Forward-model the pinned bundler's intended bytes in memory, never modify
    # the raw binary or the extracted payload, never mask arbitrary differences.
    data = binary.read_bytes()
    if len(data) != raw['size'] or hashlib.sha256(data).hexdigest() != raw['sha256']:
        raise ValueError('Reference binary changed during prediction')
    offset = data.find(BUNDLE_TOKEN)
    if offset < 0:
        raise ValueError('Pinned Tauri bundle marker missing; refuse unstamped fallback')
    marker = BUNDLE_TOKEN[:-3] + BUNDLE_TYPES[kind]
    predicted = data[:offset] + marker + data[offset + len(marker):]
    digest = Digest(); digest.write(predicted)
    result = digest.result(target)
    transformation = {'type': 'tauri-cli-2.13.0-first-bundle-marker',
                      'offset': offset, 'from': BUNDLE_TOKEN.decode(),
                      'to': marker.decode(), 'raw_binary': raw}
    if kind == 'appimage':
        result, transformation['elf_rpath'] = appimage_reference(predicted, target)
    return result, transformation


def appimage_reference(predicted, target):
    # linuxdeploy07333c6 sets usr/bin executable RPATH to $ORIGIN/../lib.
    # Use the SAME explicitly selected tool as production packaging, and avoid
    # a redundant second strip (Rust release.strip=true). Never touch payload.
    tool = Path(os.environ.get('PATCHELF', ''))
    if os.environ.get('NO_STRIP') != '1' or not tool.is_absolute():
        raise ValueError('Require explicit same-tool PATCHELF and NO_STRIP=1 packaging contract')
    regular(tool, 32 * 1024**2)
    tool_sha = digest_file(tool)
    version = command_output([tool, '--version'], limit=1024).decode('ascii').strip()
    if not re.fullmatch(r'patchelf [0-9]+(?:\.[0-9]+){1,3}(?:[a-z0-9.+-]*)', version):
        raise ValueError('Unknown patchelf version output')
    with tempfile.TemporaryDirectory(prefix='nova-expected-appimage-') as directory:
        reference = Path(directory) / 'reference'
        reference.write_bytes(predicted)
        command_output([tool, '--set-rpath', '$ORIGIN/../lib', reference], limit=1024)
        rpath = command_output([tool, '--print-rpath', reference], limit=1024)
        if rpath != b'$ORIGIN/../lib\n':
            raise ValueError('Unexpected predicted AppImage RPATH')
        result = file_digest(reference, target)
    if digest_file(tool) != tool_sha:
        raise ValueError('Patchelf tool changed during prediction')
    return result, {'linuxdeploy_commit': '07333c6e942c7d71782b66be924c5d867f9dfdfc',
                    'value': '$ORIGIN/../lib', 'no_redundant_strip': True,
                    'tool_sha256': tool_sha, 'tool_version': version}


def stream_command(args, sink, limit, *, input_bytes=None, timeout=180):
    """Portable bounded stdout and stderr, including on Windows pipe handles."""
    errors = []
    stderr = bytearray()
    with subprocess.Popen([str(a) for a in args], stdin=subprocess.PIPE if input_bytes is not None else subprocess.DEVNULL,
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE) as process:
        def read_output():
            count = 0
            try:
                while data := process.stdout.read(65536):
                    count += len(data)
                    if count > limit:
                        raise ValueError('Extractor output exceeded bound')
                    sink.write(data)
            except Exception as error:
                errors.append(error)
                process.kill()

        def read_errors():
            try:
                while data := process.stderr.read(8192):
                    stderr.extend(data[:max(0, 8192 - len(stderr))])
            except Exception as error:
                errors.append(error)
                process.kill()

        readers = [threading.Thread(target=read_output, daemon=True), threading.Thread(target=read_errors, daemon=True)]
        for thread in readers:
            thread.start()
        try:
            if input_bytes is not None:
                process.stdin.write(input_bytes)
                process.stdin.close()
            process.wait(timeout=timeout)
        except Exception:
            process.kill()
            process.wait()
            raise
        finally:
            for thread in readers:
                thread.join(timeout=5)
        if any(thread.is_alive() for thread in readers):
            raise RuntimeError('Extractor pipe did not close')
        if errors:
            raise errors[0]
        if process.returncode:
            detail = bytes(stderr).decode('utf-8', errors='replace')[:2000]
            raise RuntimeError(f'{Path(str(args[0])).name} failed ({process.returncode}): {detail}')


def command_output(args, limit=2 * 1024**2, **kwargs):
    out = io.BytesIO()
    stream_command(args, out, limit, **kwargs)
    return out.getvalue()


def compare(actual, expected):
    if actual != expected:
        raise ValueError('Installer payload differs from predicted checked release binary (no normalization or fallback): expected ' + json.dumps(expected, sort_keys=True) + '; actual ' + json.dumps(actual, sort_keys=True))


def safe_tar_path(name):
    if name.startswith('./'):
        name = name[2:]
    if name in ('', '.'):
        return ''
    parts = name.rstrip('/').split('/')
    if name.startswith('/') or '\\' in name or any(not p or p in ('.', '..') or ':' in p for p in parts) or any(ord(c) < 32 for c in name):
        raise ValueError('Unsafe DEB payload path')
    return '/'.join(parts)


def deb_payload(package, expected, target):
    # Do not extract archive paths onto the filesystem, or run maintainer scripts.
    with tempfile.TemporaryFile() as unpacked:
        stream_command(['dpkg-deb', '--fsys-tarfile', package], unpacked, MAX_TAR)
        unpacked.seek(0)
        with tarfile.open(fileobj=unpacked, mode='r:') as archive:
            selected = None
            for index, member in enumerate(archive):
                if index >= 10000:
                    raise ValueError('Too many DEB entries')
                if safe_tar_path(member.name) == 'usr/bin/unknown-nova-launcher':
                    if selected is not None or not member.isfile() or member.size != expected['size']:
                        raise ValueError('Ambiguous, linked or wrong-sized DEB launcher')
                    selected = member
            if selected is None:
                raise ValueError('DEB launcher missing')
            digest = Digest()
            with archive.extractfile(selected) as stream:
                while data := stream.read(65536):
                    if digest.size + len(data) > expected['size']:
                        raise ValueError('DEB launcher exceeds declared size')
                    digest.write(data)
            result = digest.result(target)
            compare(result, expected)
            return result


def squashfs_offset(package):
    size = regular(package, MAX_PACKAGE)
    with package.open('rb') as stream:
        data = stream.read(min(size, 16 * 1024**2))
    CANDIDATE.architecture(data[:HEADER], 'linux-x86_64')
    if data[8:11] != b'AI\x02':
        raise ValueError('Expected type-2 AppImage, never execute to discover its offset')
    candidates = []
    start = 0
    while (offset := data.find(b'hsqs', start)) >= 0:
        start = offset + 4
        if offset + 96 > len(data):
            continue
        block = struct.unpack_from('<I', data, offset + 12)[0]
        log = struct.unpack_from('<H', data, offset + 22)[0]
        version = struct.unpack_from('<HH', data, offset + 28)
        used = struct.unpack_from('<Q', data, offset + 40)[0]
        if version == (4, 0) and 4096 <= block <= 1024**2 and 12 <= log <= 20 and block == 1 << log and 96 <= used <= size - offset:
            candidates.append(offset)
    if len(candidates) != 1:
        raise ValueError('Missing or ambiguous bounded AppImage SquashFS superblock')
    return candidates[0]


def appimage_payload(package, expected, target):
    offset = squashfs_offset(package)
    digest = Digest()
    stream_command(['unsquashfs', '-cat', '-o', offset, package, 'usr/bin/unknown-nova-launcher'], digest, expected['size'])
    result = digest.result(target)
    compare(result, expected)
    return result


def nsis_entry(listing, expected_size):
    entries = []
    for block in listing.decode('utf-8', errors='strict').replace('\r\n', '\n').strip().split('\n\n'):
        fields = {}
        for line in block.splitlines():
            if ' = ' not in line:
                continue
            key, value = line.split(' = ', 1)
            if key in fields:
                raise ValueError('Ambiguous NSIS entry metadata')
            fields[key] = value
        name = fields.get('Path', '').replace('\\', '/')
        if name.casefold() in ('unknown-nova-launcher.exe', '$instdir/unknown-nova-launcher.exe'):
            if fields.get('Size') != str(expected_size) or fields.get('Folder') == '+' or fields.get('Symbolic Link') or fields.get('Hard Link'):
                raise ValueError('Wrong-sized or linked NSIS launcher')
            entries.append(fields['Path'])
    if len(entries) != 1:
        raise ValueError('Missing or ambiguous NSIS launcher')
    return entries[0]


def nsis_payload(package, expected, target):
    tool = shutil.which('7z')
    if not tool:
        fallback = Path('C:/Program Files/7-Zip/7z.exe')
        if not fallback.is_file():
            raise ValueError('7-Zip is required for non-executing NSIS inspection')
        tool = str(fallback)
    entry = nsis_entry(command_output([tool, 'l', '-slt', '-ba', '-bd', '-sccUTF-8', '--', package]), expected['size'])
    digest = Digest()
    stream_command([tool, 'x', '-so', '-bd', '-y', '--', package, entry], digest, expected['size'])
    result = digest.result(target)
    compare(result, expected)
    return result


@contextmanager
def mounted_dmg(package):
    with tempfile.TemporaryDirectory(prefix='nova-payload-') as directory:
        mount = Path(directory) / 'volume'
        mount.mkdir()
        attached = False
        try:
            # Explicitly accept only the bundled GPL license in this disposable CI check.
            # License text/prompts can precede attach's XML even with -plist.
            # Do not strip/guess XML: require successful attach, then query the
            # clean machine-readable inventory separately (no license prompt).
            command_output(['hdiutil', 'attach', '-readonly', '-nobrowse', '-noautoopen', '-plist', '-mountpoint', mount, package], input_bytes=b'Y\n')
            attached = True
            inventory = plistlib.loads(command_output(['hdiutil', 'info', '-plist']))
            images = [image for image in inventory.get('images', [])
                      if Path(image.get('image-path', '')).resolve() == package.resolve()]
            if len(images) != 1:
                raise ValueError('Cannot identify exact mounted DMG image')
            mounts = [e.get('mount-point') for e in images[0].get('system-entities', []) if 'mount-point' in e]
            # macOS reports /private/var/... for the /var/... tempfile alias.
            # Compare canonical identity, not spelling, still exactly one mount
            # and never accept a different directory or additional volume.
            if (len(mounts) != 1 or not isinstance(mounts[0], str)
                    or Path(mounts[0]).resolve() != mount.resolve()):
                raise ValueError('Unexpected DMG mount inventory: ' + json.dumps({'expected': str(mount.resolve()), 'reported': mounts})[:2000])
            apps = list(mount.glob('*.app'))
            if len(apps) != 1 or apps[0].name != 'Unknown Nova Launcher.app' or apps[0].is_symlink():
                raise ValueError('Ambiguous or foreign app in DMG')
            executable = apps[0] / 'Contents/MacOS/unknown-nova-launcher'
            if not executable.resolve().is_relative_to(mount.resolve()):
                raise ValueError('DMG executable escapes private mount')
            info = apps[0] / 'Contents/Info.plist'
            if not info.resolve().is_relative_to(mount.resolve()):
                raise ValueError('DMG metadata escapes private mount')
            regular(info, 1024**2)
            metadata = plistlib.loads(info.read_bytes())
            if metadata.get('CFBundleIdentifier') != 'net.unknownnova.launcher' or metadata.get('CFBundleExecutable') != 'unknown-nova-launcher':
                raise ValueError('Foreign DMG app identity')
            yield apps[0], executable
        finally:
            if attached or mount.is_mount():
                # Only our exact private mount, never arbitrary disks or system volumes.
                command_output(['hdiutil', 'detach', mount])


def dmg_payload(package, expected, target):
    with mounted_dmg(package) as (_, executable):
        result = file_digest(executable, target)
        compare(result, expected)
        return result


def unique_metadata(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError('Duplicate candidate metadata key')
        result[key] = value
    return result


def reject_constant(value):
    raise ValueError('Nonfinite candidate metadata')


def digest_file(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def verify(bundle, binary, target, candidate_report, report):
    if target not in PATHS or report.exists() or report.is_symlink() or not report.parent.is_dir():
        raise ValueError('Require reviewed target and a new report in an existing directory')
    expected = file_digest(binary, target)
    regular(candidate_report, 1024**2)
    candidate = json.loads(candidate_report.read_text(), object_pairs_hook=unique_metadata, parse_constant=reject_constant)
    if not isinstance(candidate, dict) or candidate_report.resolve().parent != report.parent.resolve():
        raise ValueError('Require colocated object candidate metadata')
    source = subprocess.check_output(['git', 'rev-parse', 'HEAD'], cwd=ROOT, text=True).strip()
    if (candidate.get('schema') != 1 or candidate.get('scope') != 'internal-production-package-candidate-NOT-A-RELEASE'
            or candidate.get('source_commit') != source or candidate.get('target') != target
            or candidate.get('version') != CANDIDATE.versions() or candidate.get('binary_sha256') != expected['sha256']
            or candidate.get('architecture_checked') is not True or candidate.get('release_build') is not True
            or candidate.get('publish_ready') is not False or candidate.get('signing_accepted') is not False):
        raise ValueError('Missing/mismatched checked release-binary provenance')
    inspect = {'deb': deb_payload, 'appimage': appimage_payload, 'nsis': nsis_payload, 'dmg': dmg_payload}
    packages = []
    for kind, pattern in PATHS[target]:
        found = list((bundle / kind).glob(pattern))
        if len(found) != 1:
            raise ValueError('Expected exactly one ' + kind + ' installer')
        package = found[0]
        size = regular(package, MAX_PACKAGE)
        digest = digest_file(package)
        predicted, transformation = expected_payload(binary, target, kind)
        try:
            actual = inspect[kind](package.resolve(), predicted, target)
            compare(actual, predicted)
        except Exception as error:
            raise ValueError(kind + ' payload inspection: ' + str(error)) from error
        if regular(package, MAX_PACKAGE) != size or digest_file(package) != digest:
            raise ValueError('Build installer changed during inspection')
        suffix = {'deb': '.deb', 'appimage': '.AppImage', 'nsis': '-setup.exe', 'dmg': '.dmg'}[kind]
        staged = report.parent / f"unknown-nova-launcher-{candidate['version']}-{target}{suffix}"
        if regular(staged, MAX_PACKAGE) != size or digest_file(staged) != digest:
            raise ValueError('Staged installer differs from inspected build installer')
        packages.append({'file': staged.name, 'build_package': package.name, 'format': kind, 'size': size,
                         'sha256': digest, 'payload': actual, 'exact_predicted_binary_match': True,
                         'expected_transformation': transformation})
    compare(file_digest(binary, target), expected)
    result = {'schema': 1, 'source_commit': source, 'version': candidate['version'], 'target': target,
              'scope': 'internal-unsigned-installer-payload-inspection-NOT-A-RELEASE',
              'reference_binary': expected, 'packages': packages, 'payload_identity_verified': True,
              'installer_execution_accepted': False, 'signing_accepted': False, 'publish_ready': False}
    with report.open('x', encoding='utf-8') as stream:
        stream.write(json.dumps(result, indent=2) + '\n')
    print('::notice::NOVA_INSTALLER_PAYLOADS=' + json.dumps(result, separators=(',', ':')))
    return result


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['bundle', 'binary', 'candidate-report', 'report']:
        parser.add_argument('--' + name, required=True, type=Path)
    parser.add_argument('--target', required=True, choices=sorted(PATHS))
    args = parser.parse_args()
    try:
        verify(args.bundle, args.binary, args.target, args.candidate_report, args.report)
    except Exception as error:
        message = str(error)[:6000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')
        print('::error::Installer payload inspection failed: ' + message, flush=True)
        raise SystemExit(1)
