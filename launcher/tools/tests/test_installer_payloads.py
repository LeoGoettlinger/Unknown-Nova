"""Synthetic installer/parser fixtures. Never installer execution or trusted-signature acceptance."""
import hashlib
import importlib.util
import io
import json
from pathlib import Path
import plistlib
import shutil
import struct
import sys
import tarfile
import tempfile
import unittest
from unittest.mock import patch

SPEC = importlib.util.spec_from_file_location('installer_payloads', Path(__file__).resolve().parents[1] / 'verify-installer-payloads.py')
TOOL = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(TOOL)


def binary(target='linux-x86_64'):
    data = bytearray(256)
    if target == 'linux-x86_64':
        data[:6] = b'\x7fELF\x02\x01'; struct.pack_into('<H', data, 18, 62)
    elif target == 'windows-x86_64':
        data[:2] = b'MZ'; struct.pack_into('<I', data, 60, 96)
        data[96:100] = b'PE\0\0'; struct.pack_into('<H', data, 100, 0x8664)
    else:
        struct.pack_into('<II', data, 0, 0xfeedfacf, 0x0100000c)
    data[128:128+len(TOOL.BUNDLE_TOKEN)] = TOOL.BUNDLE_TOKEN
    return bytes(data)


def tar_bytes(entries):
    out = io.BytesIO()
    with tarfile.open(fileobj=out, mode='w') as archive:
        for name, data, kind in entries:
            member = tarfile.TarInfo(name); member.type = kind
            member.size = len(data) if kind == tarfile.REGTYPE else 0
            if kind in (tarfile.SYMTYPE, tarfile.LNKTYPE): member.linkname = 'foreign'
            archive.addfile(member, io.BytesIO(data) if member.size else None)
    return out.getvalue()


class InstallerPayloadTests(unittest.TestCase):
    def setUp(self):
        # Parser/provenance fixtures are intentionally not native ELF programs.
        # Exercise the external same-tool RPATH model separately below.
        def reference(data, target):
            return self.digest(data, target), {'linuxdeploy_commit': '07333c6e942c7d71782b66be924c5d867f9dfdfc',
                'value': '$ORIGIN/../lib', 'no_redundant_strip': True,
                'tool_sha256': 'f' * 64, 'tool_version': 'patchelf 0.18.0'}
        self.rpath = patch.object(TOOL, 'appimage_reference', side_effect=reference)
        self.rpath.start(); self.addCleanup(self.rpath.stop)

    def digest(self, data, target='linux-x86_64'):
        digest = TOOL.Digest(); digest.write(data); return digest.result(target)

    def fixture(self, root, target='linux-x86_64'):
        raw = root / 'release-binary'; raw.write_bytes(binary(target))
        expected = self.digest(raw.read_bytes(), target)
        bundle = root / 'bundle'; out = root / 'staged'; out.mkdir()
        for kind, pattern in TOOL.PATHS[target]:
            folder = bundle / kind; folder.mkdir(parents=True)
            name = {'deb': 'build.deb', 'appimage': 'build.AppImage', 'nsis': 'build-setup.exe', 'dmg': 'build.dmg'}[kind]
            package = folder / name; package.write_bytes(b'synthetic container: ' + kind.encode())
            suffix = {'deb': '.deb', 'appimage': '.AppImage', 'nsis': '-setup.exe', 'dmg': '.dmg'}[kind]
            shutil.copyfile(package, out / f'unknown-nova-launcher-0.3.0-beta.1-{target}{suffix}')
        metadata = {'schema': 1, 'scope': 'internal-production-package-candidate-NOT-A-RELEASE',
                    'source_commit': 'a' * 40, 'version': '0.3.0-beta.1', 'target': target,
                    'binary_sha256': expected['sha256'], 'architecture_checked': True, 'release_build': True,
                    'publish_ready': False, 'signing_accepted': False}
        candidate = out / 'CANDIDATE-INFO.json'; candidate.write_text(json.dumps(metadata))
        return bundle, raw, candidate, out / 'INSTALLER-PAYLOADS.json', metadata, expected

    def run_verify(self, fixture, target='linux-x86_64', **patches):
        bundle, raw, candidate, report, _, expected = fixture
        with patch.object(TOOL.CANDIDATE, 'versions', return_value='0.3.0-beta.1'), \
             patch.object(TOOL.subprocess, 'check_output', return_value='a' * 40), \
             patch.object(TOOL, 'deb_payload', **patches.get('deb', {'side_effect': lambda package, predicted, target: predicted})), \
             patch.object(TOOL, 'appimage_payload', **patches.get('appimage', {'side_effect': lambda package, predicted, target: predicted})), \
             patch.object(TOOL, 'nsis_payload', side_effect=lambda package, predicted, target: predicted), \
             patch.object(TOOL, 'dmg_payload', side_effect=lambda package, predicted, target: predicted), patch('builtins.print'):
            return TOOL.verify(bundle, raw, target, candidate, report)

    @unittest.skipUnless(shutil.which('dpkg-deb'), 'requires actual dpkg-deb, no simulated extractor fallback')
    def test_actual_deb_container_extracts_exact_synthetic_payload_without_execution(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory); tree = root / 'package'
            (tree / 'DEBIAN').mkdir(parents=True); (tree / 'usr/bin').mkdir(parents=True)
            (tree / 'DEBIAN/control').write_text(
                'Package: nova-payload-fixture\nVersion: 0.0.0\nArchitecture: amd64\n'
                'Maintainer: Fixture <fixture@example.invalid>\nDescription: non-executed synthetic payload test\n')
            payload = binary(); executable = tree / 'usr/bin/unknown-nova-launcher'
            executable.write_bytes(payload); executable.chmod(0o755)
            package = root / 'fixture.deb'
            TOOL.command_output(['dpkg-deb', '--build', '--root-owner-group', tree, package])
            expected = self.digest(payload)
            self.assertEqual(TOOL.deb_payload(package, expected, 'linux-x86_64'), expected)
            with self.assertRaisesRegex(ValueError, 'differs'):
                TOOL.deb_payload(package, dict(expected, sha256='0' * 64), 'linux-x86_64')

    def test_all_platform_reports_bind_staged_container_and_exact_binary_without_acceptance(self):
        for target in TOOL.PATHS:
            with self.subTest(target=target), tempfile.TemporaryDirectory() as d:
                fixture = self.fixture(Path(d), target); result = self.run_verify(fixture, target)
                self.assertTrue(result['payload_identity_verified'])
                self.assertEqual(result['reference_binary'], fixture[-1])
                for field in ['publish_ready', 'signing_accepted', 'installer_execution_accepted']:
                    self.assertIs(result[field], False)
                for package in result['packages']:
                    staged = fixture[3].parent / package['file']
                    self.assertEqual(hashlib.sha256(staged.read_bytes()).hexdigest(), package['sha256'])
                    self.assertEqual(package['payload'], TOOL.expected_payload(fixture[1], target, package['format'])[0])
                    self.assertTrue(package['exact_predicted_binary_match'])
                    self.assertEqual(package['expected_transformation']['raw_binary'], fixture[-1])

    def test_pinned_bundle_marker_prediction_is_exact_forward_only_and_format_specific(self):
        for target, kinds in [('linux-x86_64', ['deb', 'appimage']), ('windows-x86_64', ['nsis']), ('macos-aarch64', ['dmg'])]:
            with self.subTest(target=target), tempfile.TemporaryDirectory() as directory:
                path = Path(directory) / 'raw'; data = binary(target) + TOOL.BUNDLE_TOKEN; path.write_bytes(data)
                for kind in kinds:
                    predicted, change = TOOL.expected_payload(path, target, kind)
                    wanted = data if kind == 'dmg' else data.replace(TOOL.BUNDLE_TOKEN, TOOL.BUNDLE_TOKEN[:-3] + TOOL.BUNDLE_TYPES[kind], 1)
                    self.assertEqual(predicted, self.digest(wanted, target))
                    self.assertEqual(path.read_bytes(), data)
                    self.assertEqual(change['raw_binary'], self.digest(data, target))
                    if kind != 'dmg': self.assertEqual(change['offset'], 128)
                path.write_bytes(data.replace(TOOL.BUNDLE_TOKEN, b'x' * len(TOOL.BUNDLE_TOKEN)))
                if target != 'macos-aarch64':
                    with self.assertRaisesRegex(ValueError, 'marker missing'): TOOL.expected_payload(path, target, kinds[0])

    def test_same_tool_rpath_forward_model_modifies_only_private_expected_copy(self):
        self.rpath.stop()
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory); tool = root / 'patchelf'; tool.write_bytes(b'synthetic external tool')
            calls = []
            def output(args, **kwargs):
                calls.append(args)
                if args[1] == '--version': return b'patchelf 0.18.0\n'
                if args[1] == '--set-rpath':
                    self.assertEqual(args[2], '$ORIGIN/../lib')
                    self.assertEqual(args[3].read_bytes(), binary())
                    args[3].write_bytes(binary() + b'explicit RPATH modification')
                    return b''
                self.assertEqual(args[1], '--print-rpath')
                return b'$ORIGIN/../lib\n'
            with patch.dict(TOOL.os.environ, {'PATCHELF': str(tool), 'NO_STRIP': '1'}), patch.object(TOOL, 'command_output', side_effect=output):
                actual, info = TOOL.appimage_reference(binary(), 'linux-x86_64')
            self.assertEqual(actual, self.digest(binary() + b'explicit RPATH modification'))
            self.assertEqual(info['tool_sha256'], hashlib.sha256(tool.read_bytes()).hexdigest())
            self.assertEqual(len(calls), 3)
            self.assertFalse(calls[1][3].exists())
            for env in [{'PATCHELF': str(tool)}, {'PATCHELF': 'patchelf', 'NO_STRIP': '1'}]:
                with patch.dict(TOOL.os.environ, env, clear=True), self.assertRaisesRegex(ValueError, 'packaging contract'):
                    TOOL.appimage_reference(binary(), 'linux-x86_64')

    def test_candidate_provenance_and_false_publication_flags_cannot_be_forged(self):
        for key, bad in [('schema', 2), ('scope', 'release'), ('source_commit', 'b' * 40),
                         ('version', '1.0.0'), ('target', 'windows-x86_64'), ('binary_sha256', '0' * 64),
                         ('architecture_checked', False), ('release_build', False), ('publish_ready', True), ('signing_accepted', True)]:
            with self.subTest(key=key), tempfile.TemporaryDirectory() as d:
                fixture = self.fixture(Path(d)); metadata = dict(fixture[-2], **{key: bad})
                fixture[2].write_text(json.dumps(metadata))
                with self.assertRaises(ValueError): self.run_verify(fixture)
                self.assertFalse(fixture[3].exists())

    def test_malformed_duplicate_nonfinite_or_linked_metadata_is_rejected(self):
        for text in ['[]', 'null', '{', '{"schema":1,"schema":1}', '{"number":NaN}']:
            with self.subTest(text=text), tempfile.TemporaryDirectory() as d:
                fixture = self.fixture(Path(d)); fixture[2].write_text(text)
                with self.assertRaises(ValueError): self.run_verify(fixture)
                self.assertFalse(fixture[3].exists())
        with tempfile.TemporaryDirectory() as d:
            fixture = self.fixture(Path(d)); original = Path(d) / 'original'; fixture[2].rename(original); fixture[2].symlink_to(original)
            with self.assertRaises(ValueError): self.run_verify(fixture)

    def test_wrong_missing_duplicate_or_mutated_containers_fail_without_report(self):
        for mode in ['missing', 'duplicate', 'mismatch', 'mutated', 'staged-corrupt', 'staged-link']:
            with self.subTest(mode=mode), tempfile.TemporaryDirectory() as d:
                fixture = self.fixture(Path(d)); package = fixture[0] / 'deb/build.deb'
                patches = {}
                if mode == 'missing': package.unlink()
                elif mode == 'duplicate': (package.parent / 'extra.deb').write_bytes(b'extra')
                elif mode == 'mismatch': patches = {'deb': {'return_value': dict(fixture[-1], sha256='0' * 64)}}
                elif mode == 'mutated':
                    def mutate(*_):
                        package.write_bytes(b'changed during extraction'); return fixture[-1]
                    patches = {'deb': {'side_effect': mutate}}
                else:
                    staged = next(fixture[3].parent.glob('*.deb')); staged.unlink()
                    if mode == 'staged-corrupt': staged.write_bytes(b'corrupt')
                    else: staged.symlink_to(package)
                with self.assertRaises(ValueError): self.run_verify(fixture, **patches)
                self.assertFalse(fixture[3].exists())

    def test_existing_or_dangling_link_reports_are_not_overwritten(self):
        for linked in [False, True]:
            with tempfile.TemporaryDirectory() as d:
                fixture = self.fixture(Path(d))
                if linked: fixture[3].symlink_to(Path(d) / 'absent')
                else: fixture[3].write_bytes(b'preserve')
                with self.assertRaises(ValueError): self.run_verify(fixture)
                if not linked: self.assertEqual(fixture[3].read_bytes(), b'preserve')

    def test_digest_rejects_wrong_architecture_empty_links_and_bounds(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'binary'; path.write_bytes(binary())
            self.assertEqual(TOOL.file_digest(path, 'linux-x86_64'), self.digest(binary()))
            for target in ['windows-x86_64', 'macos-aarch64', 'foreign']:
                with self.assertRaises(ValueError): TOOL.file_digest(path, target)
            with patch.object(TOOL, 'MAX_BINARY', 10), self.assertRaises(ValueError): TOOL.file_digest(path, 'linux-x86_64')
            path.write_bytes(b'')
            with self.assertRaises(ValueError): TOOL.file_digest(path, 'linux-x86_64')
            path.unlink(); path.symlink_to(Path(d) / 'missing')
            with self.assertRaises(ValueError): TOOL.file_digest(path, 'linux-x86_64')

    def test_streaming_external_tools_enforces_errors_limits_and_timeout(self):
        self.assertEqual(TOOL.command_output([sys.executable, '-c', 'print("fixture")']), b'fixture\n')
        with self.assertRaisesRegex(RuntimeError, 'failed'):
            TOOL.command_output([sys.executable, '-c', 'import sys;sys.stderr.write("fixture failure");sys.exit(7)'])
        with self.assertRaisesRegex(ValueError, 'bound'):
            TOOL.command_output([sys.executable, '-c', 'import sys;sys.stdout.buffer.write(b"x"*100000)'], limit=10)
        with self.assertRaises(TOOL.subprocess.TimeoutExpired):
            TOOL.command_output([sys.executable, '-c', 'import time;time.sleep(5)'], timeout=0.05)
        self.assertEqual(TOOL.command_output([sys.executable, '-c', 'import sys;sys.stdout.buffer.write(sys.stdin.buffer.read())'], input_bytes=b'Y\n'), b'Y\n')

    def test_deb_tar_reads_only_expected_regular_file_and_exact_hash(self):
        payload = binary(); expected = self.digest(payload)
        data = tar_bytes([('./usr/bin/unknown-nova-launcher', payload, tarfile.REGTYPE)])
        def output(args, sink, limit):
            self.assertEqual(args[0:2], ['dpkg-deb', '--fsys-tarfile']); self.assertEqual(limit, TOOL.MAX_TAR); sink.write(data)
        with patch.object(TOOL, 'stream_command', side_effect=output):
            self.assertEqual(TOOL.deb_payload(Path('fixture.deb'), expected, 'linux-x86_64'), expected)

    def test_deb_traversal_links_duplicates_wrong_size_or_wrong_hash_are_rejected(self):
        payload = binary(); expected = self.digest(payload); entry = ('usr/bin/unknown-nova-launcher', payload, tarfile.REGTYPE)
        variants = [[entry, entry], [('usr/bin/unknown-nova-launcher', b'', tarfile.SYMTYPE)],
                    [('usr/bin/unknown-nova-launcher', b'', tarfile.LNKTYPE)],
                    [('usr/bin/unknown-nova-launcher', b'short', tarfile.REGTYPE)],
                    [('usr/bin/unknown-nova-launcher', payload[:-1] + b'x', tarfile.REGTYPE)], []]
        variants += [[entry, (name, b'foreign', tarfile.REGTYPE)] for name in ['../escape', '/root', 'usr/../escape', 'x\\y', 'C:/drive', 'x/\ncontrol']]
        for entries in variants:
            data = tar_bytes(entries)
            with self.subTest(entries=[x[0] for x in entries]), patch.object(TOOL, 'stream_command', side_effect=lambda args, sink, limit: sink.write(data)):
                with self.assertRaises(ValueError): TOOL.deb_payload(Path('fixture.deb'), expected, 'linux-x86_64')

    def appimage(self, path, offsets=(512,)):
        data = bytearray(binary() + bytes(2048)); data[8:11] = b'AI\x02'
        for offset in offsets:
            data[offset:offset+4] = b'hsqs'; struct.pack_into('<I', data, offset+12, 131072)
            struct.pack_into('<H', data, offset+22, 17); struct.pack_into('<HH', data, offset+28, 4, 0)
            struct.pack_into('<Q', data, offset+40, 128)
        path.write_bytes(data)

    def test_appimage_offset_does_not_execute_image_and_rejects_ambiguity(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'fixture.AppImage'; self.appimage(path)
            self.assertEqual(TOOL.squashfs_offset(path), 512)
            self.appimage(path, (512, 1024))
            with self.assertRaises(ValueError): TOOL.squashfs_offset(path)
            self.appimage(path, ())
            with self.assertRaises(ValueError): TOOL.squashfs_offset(path)
            self.appimage(path); data = bytearray(path.read_bytes()); data[10] = 1; path.write_bytes(data)
            with self.assertRaises(ValueError): TOOL.squashfs_offset(path)

    def test_appimage_extracts_one_stdout_payload_with_size_bound_not_appimage_execution(self):
        expected = self.digest(binary())
        def output(args, sink, limit):
            self.assertEqual(args, ['unsquashfs', '-cat', '-o', 512, Path('fixture.AppImage'), 'usr/bin/unknown-nova-launcher'])
            self.assertEqual(limit, len(binary())); sink.write(binary())
        with patch.object(TOOL, 'squashfs_offset', return_value=512), patch.object(TOOL, 'stream_command', side_effect=output):
            self.assertEqual(TOOL.appimage_payload(Path('fixture.AppImage'), expected, 'linux-x86_64'), expected)

    def test_nsis_listing_requires_one_nonlinked_correct_size_payload(self):
        for path in ['unknown-nova-launcher.exe', '$INSTDIR\\unknown-nova-launcher.exe']:
            listing = f'Path = {path}\r\nSize = 256\r\nFolder = -\r\n'.encode()
            self.assertEqual(TOOL.nsis_entry(listing, 256), path)
        for listing in [b'', b'Path = ../unknown-nova-launcher.exe\nSize = 256',
                        b'Path = unknown-nova-launcher.exe\nSize = 255',
                        b'Path = unknown-nova-launcher.exe\nSize = 256\nFolder = +',
                        b'Path = unknown-nova-launcher.exe\nSize = 256\nSymbolic Link = foreign',
                        b'Path = unknown-nova-launcher.exe\nSize = 256\nSize = 256',
                        b'Path = unknown-nova-launcher.exe\nSize = 256\n\nPath = UNKNOWN-NOVA-LAUNCHER.EXE\nSize = 256']:
            with self.subTest(listing=listing), self.assertRaises(ValueError): TOOL.nsis_entry(listing, 256)

    def test_nsis_is_inspected_with_7zip_never_silent_install(self):
        expected = self.digest(binary('windows-x86_64'), 'windows-x86_64')
        def output(args, sink, limit):
            self.assertEqual(args, ['7z', 'x', '-so', '-bd', '-y', '--', Path('fixture-setup.exe'), 'unknown-nova-launcher.exe'])
            self.assertEqual(limit, expected['size']); sink.write(binary('windows-x86_64'))
        with patch.object(TOOL.shutil, 'which', return_value='7z'), patch.object(TOOL, 'command_output', return_value=b'Path = unknown-nova-launcher.exe\nSize = 256'), patch.object(TOOL, 'stream_command', side_effect=output):
            self.assertEqual(TOOL.nsis_payload(Path('fixture-setup.exe'), expected, 'windows-x86_64'), expected)

    def test_dmg_is_readonly_private_and_detached_even_after_bad_metadata(self):
        for bad in [False, True, 'invalid-plist', 'foreign-mount', 'duplicate-mount', 'canonical-alias']:
            calls = []
            def output(args, **kwargs):
                calls.append(args)
                if args[1] == 'detach': return b''
                if args[1] == 'info':
                    if bad == 'invalid-plist': return b'invalid'
                    mount = calls[0][calls[0].index('-mountpoint')+1]
                    mounts = [str(mount)]
                    if bad == 'foreign-mount': mounts = [str(mount.parent / 'foreign')]
                    if bad == 'duplicate-mount': mounts *= 2
                    if bad == 'canonical-alias': mounts = [str(mount / '..' / mount.name)]
                    return plistlib.dumps({'images': [{'image-path': str(Path('fixture.dmg').resolve()),
                        'system-entities': [{'mount-point': value} for value in mounts]}]})
                self.assertEqual(kwargs['input_bytes'], b'Y\n')
                self.assertIn('-readonly', args); self.assertNotIn('-noverify', args)
                mount = args[args.index('-mountpoint')+1]
                app = mount / 'Unknown Nova Launcher.app/Contents'; (app / 'MacOS').mkdir(parents=True)
                (app / 'MacOS/unknown-nova-launcher').write_bytes(binary('macos-aarch64'))
                (app / 'Info.plist').write_bytes(plistlib.dumps({'CFBundleIdentifier': 'foreign' if bad is True else 'net.unknownnova.launcher', 'CFBundleExecutable': 'unknown-nova-launcher'}))
                return b'Bundled GPL license text and license acceptance prompt.\n' + plistlib.dumps({'system-entities': [{'mount-point': str(mount)}]})
            with self.subTest(bad=bad), patch.object(TOOL, 'command_output', side_effect=output):
                expected = self.digest(binary('macos-aarch64'), 'macos-aarch64')
                if bad and bad != 'canonical-alias':
                    with self.assertRaises((ValueError, plistlib.InvalidFileException)): TOOL.dmg_payload(Path('fixture.dmg'), expected, 'macos-aarch64')
                else: self.assertEqual(TOOL.dmg_payload(Path('fixture.dmg'), expected, 'macos-aarch64'), expected)
                self.assertEqual(calls[-1][0:2], ['hdiutil', 'detach'])
                self.assertEqual(calls[-1][-1], calls[0][calls[0].index('-mountpoint')+1])
