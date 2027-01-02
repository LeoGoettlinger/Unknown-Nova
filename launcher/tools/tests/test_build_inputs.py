"""Read-only lock fingerprints and failing phase checkpoints, not production acceptance."""
import importlib.util
import io
import json
from contextlib import redirect_stdout
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[3]
SPEC=importlib.util.spec_from_file_location('build_inputs',ROOT/'launcher/tools/check-build-inputs.py')
CHECK=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(CHECK)
class BuildInputTests(unittest.TestCase):
    def run_fixture(self,status='',working=b'lock\n',committed=b'lock\n'):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)
            for name in CHECK.LOCKS:
                path=root/name;path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(working)
            (root/'private.txt').write_text('DO NOT REPORT CONTENT')
            output=io.StringIO()
            with patch.object(CHECK.subprocess,'check_output',side_effect=[status,*[committed for _ in CHECK.LOCKS]]) as command,redirect_stdout(output):
                result=CHECK.inspect('npm-ci',root)
            commands=[call.args[0] for call in command.call_args_list]
            self.assertEqual(commands[0],['git','status','--porcelain','--untracked-files=no'])
            self.assertTrue(all(c[:3]==['git','cat-file','blob'] for c in commands[1:]))
            for name in CHECK.LOCKS:self.assertEqual((root/name).read_bytes(),working)
            self.assertNotIn('DO NOT REPORT CONTENT',output.getvalue())
            return result,output.getvalue()
    def test_clean_phase_is_notice_and_not_runtime_acceptance(self):
        result,out=self.run_fixture()
        self.assertTrue(result);self.assertTrue(out.startswith('::notice::NOVA_BUILD_INPUTS='))
        data=json.loads(out.split('NOVA_BUILD_INPUTS=',1)[1]);self.assertEqual(data['phase'],'npm-ci')
        self.assertTrue(all(v['byte_equal'] for v in data['locks'].values()))
    def test_dirty_phase_fails_and_reports_status_without_reset_or_content(self):
        result,out=self.run_fixture(' M launcher/ui/yarn.lock\n',b'changed\n')
        self.assertFalse(result);self.assertTrue(out.startswith('::error::'))
        self.assertIn('launcher/ui/yarn.lock',out);self.assertNotIn('changed\\n',out)
    def test_line_endings_are_diagnostic_not_a_gate_exception(self):
        result,out=self.run_fixture(' M launcher/ui/yarn.lock\n',b'lock\r\n')
        self.assertFalse(result)
        data=json.loads(out.split('NOVA_BUILD_INPUTS=',1)[1])
        for v in data['locks'].values():
            self.assertFalse(v['byte_equal'])
            self.assertNotEqual(v['head']['sha256'],v['working']['sha256'])
            self.assertEqual(v['head']['lf_normalized_sha256'],v['working']['lf_normalized_sha256'])
    def test_workflow_command_in_status_is_escaped(self):
        result,out=self.run_fixture(' M percent%file\n::error::untrusted\n')
        self.assertFalse(result);self.assertIn('percent%25file',out)
        self.assertEqual(out.count('\n'),1)
    def test_unknown_phase_and_missing_lock_fail_closed(self):
        with self.assertRaises(ValueError):CHECK.inspect('arbitrary')
        with tempfile.TemporaryDirectory() as d,patch.object(CHECK.subprocess,'check_output',return_value=''):
            with self.assertRaisesRegex(ValueError,'regular tracked lock'):CHECK.inspect('checkout',Path(d))

    def test_legacy_export_archived_byte_exact_outside_active_frontend(self):
        import hashlib
        evidence=json.loads((ROOT/'migration/LAUNCHER-NPM-CI-LOCK-WRITER.json').read_text())
        for name,record in evidence['archived_inputs'].items():
            data=(ROOT/name).read_bytes()
            self.assertEqual(len(data),record['bytes'])
            self.assertEqual(hashlib.sha256(data).hexdigest(),record['sha256'])
        self.assertFalse((ROOT/'launcher/ui/yarn.lock').exists())
        self.assertFalse((ROOT/'launcher/ui/bunfig.toml').exists())
        self.assertIn('launcher/packaging/legacy-locks/** -text',(ROOT/'.gitattributes').read_text())
        self.assertTrue((ROOT/'launcher/ui/bun.lock').is_file())
        self.assertTrue((ROOT/'launcher/ui/package-lock.json').is_file())

    def test_all_literal_workflow_checkpoints_are_reviewed_including_candidate_runtime(self):
        import re
        phases=set()
        for path in (ROOT/'.github/workflows').glob('*.yml'):
            phases.update(re.findall(r'check-build-inputs\.py --phase ([a-z-]+)',path.read_text()))
        self.assertIn('candidate-production-runtime',phases)
        self.assertLessEqual(phases,set(CHECK.PHASES))
