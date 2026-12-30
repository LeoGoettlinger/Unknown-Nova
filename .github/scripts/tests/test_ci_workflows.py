"""Current migration workflow graph; no assertion here is a native/game result."""
from pathlib import Path
import re
import unittest
import yaml
ROOT=Path(__file__).resolve().parents[3]

def workflow(name):
    return yaml.load((ROOT/'.github/workflows'/name).read_text(),Loader=yaml.BaseLoader)
def needs(job):
    value=job.get('needs',[])
    return [value] if isinstance(value,str) else value

class WorkflowContracts(unittest.TestCase):
    def test_graph_and_outputs_have_only_direct_existing_dependencies(self):
        for filename in ['build.yml','launcher.yml']:
            jobs=workflow(filename)['jobs']
            for name,job in jobs.items():
                for dep in needs(job):self.assertIn(dep,jobs,(filename,name))
                for dep,output in re.findall(r'needs\.([\w-]+)\.outputs\.([\w-]+)',str(job)):
                    self.assertIn(dep,needs(job));self.assertIn(output,jobs[dep]['outputs'])

    def test_mod_build_is_actual_spectre_baseline_not_three_relabelled_targets(self):
        jobs=workflow('build.yml')['jobs']
        job=jobs['spectre-baseline']
        self.assertIn("needs.impact.outputs.mod == 'true'",job['if'])
        commands='\n'.join(s.get('run','') for s in job['steps'])
        self.assertIn('build-target.py --target 26.2',commands)
        self.assertIn(':Spectre-26.2:atlasChecks',commands)
        self.assertNotIn(':fabric:',commands)
        self.assertNotIn('continue-on-error',str(job))
        self.assertNotIn('26.4.1',commands)
        self.assertIn('26.3 and 26.4.1 remain unaccepted experimental source ports',str(jobs['source']))

    def test_native_and_ui_paths_have_separate_affected_gates(self):
        jobs=workflow('launcher.yml')['jobs']
        self.assertIn("needs.impact.outputs.ui == 'true'",jobs['ui']['if'])
        self.assertIn("needs.impact.outputs.native == 'true'",jobs['native']['if'])
        self.assertEqual(len(jobs['native']['strategy']['matrix']['os']),3)
        commands='\n'.join(s.get('run','') for s in jobs['native']['steps'])
        self.assertIn('cargo test --workspace --locked',commands)
        self.assertIn('npm run build',commands)  # Tauri embeds real frontendDist.
        self.assertNotIn('native-smoke.py',commands)  # Old custom-UI driver is not fresh acceptance.

    def test_manual_runs_keep_full_selection_and_only_read_permissions(self):
        for filename in ['build.yml','launcher.yml']:
            w=workflow(filename)
            self.assertIn('workflow_dispatch',w['on'])
            self.assertEqual(w['on']['workflow_call']['inputs']['full']['default'],'true')
            self.assertEqual(w['permissions'],{'contents':'read'})
            scope=next(s for s in w['jobs']['impact']['steps'] if s.get('id')=='scope')
            self.assertEqual(scope['env']['NOVA_CI_FULL'],'${{ inputs.full }}')

    def test_source_policy_checks_run_only_when_selected_and_old_contracts_are_not_claimed(self):
        job=workflow('build.yml')['jobs']['source']
        self.assertIn("needs.impact.outputs.source == 'true'",job['if'])
        self.assertIn('migration/tests',str(job))
        policy=next(s for s in job['steps'] if 'Affected CI policy' in s.get('name',''))
        self.assertEqual(policy['if'],"needs.impact.outputs.policy == 'true'")
        self.assertNotIn('CoreContracts',str(workflow('build.yml')))

    def test_experimental_port_jobs_compile_real_targets_and_never_turn_failures_green(self):
        w=workflow('source-ports.yml')
        job=w['jobs']['compile-candidate']
        self.assertEqual(job['strategy']['matrix']['target'],['26.3','26.4.1'])
        self.assertEqual(job['strategy']['fail-fast'],'false')
        self.assertNotIn('continue-on-error',str(job))
        self.assertIn('--experimental',str(job))
        self.assertIn('run-build-check.py',str(job))
        self.assertIn('!unknown-nova/**/*.md',w['on']['push']['paths'])
        self.assertNotIn('migration/**',w['on']['push']['paths'])
        artifacts=next(s for s in job['steps'] if s.get('uses','').startswith('actions/upload-artifact'))
        self.assertEqual(artifacts['with']['path'],'port-check.log')
        self.assertIn('NOT-A-RELEASE',artifacts['with']['name'])
