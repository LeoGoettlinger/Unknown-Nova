import base64
import copy
import hashlib
import importlib.util
import io
import json
from pathlib import Path
import subprocess
import tarfile
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('fabric_oracle', Path(__file__).resolve().parents[1]/'fabric-predicate-oracle.py')
oracle = importlib.util.module_from_spec(spec)
spec.loader.exec_module(oracle)


class FabricOracleChecks(unittest.TestCase):
    def vectors(self):
        return json.loads(oracle.VECTORS.read_text(encoding='utf-8'))

    def archive(self, issue=None):
        manifest = json.loads(oracle.MANIFEST.read_text(encoding='utf-8'))
        names = list(manifest['sources'])
        if issue == 'path':
            digest = manifest['sources'].pop(names[0])
            names[0] = 'src/main/java/net/fabricmc/../../escape.java'
            manifest['sources'][names[0]] = digest
        buffer = io.BytesIO()
        with tarfile.open(fileobj=buffer, mode='w:gz') as archive:
            for index, name in enumerate(names):
                content = f'// original synthetic source {index}\n'.encode()
                manifest['sources'][name] = hashlib.sha256(content).hexdigest()
                if issue == 'source_hash' and index == 0:
                    content += b'changed'
                entry = tarfile.TarInfo(f'fabric-loader-{oracle.COMMIT}/{name}')
                entry.size = len(content)
                if issue == 'link' and index == 0:
                    entry.type = tarfile.SYMTYPE
                    entry.linkname = '/outside'
                if issue == 'oversize' and index == 0:
                    entry.size = oracle.MAX_SOURCE+1
                    content = b'x'*entry.size
                archive.addfile(entry, io.BytesIO(content))
                if issue == 'duplicate' and index == 0:
                    archive.addfile(entry, io.BytesIO(content))
        raw = buffer.getvalue()
        manifest['archive_sha256'] = hashlib.sha256(raw).hexdigest()
        return raw, manifest

    def test_manifest_binds_exact_loader_commit_and_twenty_pristine_source_files(self):
        manifest = json.loads(oracle.MANIFEST.read_text(encoding='utf-8'))
        self.assertEqual((manifest['loader'], manifest['commit'], manifest['archive_sha256']), ('0.19.3', oracle.COMMIT, oracle.ARCHIVE_SHA256))
        self.assertEqual(len(manifest['sources']), 20)
        for name, digest in manifest['sources'].items():
            self.assertTrue(name.startswith('src/main/'))
            self.assertRegex(digest, r'^[0-9a-f]{64}$')
        self.assertIn('src/main/java/net/fabricmc/loader/impl/util/version/VersionPredicateParser.java', manifest['sources'])

    def test_corpus_is_deterministic_unique_bounded_and_contains_every_fixed_vector(self):
        pairs = oracle.corpus(self.vectors())
        self.assertEqual(len(pairs), 23154)
        self.assertEqual(pairs, oracle.corpus(self.vectors()))
        self.assertEqual(len(pairs), len(set(pairs)))
        for case in self.vectors()['cases']:
            self.assertIn((case['actual'], case['requirement']), pairs)
        self.assertIn(('0.20.0', '^0.19.3'), pairs)
        self.assertIn(('1.2-beta', '1.x'), pairs)
        self.assertIn(('1.2.3.4', '1.2.3.x'), pairs)

    def test_suffix_corpus_crosses_numeric_and_lexical_prerelease_order_and_builds(self):
        pairs=oracle.corpus(self.vectors())
        for pair in [('1.0-alpha.2','<1.0-alpha.10'),('1.0-rc.2+build.7','=1.0+other'),('1.0-01','>=1.0-beta'),('1.0+bad_build','^1.0-alpha')]:
            self.assertIn(pair,pairs)

    def test_wrong_vector_pin_or_missing_vectors_are_not_accepted(self):
        for field, value in [('loader', '0.20.1'), ('upstream_commit', 'f'*40), ('cases', [])]:
            vectors = self.vectors()
            vectors[field] = value
            with self.assertRaises(ValueError):
                oracle.corpus(vectors)

    def test_transport_keeps_spaces_control_characters_and_empty_values_inside_base64(self):
        pairs = [('name\twith\nseparator', ''), ('1', '  ^1   <2  ')]
        lines = oracle.request_text(pairs).splitlines()
        self.assertEqual(len(lines), 2)
        for index, (line, expected) in enumerate(zip(lines, pairs)):
            number, actual, requirement = line.split('\t')
            self.assertEqual(number, str(index))
            self.assertEqual(tuple(base64.b64decode(v).decode() for v in (actual, requirement)), expected)

    def test_java_results_preserve_original_order_and_record_upstream_parse_errors(self):
        pairs = [('1', '^1'), ('1', '>2'), ('1', '>=1.x')]
        rows = oracle.parse_output('0\tmatches\n1\tdoes_not_match\n2\terror\n', pairs)
        self.assertEqual([r['upstream_result'] for r in rows], ['matches', 'does_not_match', 'error'])
        self.assertEqual([(r['actual'], r['requirement']) for r in rows], pairs)

    def test_missing_extra_reordered_or_unrecognized_java_results_fail(self):
        pairs = [('1', '^1'), ('1', '>2')]
        for text in ['0\tmatches\n', '0\tmatches\n1\terror\n2\terror\n', '1\tmatches\n0\terror\n', '0\tunknown\n1\terror\n', '0\tmatches\textra\n1\terror\n']:
            with self.subTest(text=text), self.assertRaises(ValueError):
                oracle.parse_output(text, pairs)

    def test_allowlisted_sources_are_copied_unchanged_including_legacy_same_named_files(self):
        raw, manifest = self.archive()
        with tempfile.TemporaryDirectory() as temporary, patch.object(oracle, 'ARCHIVE_SHA256', manifest['archive_sha256']):
            target = Path(temporary)
            copied = oracle.copy_sources(raw, target, manifest)
            self.assertEqual(len(copied), 20)
            self.assertEqual(len(list(target.rglob('SemanticVersionImpl.java'))), 2)
            for file in copied:
                self.assertEqual(hashlib.sha256(file.read_bytes()).hexdigest(), manifest['sources'][file.relative_to(target).as_posix()])

    def test_wrong_archive_hash_is_rejected_before_copying_any_source(self):
        raw, manifest = self.archive()
        with tempfile.TemporaryDirectory() as temporary:
            target = Path(temporary)
            with self.assertRaises(ValueError):
                oracle.copy_sources(raw, target, manifest)
            self.assertEqual(list(target.iterdir()), [])

    def test_unsafe_duplicate_linked_oversized_or_changed_sources_are_rejected(self):
        for issue in ['path', 'duplicate', 'link', 'oversize', 'source_hash']:
            raw, manifest = self.archive(issue)
            with self.subTest(issue=issue), tempfile.TemporaryDirectory() as temporary, patch.object(oracle, 'ARCHIVE_SHA256', manifest['archive_sha256']):
                with self.assertRaises(ValueError):
                    oracle.copy_sources(raw, Path(temporary), manifest)

    def test_unpinned_manifest_is_rejected(self):
        raw, original = self.archive()
        for field, value in [('commit', 'f'*40), ('loader', '0.20.1'), ('schema', 2), ('sources', {})]:
            manifest = copy.deepcopy(original)
            manifest[field] = value
            with self.subTest(field=field), tempfile.TemporaryDirectory() as temporary, patch.object(oracle, 'ARCHIVE_SHA256', original['archive_sha256']):
                with self.assertRaises(ValueError):
                    oracle.copy_sources(raw, Path(temporary), manifest)

    def test_existing_evidence_is_never_overwritten_and_does_not_download_or_compile(self):
        with tempfile.TemporaryDirectory() as temporary:
            target = Path(temporary)/'evidence.json'
            target.write_text('retain')
            with patch.object(oracle, 'download', side_effect=AssertionError('no download')), patch.object(oracle.subprocess, 'run', side_effect=AssertionError('no compile')):
                with self.assertRaises(ValueError):
                    oracle.run(target)
            self.assertEqual(target.read_text(), 'retain')

    def test_compiler_failure_leaves_no_passing_evidence(self):
        with tempfile.TemporaryDirectory() as temporary:
            target = Path(temporary)/'evidence.json'
            with patch.object(oracle, 'download', return_value=b''), patch.object(oracle, 'copy_sources', return_value=[]), patch.object(oracle.subprocess, 'run', side_effect=subprocess.CalledProcessError(1, 'javac')):
                with self.assertRaises(subprocess.CalledProcessError):
                    oracle.run(target)
            self.assertFalse(target.exists())

    def test_upstream_disagreement_with_a_definite_fixed_vector_never_publishes_success(self):
        pairs = oracle.corpus(self.vectors())
        result = subprocess.CompletedProcess([], 0, stdout=''.join(f'{i}\tmatches\n' for i in range(len(pairs))))
        with tempfile.TemporaryDirectory() as temporary:
            target = Path(temporary)/'evidence.json'
            with patch.object(oracle, 'download', return_value=b''), patch.object(oracle, 'copy_sources', return_value=[]), patch.object(oracle.subprocess, 'run', return_value=result):
                with self.assertRaisesRegex(ValueError, 'disagrees'):
                    oracle.run(target)
            self.assertFalse(target.exists())
