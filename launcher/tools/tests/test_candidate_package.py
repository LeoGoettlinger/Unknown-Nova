"""Synthetic format/version and fail-closed candidate checks; never execute or publish a launcher."""
import importlib.util
import json
from pathlib import Path
import shutil
import struct
import tempfile
import unittest
from unittest.mock import patch

ROOT=Path(__file__).resolve().parents[3]
SPEC=importlib.util.spec_from_file_location('candidate',ROOT/'launcher/tools/check-candidate-package.py')
CANDIDATE=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(CANDIDATE)

class CandidatePackageTests(unittest.TestCase):
    def test_only_reviewed_native_architectures(self):
        elf=bytearray(64);elf[:6]=b'\x7fELF\x02\x01';struct.pack_into('<H',elf,18,62)
        pe=bytearray(160);pe[:2]=b'MZ';struct.pack_into('<I',pe,60,96);pe[96:100]=b'PE\0\0';struct.pack_into('<H',pe,100,0x8664)
        macho=struct.pack('<II',0xfeedfacf,0x0100000c)
        for target,data in [('linux-x86_64',elf),('windows-x86_64',pe),('macos-aarch64',macho)]:
            CANDIDATE.architecture(data,target)
            for other in CANDIDATE.TARGETS-{target}:
                with self.assertRaises(ValueError):CANDIDATE.architecture(data,other)

    def test_truncated_random_and_out_of_bounds_headers_are_rejected(self):
        for target in CANDIDATE.TARGETS:
            for data in [b'',b'fake installer',b'MZ'+bytes(62)]:
                with self.assertRaises(ValueError):CANDIDATE.architecture(data,target)
        pe=bytearray(64);pe[:2]=b'MZ';struct.pack_into('<I',pe,60,0xffffffff)
        with self.assertRaises(ValueError):CANDIDATE.architecture(pe,'windows-x86_64')
        with self.assertRaises(ValueError):CANDIDATE.architecture(bytes(64),'unreviewed')

    def fixture(self,root):
        for name in ['migration/LAUNCHER-RELEASE-REQUEST.json','launcher/Cargo.toml','launcher/Cargo.lock','launcher/ui/package.json','launcher/ui/package-lock.json','launcher/crates/launcher/tauri.conf.json']:
            target=root/name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(ROOT/name,target)

    def test_versions_agree_in_actual_candidate_inputs(self):
        self.assertEqual(CANDIDATE.versions(),'0.3.0-beta.2')

    def test_disagreement_or_false_publication_readiness_fails(self):
        for name,field,value in [('launcher/ui/package.json','version','0.2.0-beta.1'),('migration/LAUNCHER-RELEASE-REQUEST.json','publish_ready',True),('migration/LAUNCHER-RELEASE-REQUEST.json','candidate_only_until_accepted',False)]:
            with tempfile.TemporaryDirectory() as temporary:
                root=Path(temporary);self.fixture(root)
                path=root/name;data=json.loads(path.read_text());data[field]=value;path.write_text(json.dumps(data))
                with self.assertRaises(ValueError):CANDIDATE.versions(root)

    def test_tracked_build_mutation_is_rejected_and_path_reported_without_a_report_file(self):
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary);binary=root/'candidate';report=root/'report.json'
            elf=bytearray(64);elf[:6]=b'\x7fELF\x02\x01';struct.pack_into('<H',elf,18,62)
            binary.write_bytes(elf)
            with patch.object(CANDIDATE,'versions',return_value='0.3.0-beta.1'),patch.object(CANDIDATE.subprocess,'check_output',side_effect=['a'*40,' M launcher/fixture%file.toml\n']),patch('builtins.print') as output:
                with self.assertRaisesRegex(ValueError,r'candidate rejected; no reset.*launcher/fixture%file.toml'):
                    CANDIDATE.check(binary,'linux-x86_64',report)
                output.assert_called_once_with('::error::Build modified tracked inputs (candidate rejected; no reset):  M launcher/fixture%25file.toml; ',flush=True)
            self.assertFalse(report.exists())
            self.assertEqual(binary.read_bytes(),elf)
