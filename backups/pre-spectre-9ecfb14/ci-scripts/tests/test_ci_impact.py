"""CI selection contracts; no game/native/account tests are involved."""
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

ROOT=Path(__file__).resolve().parents[3]
def module(path,name):
    spec=importlib.util.spec_from_file_location(name,ROOT/path);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
impact=module('.github/scripts/ci_impact.py','impact')
runner=module('unknown-nova/tools/run-core-contracts.py','core_runner')
class ImpactContracts(unittest.TestCase):
    def test_auto_tool_policies_select_combined_and_dual_game_consumers(self):
        for name in ['SprintRules.java','ToolRules.java','ToolTiming.java']:
            plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/'+name])
            self.assertEqual(plan['contracts'],['CombinedContracts']);self.assertTrue(plan['runtime_world']);self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_tool_inventory_consumers_recheck_shared_core_and_both_worlds(self):
        for path in ['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/ToolInventoryRules.java','unknown-nova/fabric/src/main/java/dev/unknownnova/fabric/ToolInventoryController.java','unknown-nova/fabric/src/main/java/dev/unknownnova/fabric/InventoryModules.java']:
            plan=impact.select([path]);self.assertEqual(plan['contracts'],['CombinedContracts','InventoryContracts']);self.assertTrue(plan['runtime_world']);self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_zoom_dynamics_selects_only_its_policy_and_transitive_game_consumers(self):
        for name in ['ZoomDynamics.java','ZoomTransition.java']:
            plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/'+name])
            self.assertEqual(plan['contracts'],['ViewContracts'])
            self.assertTrue(plan['runtime_world']);self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_ui_dependency_manifests_recheck_native_security_and_packaging_gates(self):
        for name in ['package.json','package-lock.json','yarn.lock']:
            plan=impact.select(['launcher/ui/'+name])
            self.assertTrue(plan['native']);self.assertFalse(plan['runtime']);self.assertFalse(plan['fabric'])

    def test_python_diagnostic_runner_preserves_real_failure_status_and_escapes_output(self):
        runner=ROOT/'.github/scripts/run_python_tests.py'
        import sys
        with tempfile.TemporaryDirectory() as temp:
            test=Path(temp)/'test_disposable.py'
            test.write_text('import unittest\nclass Disposable(unittest.TestCase):\n def test_case(self): self.fail("marker % ::warning::not-a-command")\n')
            result=subprocess.run([sys.executable,str(runner),temp],text=True,capture_output=True)
            self.assertEqual(result.returncode,1);self.assertIn('::error::Python tests:',result.stdout)
            self.assertIn('marker %25 ::warning::not-a-command',result.stdout)
            self.assertIn('FAILED',result.stderr)
            test.write_text('import unittest\nclass Disposable(unittest.TestCase):\n def test_case(self): self.assertTrue(True)\n')
            result=subprocess.run([sys.executable,str(runner),temp],text=True,capture_output=True)
            self.assertEqual(result.returncode,0);self.assertNotIn('::error::',result.stdout)
        plan=impact.select(['.github/scripts/run_python_tests.py'])
        self.assertTrue(plan['source']);self.assertTrue(plan['native']);self.assertFalse(plan['runtime'])

    def test_official_java_catalog_selects_same_consumers_as_the_release_builder(self):
        paths=['launcher/tools/build-release.py','launcher/tools/temurin_catalog.py']
        for path in paths:
            plan=impact.select([path])
            for flag in ['native','fabric','distribution','world']:self.assertTrue(plan[flag],(path,flag))
            self.assertFalse(plan['core']);self.assertFalse(plan['runtime'])
            self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_layout_workflow_selects_shared_placement_contracts_and_dual_target_consumers(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java'])
        self.assertEqual(plan['contracts'],['ViewContracts','MilestoneContracts','ProfileContracts'])
        self.assertTrue(plan['runtime_world'])
        self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_utility_preview_selects_view_contracts_and_both_game_consumers(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/UtilityHudPreview.java'])
        self.assertEqual(plan['contracts'],['ViewContracts'])
        self.assertTrue(plan['runtime_world'])
        self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_utility_hud_rules_select_combined_and_both_consumers(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/UtilityHudRules.java'])
        self.assertEqual(plan['contracts'],['CombinedContracts'])
        self.assertTrue(plan['runtime_world'])
        self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_session_exchange_selects_both_policy_owners_and_game_consumers(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/SessionExchange.java'])
        self.assertEqual(plan['contracts'],['SoundContracts','EnvironmentContracts'])
        self.assertTrue(plan['runtime_world'])

    def test_sound_history_view_selects_sound_policy_and_both_game_targets(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/SoundHistoryView.java'])
        self.assertEqual(plan['contracts'],['SoundContracts'])
        self.assertTrue(plan['runtime_world'])
        self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_respawn_history_view_selects_combined_and_both_targets(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/RespawnHistoryView.java'])
        self.assertEqual(plan['contracts'],['CombinedContracts'])
        self.assertTrue(plan['runtime_world'])
        self.assertEqual(plan['targets'],['26.2','26.3'])

    def test_respawn_history_uses_combined_contracts_and_consumers(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/RespawnHistory.java'])
        self.assertEqual(plan['contracts'],['CombinedContracts'])
        self.assertTrue(plan['runtime_world'])

    def selected(self,*paths,flags):
        plan=impact.select(paths)
        self.assertEqual({key for key in impact.FLAGS if plan[key]},set(flags),plan)
        return plan
    def test_alignment_dependency_is_shared_view_policy(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/HudAlignment.java'])
        self.assertEqual(plan['contracts'],['ViewContracts','MilestoneContracts','ProfileContracts'])
        self.assertTrue(plan['runtime_world'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_docs_do_not_retest_product(self):
        self.selected('README.md','Plan.md','unknown-nova/STATUS.md','launcher/README.md','provenance/README.md',flags=[])
    def test_ci_policy_edits_only_test_policy_not_the_product(self):
        self.selected('.github/workflows/build.yml','.github/workflows/launcher.yml','.github/scripts/ci_impact.py',flags=['policy'])
    def test_ui_does_not_restart_installer_java_minecraft_or_live_cdn_matrix(self):
        self.selected('launcher/ui/src/App.svelte','launcher/ui/tests/app.test.js',flags=['ui'])
    def test_target_availability_is_not_native_or_game_acceptance(self):
        self.selected('launcher/tools/check-targets.py',flags=['availability'])
    def test_environment_contract_and_direct_runtime_dependencies_not_launcher(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/LightSurvey.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['EnvironmentContracts'])
    def test_timer_changes_include_transitive_profile_and_milestone_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/timers/CountdownTimers.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(set(plan['contracts']),{'TimerContracts','MilestoneContracts','ProfileContracts'})
    def test_freecam_math_selects_combined_and_both_runtimes(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/FreecamMotion.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['CombinedContracts'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_survival_hud_rules_select_combined_and_dual_runtime(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/SurvivalHudRules.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['CombinedContracts'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_item_hud_rules_select_combined_and_dual_runtime(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/ItemHudRules.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['CombinedContracts'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_utility_sessions_select_combined_and_dual_target_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/UtilitySessions.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['CombinedContracts'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_waypoint_set_analysis_selects_view_and_dual_target_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointSetAnalysis.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['ViewContracts'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_waypoint_geometry_selects_view_and_dual_target_runtime_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointGeometry.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['ViewContracts'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_waypoint_derivations_select_view_and_dual_target_runtime_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointDerivations.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['ViewContracts'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_progress_style_selects_timer_profile_geometry_and_both_world_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/timers/ProgressStyle.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(set(plan['contracts']),{'TimerContracts','MilestoneContracts','ProfileContracts'})
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_progress_position_and_preview_only_do_not_restart_inventory_or_launcher_worlds(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/timers/ProgressMilestones.java',
                           'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric/ProgressScreen.java',
                           'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java',
                           flags=['source','core','fabric','runtime'])
        self.assertEqual(set(plan['contracts']),{'TimerContracts','MilestoneContracts','ProfileContracts'})
        self.assertFalse(plan['runtime_world'])
        mixed=impact.select(['unknown-nova/fabric/src/main/java/dev/unknownnova/fabric/ProgressScreen.java',
                             'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric/TimerHud.java'])
        self.assertTrue(mixed['runtime_world'])  # actual HUD layer/F1 callbacks are a world concern
    def test_core_lifecycle_changes_run_all_consumers_but_not_distribution(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/Setting.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],impact.CONTRACTS)
    def test_isolated_contract_edit_does_not_relaunch_game(self):
        plan=self.selected('unknown-nova/core/src/test/java/dev/unknownnova/core/SoundContracts.java',flags=['core'])
        self.assertEqual(plan['contracts'],['SoundContracts'])
    def test_target_specific_adapter_only_builds_and_runs_that_target(self):
        plan=self.selected('unknown-nova/fabric/src/mc26.3/java/dev/unknownnova/fabric/PlatformClocks.java',flags=['source','fabric','runtime','runtime_world'])
        self.assertEqual(plan['targets'],['26.3'])
        plan=impact.select(['unknown-nova/fabric/src/mc26.3/java/X.java','unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/SoundHistory.java'])
        self.assertEqual(plan['targets'],['26.2','26.3'])
    def test_companion_and_shared_world_tests_include_actual_native_world_dependency(self):
        self.selected('unknown-nova/fabric/src/launcherProbe/java/dev/unknownnova/fabric/LauncherDistributionProbe.java',flags=['fabric','world'])
        self.selected('unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java',flags=['source','fabric','runtime','runtime_world','world'])
    def test_installer_changes_include_actual_distribution_and_native_world_not_standalone_client_tests(self):
        self.selected('launcher/crates/nova-core/src/lib.rs',flags=['native','fabric','distribution','world'])
        self.selected('launcher/crates/launcher/src/nova.rs',flags=['native','fabric','world'])
    def test_artifact_boundary_and_gradle_dependencies_revalidate_their_consumers(self):
        self.selected('unknown-nova/tools/verify-foundation.py',flags=['source','fabric','distribution'])
        plan=self.selected('unknown-nova/fabric/build.gradle',flags=['source','core','fabric','runtime','runtime_world','distribution','world'])
        self.assertEqual(plan['contracts'],impact.CONTRACTS)
    def test_provenance_is_checked_but_prose_does_not_rebuild(self):
        self.selected('provenance/environment-features.json',flags=['source'])
    def test_retired_raven_archive_does_not_restart_unrelated_suites(self):
        self.selected('raven-bS-master.zip',flags=['source'])
    def test_amethyst_geometry_reuses_environment_contract_and_runtime_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/AmethystMarkers.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['EnvironmentContracts'])
    def test_sound_routes_only_select_sound_contract_and_runtime_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/SoundRoutes.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['SoundContracts'])
    def test_waypoint_exchange_is_a_bounded_view_dependency(self):
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointExchange.java'])
        self.assertEqual(plan['contracts'],['ViewContracts'])
        self.assertTrue(plan['runtime_world'])
    def test_waypoint_policies_reuse_view_contracts_without_new_settings(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointBook.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['ViewContracts'])
    def test_multi_hud_placement_runs_view_profile_and_real_render_consumers(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/HudPlacement.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['ViewContracts','MilestoneContracts','ProfileContracts'])
    def test_raven_display_policies_include_profiles_but_not_launcher(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/HudRules.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['ViewContracts','MilestoneContracts','ProfileContracts'])
    def test_passive_observation_rules_include_profile_consumer(self):
        plan=self.selected('unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/ObservationRules.java',flags=['source','core','fabric','runtime','runtime_world'])
        self.assertEqual(plan['contracts'],['ProfileContracts','EnvironmentContracts'])
        self.selected('launcher/tools/tests/test_release.py',flags=['source','distribution'])
        self.selected('unknown-nova/NOTICE_clients',flags=['source','fabric','distribution'])
    def test_unknown_paths_and_new_unmapped_feature_are_conservative(self):
        for path in ['tools/new-runtime.sh','README.sh','.github/workflows/unknown.yml']:
            plan=impact.select([path]);self.assertTrue(all(plan[key] for key in impact.FLAGS))
        plan=impact.select(['unknown-nova/core/src/main/java/dev/unknownnova/core/features/new/New.java'])
        self.assertEqual(plan['contracts'],impact.CONTRACTS)
    def test_manual_and_full_do_not_silently_skip(self):
        for event in ['workflow_dispatch','workflow_call','unknown']:
            self.assertIsNone(impact.changed_paths({},event))
        self.assertTrue(all(impact.select([],full=True)[key] for key in impact.FLAGS))
    def test_union_is_order_independent_and_never_drops_a_dependency(self):
        paths=['launcher/ui/src/App.svelte','unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/SoundHistory.java','launcher/tools/check-targets.py']
        self.assertEqual(impact.select(paths),impact.select(list(reversed(paths))+paths))
        for path in paths:
            single=impact.select([path]);union=impact.select(paths)
            for key in impact.FLAGS:
                if single[key]:self.assertTrue(union[key])
    def test_deleted_or_renamed_path_is_reported_with_old_path_and_no_shell(self):
        calls=[];base='a'*40;head='b'*40
        def run(args,**kw):calls.append(args);return b'unknown-nova/core/src/main/java/Setting.java\0README.md\0'
        paths=impact.changed_paths({'before':base,'after':head},'push',run)
        self.assertEqual(paths,['unknown-nova/core/src/main/java/Setting.java','README.md'])
        self.assertIn('--no-renames',calls[0]);self.assertEqual(calls[0][-1],'--')
        self.assertIsNone(impact.changed_paths({'before':'0'*40,'after':head},'push',run))
        self.assertIsNone(impact.changed_paths({'before':'bad;echo','after':head},'push',run))
    def test_pr_uses_merge_base(self):
        calls=[]
        def run(args,**kw):calls.append(args);return 'c'*40+'\n' if args[1]=='merge-base' else b'README.md\0'
        paths=impact.changed_paths({'pull_request':{'base':{'sha':'a'*40},'head':{'sha':'b'*40}}},'pull_request',run)
        self.assertEqual(paths,['README.md']);self.assertEqual(calls[1][-3],'c'*40)
    def test_actual_git_range_includes_deleted_dependency_and_filename_with_spaces(self):
        with tempfile.TemporaryDirectory() as d:
            def git(*args):return subprocess.check_output(['git','-C',d,*args])
            git('init','-q');git('config','user.email','test@example.invalid');git('config','user.name','CI selection fixture')
            p=Path(d)/'old file.java';p.write_text('unchanged');git('add','.');git('commit','-qm','first');base=git('rev-parse','HEAD').decode().strip()
            p.rename(Path(d)/'new file.java');git('add','-A');git('commit','-qm','second');head=git('rev-parse','HEAD').decode().strip()
            def run(args,**kw):return subprocess.check_output(['git','-C',d,*args[1:]],**kw)
            self.assertEqual(set(impact.changed_paths({'before':base,'after':head},'push',run)),{'old file.java','new file.java'})
    def test_output_booleans_and_json_are_machine_readable_and_unknown_range_falls_back(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);event=root/'event';out=root/'out';event.write_text('{"before":"bad"}')
            with patch.dict(os.environ,{'GITHUB_EVENT_PATH':str(event),'GITHUB_EVENT_NAME':'push','GITHUB_OUTPUT':str(out),'NOVA_CI_FULL':''},clear=True),patch('builtins.print'):
                impact.main()
            output=dict(line.split('=',1) for line in out.read_text().splitlines())
            self.assertEqual(output['fabric'],'true');self.assertEqual(json.loads(output['contracts']),impact.CONTRACTS)
    def test_core_command_selection_executes_once_and_rejects_task_injection(self):
        self.assertEqual(runner.command('["EnvironmentContracts"]')[-1],':core:environmentContractTest')
        self.assertEqual(runner.command(None)[-1],':core:check')
        self.assertEqual(runner.command(json.dumps(impact.CONTRACTS))[-1],':core:check')
        self.assertEqual(set(impact.CONTRACTS),set(runner.TASKS))
        for selection in ['[]','null','{}','["--scan"]','["CoreContracts","CoreContracts"]','[null]']:
            with self.subTest(selection=selection),self.assertRaises(ValueError):runner.command(selection)
