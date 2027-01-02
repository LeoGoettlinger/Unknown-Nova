"""Active Spectre migration selection contracts. Retired policy tests are in the verified backup."""
import importlib.util
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

ROOT=Path(__file__).resolve().parents[3]
spec=importlib.util.spec_from_file_location('impact',ROOT/'.github/scripts/ci_impact.py')
impact=importlib.util.module_from_spec(spec);spec.loader.exec_module(impact)


class ImpactContracts(unittest.TestCase):
    def test_only_affected_foundation_and_ui_are_selected(self):
        plan=impact.select(['unknown-nova/Spectre-26.2/src/main/java/net/spectre/client/gui/ImGuiScreen.java'])
        self.assertTrue(plan['mod']);self.assertTrue(plan['source']);self.assertFalse(plan['native'])
        plan=impact.select(['launcher/ui/src/lib/Window.svelte'])
        self.assertTrue(plan['ui']);self.assertTrue(plan['source']);self.assertFalse(plan['mod']);self.assertFalse(plan['native'])

    def test_native_and_dependency_changes_select_transitive_ui_not_old_mod_contracts(self):
        for path in ['launcher/crates/minecraft/src/version.rs','launcher/ui/package-lock.json','LiquidLauncher-main.zip']:
            plan=impact.select([path]);self.assertTrue(plan['native']);self.assertTrue(plan['ui']);self.assertFalse(plan['mod'])

    def test_distribution_boundary_changes_select_real_mod_and_transitive_launcher(self):
        for path in ['launcher/tools/verify-client.py', 'launcher/tools/build-release.py',
                     'launcher/tools/tests/test_verify_client.py', 'launcher/tools/tests/test_release.py']:
            plan=impact.select([path])
            self.assertTrue(plan['source']);self.assertTrue(plan['mod'])
            self.assertTrue(plan['native']);self.assertTrue(plan['ui'])

    def test_archives_backups_and_docs_do_not_claim_new_runtime_acceptance(self):
        self.assertTrue(impact.select(['Spectre-main.zip'])['mod'])
        for path in ['LiquidBounce-main.zip','meteor-client-master.zip','donut-client-main.zip','backups/pre-spectre-9ecfb14/unknown-nova/core/example.java']:
            plan=impact.select([path]);self.assertTrue(plan['source']);self.assertFalse(plan['mod']);self.assertFalse(plan['native'])
        self.assertFalse(any(impact.select(['Plan.md']).values()))
        self.assertFalse(any(impact.select(['unknown-nova/NOVA-MIGRATION.md']).values()))

    def test_manual_policy_and_unknown_executable_paths_fail_conservative(self):
        for plan in [impact.select([],full=True),impact.select(['.github/scripts/ci_impact.py']),impact.select(['new-build.sh'])]:
            self.assertTrue(all(plan.values()))
        self.assertFalse(any(impact.select([]).values()))

    def test_pr_uses_merge_base_and_renames_retain_both_paths(self):
        calls=[]
        def run(args,**kwargs):
            calls.append(args)
            return 'c'*40 if 'merge-base' in args else b'old.java\0new.java\0'
        event={'pull_request':{'base':{'sha':'a'*40},'head':{'sha':'b'*40}}}
        self.assertEqual(impact.changed_paths(event,'pull_request',run),['old.java','new.java'])
        self.assertIn('merge-base',calls[0]);self.assertIn('--no-renames',calls[1]);self.assertIn('c'*40,calls[1])

    def test_missing_or_injected_shas_never_reach_git(self):
        def run(*args,**kwargs):self.fail('unsafe git invocation')
        for before in ['',None,'0'*40,'a'*39,';'*40]:
            self.assertIsNone(impact.changed_paths({'before':before,'after':'b'*40},'push',run))
        self.assertIsNone(impact.changed_paths({},'workflow_dispatch',run))

    def test_failure_annotation_runner_preserves_failure_status(self):
        with tempfile.TemporaryDirectory() as temp:
            path=Path(temp)/'test_fixture.py';path.write_text('import unittest\nclass Fixture(unittest.TestCase):\n def test_failure(self): self.fail("literal % marker")\n')
            result=subprocess.run([sys.executable,str(ROOT/'.github/scripts/run_python_tests.py'),temp],capture_output=True,text=True)
            self.assertEqual(result.returncode,1);self.assertIn('literal %25 marker',result.stdout)
