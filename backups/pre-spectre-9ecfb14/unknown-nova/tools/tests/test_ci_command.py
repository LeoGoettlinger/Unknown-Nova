import contextlib
import importlib.util
import io
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec=importlib.util.spec_from_file_location('ci_command',Path(__file__).resolve().parents[1]/'ci-command.py')
ci=importlib.util.module_from_spec(spec);spec.loader.exec_module(ci)


class BoundedBuildDiagnostics(unittest.TestCase):
    def test_partial_log_tail_and_annotation_control_characters(self):
        with tempfile.TemporaryDirectory() as tmp:
            path=Path(tmp)/'partial.log'
            path.write_bytes(b'ignored-prefix'+b'x'*30000+'größe\n::error::untrusted % text\n'.encode())
            output=io.StringIO()
            with patch.object(ci,'LOG',path),contextlib.redirect_stdout(output):ci.report(True)
            result=output.getvalue()
            self.assertTrue(result.startswith('::error::'))
            self.assertNotIn('ignored-prefix',result)
            self.assertIn('%0A::error::untrusted %25 text',result)
            self.assertIn('::stop-commands::nova-build-output',result)
            self.assertTrue(result.rstrip().endswith('::nova-build-output::'))
            self.assertLess(len(result),50000)

    def test_success_is_a_notice_not_a_false_failure(self):
        with tempfile.TemporaryDirectory() as tmp:
            path=Path(tmp)/'build.log';path.write_text('PASS fixed contract\n')
            output=io.StringIO()
            with patch.object(ci,'LOG',path),contextlib.redirect_stdout(output):ci.report(False)
            self.assertTrue(output.getvalue().startswith('::notice::PASS fixed contract%0A'))
            self.assertNotIn('::error::',output.getvalue())
