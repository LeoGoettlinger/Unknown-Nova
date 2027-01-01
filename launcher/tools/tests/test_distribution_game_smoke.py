"""Filesystem/source fixtures only, never actual game evidence."""
import copy
import importlib.util
import json
import io
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile
from test_release import write_client
FILE=Path(__file__).resolve().parents[1]/'distribution-game-smoke.py'
spec=importlib.util.spec_from_file_location('distribution_game',FILE);probe=importlib.util.module_from_spec(spec);spec.loader.exec_module(probe)
class DistributionGameChecks(unittest.TestCase):
    def inputs(self,base,target):
        bundle=base/'input';bundle.mkdir();jar=base/'companion.jar'
        with zipfile.ZipFile(bundle/'unknown-nova.jar','w') as z:write_client(z,target)
        for name in probe.NAMES-{'unknown-nova.jar'}:(bundle/name).write_bytes(b'fixture metadata, not a real game artifact')
        files=[{'name':n,'sha256':probe.digest(bundle/n),'size':(bundle/n).stat().st_size,'url':'fixture'} for n in sorted(probe.NAMES)]
        manifest={'minecraft':target,'fabric_loader':probe.TARGETS[target],'version':'0.2.0-test','sequence':7,'files':files,'java_packages':[{'os':'linux','arch':'x64','sha256':'a'*64}]}
        probe.write_json(bundle/'unknown-nova-release.json',manifest)
        with zipfile.ZipFile(jar,'w') as z:
            nested=[]
            for name in ['fabric-client-gametest-api-v1','fabric-gametest-api-v1']:
                buf=io.BytesIO()
                with zipfile.ZipFile(buf,'w') as dep:dep.writestr('fabric.mod.json',json.dumps({'id':name}))
                path='META-INF/jars/'+name+'.jar';nested.append({'file':path});z.writestr(path,buf.getvalue())
            z.writestr('fabric.mod.json',json.dumps({'id':'nova-launcher-probe','depends':{'minecraft':'='+target,'spectre':'*'},'entrypoints':{'fabric-client-gametest':['net.unknownnova.probe.LauncherDistributionProbe']},'custom':{'novaLauncherProbe':True},'jars':nested}))
            z.writestr('net/unknownnova/probe/LauncherDistributionProbe.class',b'fixture')
        return bundle,jar
    def evidence(self,root,target,phase):
        first=phase=='distribution-create';manifest=probe.load(root/('bundle/unknown-nova-release.json' if first else 'bundle-update/unknown-nova-release.json'))
        updated=probe.load(root/'bundle-update/unknown-nova-release.json');played={'manifest':manifest,'manifest_sha256':('b' if first else 'c')*64};pointer={'manifest':updated,'manifest_sha256':'c'*64}
        for desc in [played,pointer]:
            release=root/'releases'/desc['manifest_sha256'];release.mkdir(parents=True,exist_ok=True)
            for f in desc['manifest']['files']:(release/f['name']).write_bytes((root/'bundle'/f['name']).read_bytes())
        home=root/'minecraft-cache/runtimes/temurin_25_linux_x64'/('a'*64)/'jdk';(home/'bin').mkdir(parents=True,exist_ok=True);(home/'bin/java').write_bytes(b'fixture')
        proof={'world_pass':True,'spectre_gui_rendered':True,'checks':98320,'terrain':{'real_registry_bootstrap':True,'repeated_chunk_deterministic':True,'sample_live_ore_tags_unchanged':True,'non_air_blocks':30000,'ore_specifications':25},'phase':phase,'minecraft':target,'fabric_loader':probe.TARGETS[target],'client_sha256':probe.digest(root/'bundle/unknown-nova.jar'),'client_path':str(root/'releases'/played['manifest_sha256']/'unknown-nova.jar'),'manifest_sha256':played['manifest_sha256'],'java_major':25,'java_home':str(home)}
        if target=='26.3':
            proof['display_clock']={k:True for k in ['applicable','isolated_client_instances','overworld_only','enabled_override','disabled_passthrough','identity_preserved','synchronized_fields_unchanged','partial_tick_and_rate_unchanged']}
            proof['display_clock']['live_server_clock_tested']=False
            proof['terrain']['ore_targets']={'applicable':True,'original_vanilla_rule_tests':True,'all_world_heights':True,'target_rng_unchanged':True,'features':25,'comparisons':25*384*10,'height_changing_tuff_profiles':0,'height_predicate_nodes':60,'compressed_output_kinds':True,'full_generation_parity':False}
        game=root/'instances/default';probe.write_json(game/f'{phase}.json',proof)
        status={'installed':pointer,'account':{'name':'Nova_World','microsoft':False},'minecraft':target,'fabric_loader':probe.TARGETS[target],'data_path':str(root)}
        initial={'installed':None if first else played,'account':None if first else status['account']}
        value={'ipc':{'phase':phase,'launched':True,'initial':initial,'played':played,'status':status},'native_validation_error':None}
        probe.write_json(root/f'native-{phase}.json',value);probe.write_json(root/'installed.json',pointer)
        probe.write_json(root/'settings.json',{'offline_mode':True});probe.write_json(root/'profile-selection.json',{'schema':1,'profile':{'kind':'offline','name':'Nova_World'}})
        return value,proof
    def test_prepare_and_independent_evidence_validation_both_targets(self):
        for target in probe.TARGETS:
            with self.subTest(target=target),tempfile.TemporaryDirectory() as d:
                base=Path(d).resolve();bundle,jar=self.inputs(base,target);data=base/'data';root=probe.prepare(bundle,jar,data,target)
                self.assertEqual((root/'distribution-owned.txt').read_bytes(),probe.OWNER)
                self.assertEqual(probe.load(root/'bundle-update/unknown-nova-release.json')['sequence'],8)
                for phase in ['distribution-create','distribution-restart']:
                    self.evidence(root,target,phase);self.assertTrue(probe.validate(root,data,target,phase)['world_pass'])
                if target=='26.3':self.assertFalse((data/'installed.json').exists())
                with self.assertRaisesRegex(ValueError,'new disposable'):probe.prepare(bundle,jar,data,target)
    def test_companion_must_not_embed_the_production_client(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);bundle,jar=self.inputs(base,'26.3')
            with zipfile.ZipFile(jar,'a') as z:z.writestr('dev/unknownnova/fabric/NovaClient.class',b'not allowed')
            with self.assertRaisesRegex(ValueError,'embeds production'):probe.prepare(bundle,jar,base/'data','26.3')
            self.assertFalse((base/'data').exists())
    def test_wrong_bundle_or_companion_target_fails_before_creating_data(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);bundle,jar=self.inputs(base,'26.2')
            with self.assertRaisesRegex(ValueError,'Wrong bundle'):probe.prepare(bundle,jar,base/'data','26.3')
            self.assertFalse((base/'data').exists())
    def test_missing_native_or_jvm_or_managed_runtime_evidence_is_not_success(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d).resolve();bundle,jar=self.inputs(base,'26.3');data=base/'data';root=probe.prepare(bundle,jar,data,'26.3');value,proof=self.evidence(root,'26.3','distribution-create')
            for field,bad in [('world_pass',False),('client_sha256','0'*64),('java_major',21),('minecraft','26.2'),('manifest_sha256','0'*64),('java_home',str(base))]:
                changed={**proof,field:bad};probe.write_json(root/'instances/default/distribution-create.json',changed)
                with self.subTest(field=field),self.assertRaises(ValueError):probe.validate(root,data,'26.3','distribution-create')
            probe.write_json(root/'instances/default/distribution-create.json',proof)
            bad=copy.deepcopy(value);bad['native_validation_error']='not started';probe.write_json(root/'native-distribution-create.json',bad)
            with self.assertRaises(ValueError):probe.validate(root,data,'26.3','distribution-create')
    def test_shipped_client_rejects_companion_class_even_without_test_entrypoint(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);bundle,jar=self.inputs(base,'26.2')
            with zipfile.ZipFile(bundle/'unknown-nova.jar','a') as z:z.writestr('net/unknownnova/probe/LauncherDistributionProbe.class',b'not shippable')
            module=__import__('test_release').release.client_verifier()
            with self.assertRaisesRegex(ValueError,'Test/retired/removed classes'):module.verify(bundle/'unknown-nova.jar','26.2')

    def test_current_gui_and_real_terrain_evidence_cannot_be_omitted(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d).resolve();bundle,jar=self.inputs(base,'26.3');data=base/'data';root=probe.prepare(bundle,jar,data,'26.3');value,proof=self.evidence(root,'26.3','distribution-create')
            for key,bad in [('spectre_gui_rendered',False),('checks',0),('terrain',{})]:
                probe.write_json(root/'instances/default/distribution-create.json',{**proof,key:bad})
                with self.subTest(key=key),self.assertRaises(ValueError):probe.validate(root,data,'26.3','distribution-create')

    def test_current_companion_cannot_be_smuggled_inside_production(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);bundle,jar=self.inputs(base,'26.2')
            with zipfile.ZipFile(bundle/'unknown-nova.jar','a') as z:z.writestr('net/unknownnova/probe/LauncherDistributionProbe.class',b'not shippable')
            module=__import__('test_release').release.client_verifier()
            with self.assertRaisesRegex(ValueError,'Test/retired/removed classes'):module.verify(bundle/'unknown-nova.jar','26.2')

    def test_failed_native_process_surfaces_game_and_crash_details_without_acceptance(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d).resolve();bundle,jar=self.inputs(base,'26.2');data=base/'data'
            root=probe.prepare(bundle,jar,data,'26.2');binary=base/'binary';binary.write_bytes(b'not executed')
            game=root/'instances/default';(game/'logs').mkdir();(game/'logs/latest.log').write_text('client initialization before fatal exception')
            reports=game/'crash-reports';reports.mkdir();(reports/'crash-fixture.txt').write_text('caused by: actionable fixture failure')
            failed=probe.subprocess.CompletedProcess([],7,stdout='already-redacted native stdout',stderr='native fixture stderr')
            with patch.object(probe,'prepare',return_value=root),patch.object(probe.subprocess,'run',return_value=failed):
                with self.assertRaises(RuntimeError) as error:probe.run(binary,data,'26.2','create',bundle,jar)
            message=str(error.exception)
            for detail in ['exited 7','already-redacted native stdout','client initialization','actionable fixture failure']:
                self.assertIn(detail,message)
            self.assertFalse((root/'native-distribution-create.json').exists())
            self.assertTrue((root/'distribution-create.log').is_file())

    def test_native_timeout_surfaces_partial_output_and_remains_failure(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d).resolve();bundle,jar=self.inputs(base,'26.3');data=base/'data'
            root=probe.prepare(bundle,jar,data,'26.3');binary=base/'binary';binary.write_bytes(b'not executed')
            timeout=probe.subprocess.TimeoutExpired('fixture',1230,output=b'bounded partial stdout',stderr=b'partial stderr')
            with patch.object(probe,'prepare',return_value=root),patch.object(probe.subprocess,'run',side_effect=timeout):
                with self.assertRaises(RuntimeError) as error:probe.run(binary,data,'26.3','create',bundle,jar)
            self.assertIn('exceeded its time budget',str(error.exception))
            self.assertIn('bounded partial stdout',str(error.exception))
            self.assertIn('partial stderr',str(error.exception))
            self.assertFalse((root/'native-distribution-create.json').exists())

    def test_critical_error_context_survives_frame_log_flood_with_bounded_output(self):
        with tempfile.TemporaryDirectory() as d:
            log=Path(d)/'latest.log'
            log.write_text('[00:00:01] [Render thread/ERROR]: Failed to handle packet fixture\nCaused by: fixture root exception\n' + '[00:00:02] [Render thread/INFO]: World loading finished: null DisconnectedScreen\n'*12000)
            detail=probe.critical_game_log(log)
            self.assertIn('Failed to handle packet fixture',detail)
            self.assertIn('fixture root exception',detail)
            self.assertLess(len(detail),15000)
            alias=Path(d)/'alias.log';alias.symlink_to(log)
            self.assertEqual(probe.critical_game_log(alias),'')
            self.assertEqual(probe.critical_game_log(Path(d)/'absent.log'),'')

    def test_actual_disconnect_reason_is_retained_between_unrelated_errors(self):
        with tempfile.TemporaryDirectory() as d:
            log=Path(d)/'latest.log'
            lines=[f'[00:00:01] [Render thread/ERROR]: unrelated early {i}' for i in range(8)]
            lines+=['[00:00:02] [Render thread/ERROR]: NOVA_PROBE_DISCONNECT_REASON: fixture actual disconnect']
            lines += [f'[00:00:03] [Render thread/ERROR]: unrelated later {i}' for i in range(8)]
            log.write_text('\n'.join(lines))
            self.assertIn('NOVA_PROBE_DISCONNECT_REASON: fixture actual disconnect',probe.critical_game_log(log))

    def test_packet_report_context_is_bounded_and_does_not_follow_foreign_files(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);game=base/'game';reports=game/'debug/client';reports.mkdir(parents=True)
            report=reports/'packet-2026-12-05.txt';report.write_text('actual packet fixture cause\n'+'x'*20000)
            foreign=base/'foreign.txt';foreign.write_text('must not read external data')
            (reports/'packet-9999.txt').symlink_to(foreign)
            detail=probe.packet_report_diagnostics(game)
            self.assertIn('actual packet fixture cause',detail)
            self.assertIn('debug/client/packet-',detail)
            self.assertNotIn('must not read external data',detail)
            self.assertLess(len(detail),12200)
            report.unlink();self.assertEqual(probe.packet_report_diagnostics(game),'')
            self.assertEqual(probe.packet_report_diagnostics(base/'missing'),'')

    def test_26_3_clock_evidence_is_required_and_cannot_claim_server_acceptance(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d).resolve();bundle,jar=self.inputs(base,'26.3');data=base/'data'
            root=probe.prepare(bundle,jar,data,'26.3');_,proof=self.evidence(root,'26.3','distribution-create')
            good=proof['display_clock']
            bad_values=[None,{},[],dict(good,live_server_clock_tested=True)]
            bad_values += [dict(good,**{key:False}) for key in good if key!='live_server_clock_tested']
            for bad in bad_values:
                probe.write_json(root/'instances/default/distribution-create.json',dict(proof,display_clock=bad))
                with self.subTest(bad=bad),self.assertRaisesRegex(ValueError,'clock'):probe.validate(root,data,'26.3','distribution-create')

    def test_clock_companion_tests_only_disposable_instances_and_restores_module(self):
        text=(Path(__file__).resolve().parents[3]/'unknown-nova/launcher-probe/src/main/java/net/unknownnova/probe/LauncherDistributionProbe.java').read_text()
        for needle in ['managerClass.getConstructor().newInstance()', 'Holder.direct(holder.value())',
                       'getInstance.invoke(manager, holder) == overworld', 'ticks.getLong(overworld) == originalTicks',
                       'module.setEnabled(previouslyEnabled)', '"live_server_clock_tested", false',
                       'clockEvidence = displayClock(context, target)', 'evidence.put("display_clock", clockEvidence)']:
            self.assertIn(needle,text)
        self.assertIn('finally {\n                module.setEnabled(previouslyEnabled);',text)

    def test_original_ore_target_oracle_cannot_be_omitted_falsified_or_overclaimed(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d).resolve();bundle,jar=self.inputs(base,'26.3');data=base/'data'
            root=probe.prepare(bundle,jar,data,'26.3');_,proof=self.evidence(root,'26.3','distribution-create')
            good=proof['terrain']['ore_targets']
            bad_values=[None,{},[],dict(good,full_generation_parity=True),dict(good,features=24),dict(good,comparisons=1),dict(good,height_changing_tuff_profiles=-1),dict(good,height_changing_tuff_profiles=True)]
            bad_values += [dict(good,**{key:False}) for key in ['applicable','original_vanilla_rule_tests','all_world_heights','target_rng_unchanged','compressed_output_kinds']]
            bad_values += [dict(good,**{key:bad}) for key in ['features','comparisons','height_predicate_nodes'] for bad in [0,True,-1,'25']]
            for bad in bad_values:
                changed=copy.deepcopy(proof);changed['terrain']['ore_targets']=bad
                probe.write_json(root/'instances/default/distribution-create.json',changed)
                with self.subTest(bad=bad),self.assertRaises(ValueError):probe.validate(root,data,'26.3','distribution-create')

    def test_target_oracle_executes_original_rule_objects_and_checks_rng_and_all_heights(self):
        text=(Path(__file__).resolve().parents[3]/'unknown-nova/launcher-probe/src/main/java/net/unknownnova/probe/LauncherDistributionProbe.java').read_text()
        for needle in ['RuleTest.class.getMethod("test", BlockState.class, BlockPos.class, RandomSource.class)',
                       'test.invoke(rule, state, position, random)', 'SeedWorldgen.MIN_Y; y <= SeedWorldgen.MAX_Y',
                       'random.nextLong() == untouched.nextLong()', '"full_generation_parity", false',
                       '"ore_targets", targetEvidence']:
            self.assertIn(needle,text)
