"""Parsed workflow dependency/output checks, not acceptance of their skipped product jobs."""
from pathlib import Path
import re
import unittest
import yaml
ROOT=Path(__file__).resolve().parents[3]

def workflow(name):
    # BaseLoader preserves the GitHub Actions key 'on' (YAML 1.1 treats it as a boolean).
    return yaml.load((ROOT/'.github/workflows'/name).read_text(),Loader=yaml.BaseLoader)
def needs(job):
    value=job.get('needs',[])
    return [value] if isinstance(value,str) else value
class WorkflowContracts(unittest.TestCase):
    def test_launcher_descriptor_failure_retains_bounded_diagnostics_and_exit_status(self):
        job=workflow('build.yml')['jobs']['launcher-world']
        step=next(s for s in job['steps'] if s.get('name','').startswith('Prepare unpublished descriptor'))
        command=step['run']
        for token in ['if python3 launcher/tools/build-release.py', 'code=$?', 'exit "$code"', '[-12000:]', 'range(0,len(text),3000)', "replace('%','%25')", '::error::Unpublished descriptor preparation failed:']:
            self.assertIn(token,command)
        self.assertNotIn('continue-on-error',step)
        artifact=next(s for s in job['steps'] if s.get('uses','').startswith('actions/upload-artifact'))
        self.assertIn('nova-descriptor.log',artifact['with']['path'])

    def test_api_matrix_covers_exact_target_versions_with_fail_closed_game_gates(self):
        jobs=workflow('build.yml')['jobs']
        job=jobs['api-compatibility']
        self.assertEqual(job['strategy']['fail-fast'],'false')
        self.assertEqual(job['strategy']['matrix']['api'],[
            '0.164.0+26.3','0.165.0+26.3','0.165.2+26.3','0.166.0+26.3',
            '0.166.2+26.3','0.167.0+26.3','0.168.0+26.3','0.169.0+26.3','0.169.4+26.3'])
        for token in ["needs.fabric.result == 'success'",'needs.impact.outputs.runtime',"'26.3'"]:
            self.assertIn(token,job['if'])
        steps=[s for s in job['steps'] if ':fabric:runClient' in s.get('run','')]
        self.assertEqual(len(steps),2)
        for step,marker in zip(steps,['FOUNDATION','WORLD']):
            command=step['run']
            for token in ['set -o pipefail','-PnovaTarget=26.3','-PnovaFabricApi=${{ matrix.api }}',
                          f"grep -q 'UNKNOWN_NOVA_{marker}_SMOKE_PASS:",
                          f"if grep -q 'UNKNOWN_NOVA_{marker}_SMOKE_FAIL:", 'exit 1']:
                self.assertIn(token,command)
            self.assertNotIn('continue-on-error',step)
        self.assertNotIn('if',steps[0])
        self.assertEqual(steps[1]['if'],"needs.impact.outputs.runtime_world == 'true'")
        artifact=next(s for s in job['steps'] if s.get('uses','').startswith('actions/upload-artifact'))
        self.assertEqual(artifact['if'],'always()')
        self.assertIn('${{ matrix.api }}',artifact['with']['name'])

    def test_all_dependencies_exist_and_need_outputs_are_declared_and_direct(self):
        for filename in ['build.yml','launcher.yml']:
            jobs=workflow(filename)['jobs']
            for name,job in jobs.items():
                for dep in needs(job):self.assertIn(dep,jobs,(filename,name,dep))
                # A job may only reference outputs of jobs it explicitly needs.
                for dep,output in re.findall(r'needs\.([\w-]+)\.outputs\.([\w-]+)',str(job)):
                    self.assertIn(dep,needs(job),(filename,name,dep))
                    self.assertIn(output,jobs[dep]['outputs'],(filename,name,dep,output))
    def test_fabric_and_core_allow_intentionally_skipped_prerequisites_but_block_failed_ones(self):
        jobs=workflow('build.yml')['jobs']
        for name in ['core','fabric']:
            condition=jobs[name]['if']
            for token in ['always()','!cancelled()',"'failure'","'cancelled'",'needs.impact.outputs.']:
                self.assertIn(token,condition)
        self.assertIn('source-checks',needs(jobs['core']))
        self.assertIn('core',needs(jobs['fabric']))
    def test_runtime_consumers_do_not_inherit_skip_from_unaffected_transitive_core(self):
        jobs=workflow('build.yml')['jobs']
        for name in ['runtime-smoke','distribution-smoke','launcher-world']:
            condition=jobs[name]['if']
            for token in ['always()','!cancelled()',"needs.impact.result == 'success'","needs.fabric.result == 'success'"]:
                self.assertIn(token,condition,(name,token))
            self.assertNotIn('needs.core',condition)  # core is deliberately skipped for adapter/test-only edits
    def test_expensive_jobs_use_distinct_impact_flags_and_exact_matrix(self):
        jobs=workflow('build.yml')['jobs']
        for name,flag in [('source-checks','source'),('core','core'),('fabric','fabric'),('runtime-smoke','runtime'),('distribution-smoke','distribution'),('launcher-world','world')]:
            self.assertIn(f'needs.impact.outputs.{flag}',jobs[name]['if'])
        for name in ['fabric','runtime-smoke','distribution-smoke','launcher-world']:
            self.assertEqual(jobs[name]['strategy']['matrix']['target'],'${{ fromJSON(needs.impact.outputs.targets) }}')
        for name in ['runtime-smoke','distribution-smoke','launcher-world']:
            self.assertIn('fabric',needs(jobs[name]))
    def test_no_world_ui_scope_keeps_bootstrap_but_skips_integrated_gameplay_suite(self):
        jobs=workflow('build.yml')['jobs']
        world=next(step for step in jobs['runtime-smoke']['steps'] if step.get('name','').startswith('Disposable integrated singleplayer inventory roundtrip'))
        self.assertEqual(world['if'],"needs.impact.outputs.runtime_world == 'true'")
        startup=next(step for step in jobs['runtime-smoke']['steps'] if step.get('name','').startswith('Real Minecraft startup'))
        self.assertNotIn('if',startup)
    def test_full_release_callers_and_manual_dispatch_remain_available(self):
        w=workflow('build.yml');self.assertIn('workflow_dispatch',w['on'])
        self.assertEqual(w['on']['workflow_call']['inputs']['full']['default'],'true')
        scope=next(s for s in w['jobs']['impact']['steps'] if s.get('id')=='scope')
        self.assertEqual(scope['env']['NOVA_CI_FULL'],'${{ inputs.full }}')
        self.assertEqual(w['permissions'],{'contents':'read'})
    def test_frontend_only_job_has_no_native_install_or_live_cdn_steps(self):
        jobs=workflow('launcher.yml')['jobs']
        self.assertIn("needs.impact.outputs.ui == 'true'",jobs['ui']['if'])
        self.assertIn("needs.impact.outputs.native != 'true'",jobs['ui']['if'])
        self.assertIn("needs.impact.outputs.native == 'true'",jobs['launcher']['if'])
        self.assertIn("needs.impact.outputs.availability == 'true'",jobs['target-feasibility']['if'])
        commands='\n'.join(s.get('run','') for s in jobs['ui']['steps'])
        for token in ['npm test','npm run build']:self.assertIn(token,commands)
        for token in ['cargo','native-smoke','package-smoke','modrinth-smoke']:self.assertNotIn(token,commands)
    def test_removed_duplicate_java_execution_and_runner_tasks_still_exist(self):
        jobs=workflow('build.yml')['jobs'];steps=jobs['core']['steps']
        commands='\n'.join(s.get('run','') for s in steps)
        self.assertEqual(commands.count('run-core-contracts.py'),1)
        self.assertNotIn('java -ea',commands);self.assertNotIn('javac --release',commands)
        core=(ROOT/'unknown-nova/core/build.gradle').read_text()
        import importlib.util
        spec=importlib.util.spec_from_file_location('contracts',ROOT/'unknown-nova/tools/run-core-contracts.py');runner=importlib.util.module_from_spec(spec);spec.loader.exec_module(runner)
        for name,task in runner.TASKS.items():
            self.assertIn(f"tasks.register('{task}', JavaExec)",core)
            self.assertIn(f"mainClass = 'dev.unknownnova.core.{name}'",core)
            self.assertIn('check.dependsOn '+task,core)
    def test_checkout_reads_real_base_and_policy_selftest_has_isolated_python(self):
        for name in ['build.yml','launcher.yml']:
            steps=workflow(name)['jobs']['impact']['steps']
            self.assertEqual(steps[0]['with']['fetch-depth'],'0')
        steps=workflow('build.yml')['jobs']['impact']['steps']
        self.assertTrue(any(s.get('uses')=='actions/setup-python@v5' for s in steps))
        self.assertTrue(any('unittest discover -s .github/scripts/tests' in s.get('run','') for s in steps))
