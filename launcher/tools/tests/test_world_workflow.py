"""The old game workflows cannot be kept as evidence for a different client."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
class ResetWorkflowContracts(unittest.TestCase):
    def test_new_builds_are_independent_and_both_targets_remain_separate(self):
        text=(ROOT/'.github/workflows/build.yml').read_text()
        self.assertIn("target: ['26.2', '26.3']",text)
        self.assertIn(':core:check',text)
        self.assertIn('verify-foundation.py',text)
        self.assertNotIn('--source public',text)
        self.assertNotIn('published-client-game-smoke',text)
        self.assertIn('NOT-A-RELEASE',text)
    def test_all_publication_paths_fail_closed_without_write_permission(self):
        for name in ['client-release.yml','preview-release.yml','launcher-release.yml']:
            text=(ROOT/'.github/workflows'/name).read_text()
            self.assertIn('exit 1',text)
            self.assertNotIn('contents: write',text)
            self.assertNotIn('gh release',text)
            self.assertNotIn('push:',text)
