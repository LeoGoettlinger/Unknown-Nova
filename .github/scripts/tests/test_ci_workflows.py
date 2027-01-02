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

    def test_distribution_boundary_runs_against_actual_jars_and_fixtures(self):
        for event in ['push', 'pull_request']:
            self.assertIn('launcher/tools/**', workflow('build.yml')['on'][event]['paths'])
            self.assertIn('launcher/tools/verify-client.py', workflow('source-ports.yml')['on'][event]['paths'])
        baseline=str(workflow('build.yml')['jobs']['spectre-baseline'])
        port=str(workflow('source-ports.yml')['jobs']['compile-candidate'])
        self.assertIn('verify-client.py --target 26.2 --client-dir unknown-nova/Spectre-26.2/build/libs',baseline)
        self.assertIn('verify-client.py --target',port)
        self.assertIn('/build/libs',port)
        for job in [workflow('build.yml')['jobs']['source'], workflow('launcher-candidate.yml')['jobs']['ui']]:
            self.assertIn('test_release.py',str(job));self.assertIn('test_verify_client.py',str(job))
        self.assertNotIn('continue-on-error',baseline+port)

    def test_native_software_context_uses_documented_sdl3_egl_without_waiving_real_game(self):
        job=workflow('distribution-candidate.yml')['jobs']['native-world']
        self.assertEqual(job['env']['SDL_VIDEO_FORCE_EGL'],'1')
        self.assertEqual(job['env']['LIBGL_ALWAYS_SOFTWARE'],'1')
        commands='\n'.join(s.get('run','') for s in job['steps'])
        for required in ['libegl1','libegl-mesa0','libglx-mesa0','--phase create','--phase restart']:
            self.assertIn(required,commands)
        for forbidden in ['continue-on-error','SDL_VIDEO_X11_FORCE_EGL','--headless','|| true']:
            self.assertNotIn(forbidden,str(job))

    def test_experimental_port_jobs_compile_real_targets_and_never_turn_failures_green(self):
        w=workflow('source-ports.yml')
        job=w['jobs']['compile-candidate']
        self.assertIn('inputs.include_deferred_target', job['strategy']['matrix']['target'])
        self.assertEqual(w['on']['workflow_dispatch']['inputs']['include_deferred_target']['default'], 'false')
        self.assertEqual(job['strategy']['fail-fast'],'false')
        self.assertNotIn('continue-on-error',str(job))
        self.assertIn('--experimental',str(job))
        self.assertIn('run-build-check.py',str(job))
        self.assertIn('!unknown-nova/**/*.md',w['on']['push']['paths'])
        self.assertNotIn('migration/**',w['on']['push']['paths'])
        artifacts=next(s for s in job['steps'] if s.get('uses','').startswith('actions/upload-artifact'))
        self.assertEqual(artifacts['with']['path'],'port-check.log')
        self.assertIn('NOT-A-RELEASE',artifacts['with']['name'])

class ScopedBetaWorkflowContracts(unittest.TestCase):
    def test_scoped_beta_publication_needs_fresh_native_source_and_build_jobs(self):
        w=workflow('mod-beta-26.2.yml');jobs=w['jobs']
        self.assertEqual(set(needs(jobs['publish-testing-prerelease'])),{'source-policy','native-vault','build-candidate'})
        self.assertEqual(jobs['native-vault']['uses'],'./.github/workflows/credential-vault.yml')
        self.assertIn('workflow_call',workflow('credential-vault.yml')['on'])
        self.assertEqual(w['permissions'],{'contents':'read'})
        self.assertEqual(jobs['publish-testing-prerelease']['permissions'],{'contents':'write'})
        self.assertNotIn('continue-on-error',str(w))
        self.assertNotIn('always()',str(jobs['publish-testing-prerelease']))
        self.assertIn('refs/heads/arena/3456389a-unknown-nova',jobs['publish-testing-prerelease']['if'])

    def test_scoped_beta_uses_exact_source_build_not_old_beta_assets_or_launcher(self):
        w=workflow('mod-beta-26.2.yml');jobs=w['jobs']
        commands=str(jobs['build-candidate'])
        for check in ['beta-26.2.init.gradle',':Spectre-26.2:build',':Spectre-26.2:atlasChecks',':Spectre-26.2:protectedCredentialChecks','mod_beta_26_2.py stage']:
            self.assertIn(check,commands)
        self.assertNotIn('beta_release.py',str(w))
        self.assertNotIn('tauri',str(w))
        self.assertNotIn('--experimental',str(w))
        self.assertIn('mod_beta_26_2.py publish',str(jobs['publish-testing-prerelease']))

    def test_current_testing_release_retains_all_gates_and_selects_only_new_request(self):
        w=workflow('mod-beta-26.2-current.yml');jobs=w['jobs']
        self.assertEqual(w['env']['NOVA_MOD_BETA_REQUEST'],'migration/BETA-26.2-0.9.2.json')
        self.assertEqual(w['on']['push']['paths'],['migration/BETA-26.2-0.9.2.json'])
        self.assertEqual(set(needs(jobs['publish-testing-prerelease'])),{'source-policy','native-vault','build-candidate'})
        self.assertEqual(jobs['native-vault']['uses'],'./.github/workflows/credential-vault.yml')
        self.assertNotIn('continue-on-error',str(w))
        self.assertNotIn('always()',str(jobs['publish-testing-prerelease']))
        self.assertIn('mod_beta_26_2.py stage',str(jobs['build-candidate']))
        self.assertEqual(jobs['publish-testing-prerelease']['permissions'],{'contents':'write'})

class CurrentLauncherCandidateContracts(unittest.TestCase):
    def test_current_candidates_are_production_read_only_and_never_publish_or_sign(self):
        w=workflow('launcher-candidate.yml')
        self.assertEqual(w['permissions'],{'contents':'read'})
        self.assertEqual(w['on']['push']['paths'],['migration/LAUNCHER-RELEASE-REQUEST.json'])
        self.assertEqual(needs(w['jobs']['packages']),['ui'])
        commands=str(w['jobs'])
        for required in ['cargo test --workspace --locked','check-candidate-package.py','stage-preview.py','--no-sign','createUpdaterArtifacts','NOT-A-RELEASE']:
            self.assertIn(required,commands)
        for forbidden in ['contents: write','gh release','secrets.','continue-on-error']:
            self.assertNotIn(forbidden,commands)
        self.assertNotIn('--debug',commands)

    def test_candidate_platforms_use_explicit_native_targets_and_old_release_locks_remain(self):
        w=workflow('launcher-candidate.yml')
        platforms=w['jobs']['packages']['strategy']['matrix']['include']
        self.assertEqual({p['target'] for p in platforms},{'linux-x86_64','windows-x86_64','macos-aarch64'})
        self.assertTrue(all(p['build_target'] for p in platforms))
        self.assertIn('Publication blocked',workflow('launcher-release.yml')['name'])
        self.assertIn('Block unaccepted Spectre migration packaging',str(workflow('windows-signing.yml')))

    def test_tauri_uses_the_installed_npm_graph_without_bypassing_versions_or_mutation_gate(self):
        workflow_text=(ROOT/'.github/workflows/launcher-candidate.yml').read_text()
        self.assertIn('npm_version="$(npm --version)"',workflow_text)
        self.assertIn('export npm_config_user_agent="npm/$npm_version"',workflow_text)
        self.assertNotIn('--ignore-version-mismatches',workflow_text)
        self.assertNotIn('git checkout',workflow_text)
        self.assertNotIn('git reset',workflow_text)
        self.assertIn('check-candidate-package.py',workflow_text)
        self.assertIn('cargo test --workspace --locked',workflow_text)

    def test_mutation_checkpoints_isolate_install_frontend_native_and_packaging(self):
        text=(ROOT/'.github/workflows/launcher-candidate.yml').read_text()
        for phase in ['checkout','npm-ci','frontend','native','production','installer-payloads','failure-observation']:
            self.assertIn('check-build-inputs.py --phase '+phase,text)
        install=text.index('check-build-inputs.py --phase npm-ci')
        self.assertLess(install,text.index('cargo test --workspace --locked'))
        self.assertIn('if: failure()',text)
        self.assertNotIn('continue-on-error',text)

    def test_payload_identity_is_mandatory_before_artifact_upload(self):
        w=workflow('launcher-candidate.yml');steps=w['jobs']['packages']['steps']
        validation=next(i for i,s in enumerate(steps) if 'verify-installer-payloads.py' in s.get('run',''))
        upload=next(i for i,s in enumerate(steps) if s.get('uses','').startswith('actions/upload-artifact'))
        self.assertLess(validation,upload)
        self.assertNotIn('if',steps[upload])
        for required in ['CANDIDATE-INFO.json','INSTALLER-PAYLOADS.json','--bundle', '--binary',
                         '--candidate-report','check-build-inputs.py --phase installer-payloads']:
            self.assertIn(required,steps[validation]['run'])
        self.assertIn('squashfs-tools',str(steps))
        for required in ['PATCHELF=/usr/bin/patchelf', 'NO_STRIP=1']:
            self.assertIn(required,str(steps))
        self.assertIn('test_installer_payloads.py',str(w['jobs']['ui']))
        for forbidden in ['continue-on-error', 'gh release', 'secrets.', '--noverify']:
            self.assertNotIn(forbidden,str(steps))

    def test_fresh_runner_must_download_all_platforms_and_rehash_before_report_upload(self):
        w=workflow('launcher-candidate.yml');job=w['jobs']['download-integrity']
        self.assertEqual(needs(job), ['packages'])
        self.assertNotIn('if',job)
        steps=job['steps']
        download=next(i for i,s in enumerate(steps) if s.get('uses','').startswith('actions/download-artifact'))
        self.assertEqual(steps[download]['with']['pattern'],'launcher-current-*-UNSIGNED-NOT-A-RELEASE')
        self.assertEqual(steps[download]['with']['merge-multiple'],'false')
        verify=next(i for i,s in enumerate(steps) if 'verify-candidate-download.py' in s.get('run',''))
        upload=next(i for i,s in enumerate(steps) if s.get('uses','').startswith('actions/upload-artifact'))
        self.assertLess(download,verify);self.assertLess(verify,upload)
        for required in ['--source "$GITHUB_SHA"', '--version "$version"', 'REMOTE-INTEGRITY.json']:
            self.assertIn(required,steps[verify]['run'])
        self.assertIn('test_candidate_download.py',str(w['jobs']['ui']))
        for forbidden in ['continue-on-error', 'gh release', 'secrets.', 'always()']:
            self.assertNotIn(forbidden,str(job))

    def test_production_install_roundtrip_uses_fresh_matching_hosts_after_all_download_checks(self):
        w=workflow('launcher-candidate.yml');job=w['jobs']['install-roundtrip']
        self.assertEqual(needs(job), ['download-integrity'])
        self.assertNotIn('if',job)
        self.assertEqual(job['strategy']['fail-fast'],'false')
        self.assertEqual([row['target'] for row in job['strategy']['matrix']['include']],
                         ['linux-x86_64','windows-x86_64','macos-aarch64'])
        text=str(job)
        for token in ['production-install-smoke.py', 'REMOTE-INTEGRITY.json', '--phase production-install',
                      'launcher-current-download-integrity-NOT-A-RELEASE', 'squashfs-tools', 'INSTALL-ROUNDTRIP']:
            self.assertIn(token,text)
        self.assertIn('test_production_install.py',str(w['jobs']['ui']))
        for forbidden in ['continue-on-error','always()', 'package-smoke.py', 'NOVA_NATIVE_SMOKE_DIR',
                          '--debug','--noverify','spctl','xattr','DisableRealtimeMonitoring','gh release','secrets.']:
            self.assertNotIn(forbidden,text)
        upload=next(s for s in job['steps'] if s.get('uses','').startswith('actions/upload-artifact'))
        self.assertNotIn('if',upload)

class CurrentDistributionCandidateContracts(unittest.TestCase):
    def test_fresh_two_target_builds_and_real_core_probe_are_read_only_and_scoped(self):
        w=workflow('distribution-candidate.yml')
        self.assertEqual(w['permissions'],{'contents':'read'})
        job=w['jobs']['distribution']
        self.assertEqual(job['strategy']['matrix']['target'],['26.2','26.3'])
        self.assertEqual(job['strategy']['fail-fast'],'false')
        self.assertIn('refs/heads/arena/3456389a-unknown-nova',job['if'])
        text=str(job)
        for required in ['build-target.py --target', '--experimental', 'verify-client.py', 'build-release.py',
                         'cargo test --locked -p unknown-nova-core', '--example distribution_smoke',
                         'GITHUB_RUN_NUMBER', 'candidate-context.json', 'NOT-A-RELEASE']:
            self.assertIn(required,text)
        for forbidden in ['gh release', 'contents: write', 'secrets.', 'continue-on-error', '--release',
                          'actions/download-artifact', 'git reset']:
            self.assertNotIn(forbidden,text)
        build=next(i for i,s in enumerate(job['steps']) if 'Fresh full exact-target' in s.get('name',''))
        assembly=next(i for i,s in enumerate(job['steps']) if 'Assemble current schema2' in s.get('name',''))
        probe=next(i for i,s in enumerate(job['steps']) if 'Actual core install' in s.get('name',''))
        self.assertLess(build,assembly);self.assertLess(assembly,probe)
        uploads=[s for s in job['steps'] if s.get('uses','').startswith('actions/upload-artifact')]
        self.assertEqual(len(uploads),2)
        self.assertNotIn('if',uploads[0])  # Successful candidates only, never always() after a failed gate.
        self.assertEqual(uploads[1]['if'],'failure()')

    def test_candidate_evidence_does_not_promote_core_probe_to_game_or_signature_acceptance(self):
        text=(ROOT/'.github/workflows/distribution-candidate.yml').read_text()
        for token in ["'actual_game_launch': False", "'native_ui': False", "'real_accounts_proxies_vault': False",
                      "'trusted_signatures': False", "'smart_app_control': False", "'published': False",
                      'probe-process restart only', 'NOT a Minecraft or Tauri restart']:
            self.assertIn(token,text)
        self.assertNotIn('RELEASE-GATES.json',text)

class CurrentSpectreNativeWorldContracts(unittest.TestCase):
    def test_real_current_companion_and_two_native_processes_are_required(self):
        w=workflow('distribution-candidate.yml');job=w['jobs']['native-world']
        self.assertEqual(needs(job),['distribution'])
        self.assertEqual(job['strategy']['matrix']['target'],['26.2','26.3'])
        commands=str(job)
        for required in ['actions/download-artifact@v4','github.sha','npm test','cargo build --locked',
                         'distribution-game-smoke.py','--phase create','--phase restart','xvfb-run','dbus-run-session']:
            self.assertIn(required,commands)
        for forbidden in ['continue-on-error','secrets.','disable-sandbox','--no-sandbox','gh release','contents: write']:
            self.assertNotIn(forbidden,commands)
        bundle=str(w['jobs']['distribution'])
        self.assertIn('launcherProbeJar',bundle)
        self.assertIn('launcher-probe/*',bundle)
        probe=(ROOT/'unknown-nova/launcher-probe/src/main/java/net/unknownnova/probe/LauncherDistributionProbe.java').read_text()
        for token in ['getModContainer("spectre")','SpectreClientMod.class','worldBuilder().create()',
                      'ImGuiManager.getInstance().frameCount()', 'SeedWorldgen.create(', 'generateTerrain(-1, 0)',
                      'sample_live_ore_tags_unchanged','StandardOpenOption.CREATE_NEW']:
            self.assertIn(token,probe)
        self.assertNotIn('NovaClient',probe)
        self.assertNotIn('updateStaticRegistryTags',probe)

    def test_confirmed_munich_new_year_request_is_exact_but_not_falsely_scheduled(self):
        import json
        from datetime import datetime, timezone
        from zoneinfo import ZoneInfo
        request=json.loads((ROOT/'migration/RELEASE-1.0-REQUEST.json').read_text())
        local=datetime.fromisoformat(request['requested_release_local'])
        utc=datetime.fromisoformat(request['requested_release_utc'].replace('Z','+00:00'))
        self.assertEqual(local,utc)
        self.assertEqual(utc.astimezone(ZoneInfo(request['release_timezone'])).isoformat(),local.isoformat())
        self.assertEqual(local.strftime('%Y-%m-%d %H:%M:%S'),'2027-01-01 00:00:00')
        self.assertEqual(utc.strftime('%Y-%m-%d %H:%M:%S'),'2026-12-31 23:00:00')
        self.assertEqual(request['requested_version'],'1.0.0')
        self.assertFalse(request['publish_ready']);self.assertFalse(request['release_created'])
        self.assertFalse(request['timing']['scheduler_configured'])
        self.assertFalse(request['timing']['exact_second_guaranteed'])
