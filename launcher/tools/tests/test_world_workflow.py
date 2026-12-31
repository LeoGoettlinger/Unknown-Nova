"""The old game workflows cannot be kept as evidence for a different client."""
import importlib.util
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
class ResetWorkflowContracts(unittest.TestCase):
    def test_current_spectre_targets_use_distinct_source_builds_not_retired_core(self):
        import json
        foundation=(ROOT/'.github/workflows/build.yml').read_text()
        ports=(ROOT/'.github/workflows/source-ports.yml').read_text()
        distribution=(ROOT/'.github/workflows/distribution-candidate.yml').read_text()
        self.assertIn('build-target.py --target 26.2',foundation)
        self.assertIn('python3 -m unittest discover -s launcher/tools/tests -v',foundation)
        self.assertIn("build-target.py --target '${{ matrix.target }}' --experimental",ports)
        self.assertIn("target: ['26.2', '26.3']",distribution)
        self.assertIn('python3 unknown-nova/tools/build-target.py --target "$TARGET" --experimental',distribution)
        targets=json.loads((ROOT/'unknown-nova/nova-targets.json').read_text())
        self.assertEqual(targets['foundation'],'Spectre 0.9.1')
        self.assertEqual(targets['targets']['26.2']['project'],'Spectre-26.2')
        self.assertEqual(targets['targets']['26.3']['project'],'Spectre-26.3')
        self.assertEqual(targets['targets']['26.3']['build_root'],'ports')
        self.assertFalse(targets['release_accepted'])
        spec=importlib.util.spec_from_file_location('workflow_impact',ROOT/'.github/scripts/ci_impact.py')
        impact=importlib.util.module_from_spec(spec);spec.loader.exec_module(impact)
        self.assertEqual(impact.select([],full=True),dict.fromkeys(impact.KEYS,True))
        self.assertEqual(impact.select(['unknown-nova/ports/namespace-migrations.json'])['mod'],True)
        for text in [foundation,ports,distribution]:
            for retired in ['run-core-contracts.py','verify-foundation.py','--source public','published-client-game-smoke']:
                self.assertNotIn(retired,text)
            self.assertIn('NOT-A-RELEASE',text)
            self.assertNotIn('contents: write',text)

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
