import contextlib
import importlib.util
import io
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch


def load(name, file):
    spec = importlib.util.spec_from_file_location(name, Path(__file__).resolve().parents[1]/file)
    module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
    return module


package = load('package_smoke', 'package-smoke.py')
ci = load('ci_run', 'ci-run.py')


class PackageSafetyChecks(unittest.TestCase):
    def test_refuses_existing_and_non_runner_directories_without_mutation(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d).resolve(); existing = root/'existing'; existing.mkdir()
            marker = existing/'keep'; marker.write_text('keep')
            with patch.dict(os.environ, RUNNER_TEMP=str(root)):
                self.assertEqual(package.disposable(root/'new'), root/'new')
                for invalid in [existing, root, root/'nested'/'new', root.parent/'outside']:
                    with self.assertRaises(ValueError): package.disposable(invalid)
                with patch.object(package, 'command', side_effect=AssertionError('must not execute')):
                    with self.assertRaises(ValueError): package.run(Path(sys.executable), root/'install', existing)
                    with self.assertRaises(ValueError): package.run(Path(sys.executable), root/'same', root/'same')
            self.assertEqual(marker.read_text(), 'keep')
            self.assertEqual(list(root.iterdir()), [existing])

    def test_symlink_outside_runner_is_not_accepted(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d).resolve(); link = root/'link'
            try: link.symlink_to(root.parent, target_is_directory=True)
            except OSError: self.skipTest('OS denies symlink creation')
            with patch.dict(os.environ, RUNNER_TEMP=str(root)):
                with self.assertRaises(ValueError): package.disposable(link/'new')


class CommandDiagnosticsChecks(unittest.TestCase):
    def test_preserves_failure_status_and_emits_annotation(self):
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            code = ci.run([sys.executable, '-c', "print('failure 100%'); raise SystemExit(7)"])
        self.assertEqual(code, 7)
        self.assertIn('::error::failure 100%25%0A', out.getvalue())

    def test_success_never_emits_failure_annotation(self):
        out = io.StringIO()
        with contextlib.redirect_stdout(out): code = ci.run([sys.executable, '-c', "print('ok')"])
        self.assertEqual(code, 0)
        self.assertNotIn('::error::', out.getvalue())
