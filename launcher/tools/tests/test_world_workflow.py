"""The old game workflows cannot be kept as evidence for a different client."""
import importlib.util
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
class ResetWorkflowContracts(unittest.TestCase):
    def test_new_builds_are_independent_and_both_targets_remain_separate(self):
        text=(ROOT/'.github/workflows/build.yml').read_text()
        self.assertEqual(text.count('target: ${{ fromJSON(needs.impact.outputs.targets) }}'),4)
        spec=importlib.util.spec_from_file_location('workflow_impact',ROOT/'.github/scripts/ci_impact.py')
        impact=importlib.util.module_from_spec(spec);spec.loader.exec_module(impact)
        self.assertEqual(impact.select([],full=True)['targets'],['26.2','26.3'])
        spec=importlib.util.spec_from_file_location('workflow_core',ROOT/'unknown-nova/tools/run-core-contracts.py')
        core=importlib.util.module_from_spec(spec);spec.loader.exec_module(core)
        self.assertIn(':core:check',core.command(None))
        self.assertIn('python3 tools/run-core-contracts.py',text)
        self.assertIn('verify-foundation.py',text)
        self.assertNotIn('--source public',text)
        self.assertNotIn('published-client-game-smoke',text)
        self.assertIn('NOT-A-RELEASE',text)
    def test_all_publication_paths_fail_closed_without_write_permission(self):
        for name in ['client-release.yml','launcher-release.yml']:
            text=(ROOT/'.github/workflows'/name).read_text()
            self.assertIn('exit 1',text)
            self.assertNotIn('contents: write',text)
            self.assertNotIn('gh release',text)
            self.assertNotIn('push:',text)

    def test_beta_publication_is_explicit_full_acceptance_not_an_old_preview_bypass(self):
        text=(ROOT/'.github/workflows/preview-release.yml').read_text()
        self.assertEqual(text.count('full: true'),2)
        self.assertIn("if: needs.preflight.outputs.publish == 'true'",text)
        self.assertIn('default: false',text)
        self.assertIn("paths: ['.github/beta-release-request.json']",text)
        self.assertIn('launcher-packages',text)
        self.assertIn('client-packages',text)
