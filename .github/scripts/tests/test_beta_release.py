"""Migration release lock. Former beta fixture contracts are retained in the verified backup."""
import importlib.util
from pathlib import Path
import subprocess
import sys
import unittest
from unittest.mock import patch

ROOT=Path(__file__).resolve().parents[3]
spec=importlib.util.spec_from_file_location('beta',ROOT/'.github/scripts/beta_release.py')
beta=importlib.util.module_from_spec(spec);spec.loader.exec_module(beta)

class MigrationPublicationContracts(unittest.TestCase):
    def test_every_legacy_release_command_is_locked_before_catalog_or_build_actions(self):
        for command in ['preflight','platform','source-check','arm-package','client','assemble','publish']:
            with self.subTest(command=command), patch.object(sys,'argv',['beta_release.py',command]), patch.object(beta,'config',side_effect=AssertionError('must not read old release config')), patch.object(beta,'commit',side_effect=AssertionError('must not stage/inspect release')):
                with self.assertRaisesRegex(ValueError,'Spectre migration'):
                    beta.main()

    def test_cli_lock_is_nonzero_and_diagnostic_without_network(self):
        result=subprocess.run([sys.executable,str(ROOT/'.github/scripts/beta_release.py'),'preflight'],capture_output=True,text=True)
        self.assertEqual(result.returncode,1)
        self.assertIn('Spectre migration',result.stdout)
        self.assertNotIn('BETA_PUBLISHED',result.stdout)
