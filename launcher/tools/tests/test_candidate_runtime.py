"""Synthetic candidate-runtime contracts only; never execute apt, a launcher or a desktop."""
import copy
import importlib.util
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import Mock, patch
import test_candidate_download as CD

SPEC = importlib.util.spec_from_file_location('candidate_runtime', Path(__file__).resolve().parents[1]/'candidate-runtime-smoke.py')
TOOL = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(TOOL)


class CandidateRuntimeTests(unittest.TestCase):
    def fixture(self, root):
        helper=CD.CandidateDownloadTests();download,transport=helper.fixture(root);self.addCleanup(helper.doCleanups)
        with patch('builtins.print'): CD.TOOL.verify(download,CD.SOURCE,CD.VERSION,transport)
        return download,transport

    def checked(self,download,transport,report):
        with patch.dict(os.environ,{'GITHUB_SHA':CD.SOURCE}),patch.object(TOOL.INSTALL.PAYLOAD.CANDIDATE,'versions',return_value=CD.VERSION),patch('builtins.print'):
            return TOOL.candidate_input(download,transport,report)

    def test_same_run_all_platform_rehash_and_independent_report_bind_the_selected_deb(self):
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder);download,transport=self.fixture(root)
            context,package=self.checked(download,transport,root/'REHASH.json')
            self.assertEqual(context['source_commit'],CD.SOURCE)
            self.assertEqual(context['version'],CD.VERSION)
            self.assertEqual(context['package']['format'],'deb')
            self.assertEqual(TOOL.INSTALL.PAYLOAD.digest_file(package),context['package']['sha256'])
            self.assertEqual(TOOL.INSTALL.PAYLOAD.digest_file(transport),context['transport_sha256'])
            self.assertEqual(json.loads((root/'REHASH.json').read_text()),json.loads(transport.read_text()))

    def test_transport_source_payload_file_inventory_and_symlink_drift_fail_closed(self):
        for mode in ['transport','source','bytes','extra','symlink']:
            with self.subTest(mode=mode),tempfile.TemporaryDirectory() as folder:
                root=Path(folder);download,transport=self.fixture(root)
                if mode=='transport':
                    data=json.loads(transport.read_text());data['signing_accepted']=True;transport.write_text(json.dumps(data))
                elif mode=='source':
                    path=next(download.rglob('INSTALLER-PAYLOADS.json'));data=json.loads(path.read_text());data['source_commit']='b'*40;path.write_text(json.dumps(data))
                elif mode=='bytes':next(download.rglob('*.deb')).write_bytes(b'changed')
                elif mode=='extra':(download/'foreign-platform').mkdir()
                else:
                    linked=root/'linked';linked.symlink_to(download,target_is_directory=True);download=linked
                with self.assertRaises(ValueError):self.checked(download,transport,root/'REHASH.json')

    def ui(self):
        payload={'size':123,'sha256':'a'*64};phases=[]
        for index,(target,phase) in enumerate([('26.2','create'),('26.2','restart'),('26.3','create'),('26.3','restart')]):
            spec=TOOL.RUNTIME.TARGETS[target]
            phases.append({'target':target,'phase':phase,'pid':100+index,'exit_code':0,'installed_binary':payload,
                           'offline_profile':spec['name'],'memory_mb':spec['saved'],'production_gui_input':True,
                           'native_profile_settings_persisted':True,'world_fixtures_preserved':True,
                           'empty_state_retry_blocked_launch_verified':True,'screenshots':[]})
        return {'network_namespace_isolated':True,'unprivileged_uid':1001,'phases':phases},{'payload':payload}

    def test_candidate_proof_requires_four_actual_empty_state_and_normal_restart_phases(self):
        ui,expected=self.ui();self.assertEqual(len(TOOL.verified_ui(ui,expected)),4)
        for key in ['production_gui_input','native_profile_settings_persisted','world_fixtures_preserved','empty_state_retry_blocked_launch_verified']:
            changed=copy.deepcopy(ui);changed['phases'][0][key]=False
            with self.subTest(key=key),self.assertRaises(ValueError):TOOL.verified_ui(changed,expected)
        for mutate in [lambda u:u['phases'].pop(),lambda u:u['phases'][1].update(pid=100),lambda u:u['phases'][1].update(exit_code=1),
                       lambda u:u['phases'][1].update(memory_mb=9999),lambda u:u['phases'][2].update(offline_profile='wrong'),
                       lambda u:u['phases'][0].update(installed_binary={'size':123,'sha256':'b'*64}),
                       lambda u:u.update(network_namespace_isolated=False),lambda u:u.update(unprivileged_uid=0)]:
            changed=copy.deepcopy(ui);mutate(changed)
            with self.assertRaises(ValueError):TOOL.verified_ui(changed,expected)

    def rows(self,extra=''):
        text='No client available Offline play requires a client already installed Try again Launch Unknown Nova '+extra
        return [{'text':word,'row':('1','1','1'),'x':10+i*3,'y':40} for i,word in enumerate(text.split())]

    def test_empty_ui_requires_explanation_no_loading_no_launch_dialog_and_real_action_labels(self):
        TOOL.RUNTIME.verify_empty_rows(self.rows())
        for extra in ['Loading...','undefined','Welcome to Unknown Nova']:
            with self.assertRaises(ValueError):TOOL.RUNTIME.verify_empty_rows(self.rows(extra))
        with self.assertRaises(ValueError):TOOL.RUNTIME.verify_empty_rows([])
        with self.assertRaises(ValueError):TOOL.RUNTIME.verify_empty_rows([r for r in self.rows() if r['text']!='Offline'])

    def test_empty_runtime_check_clicks_retry_and_launch_then_requires_the_settled_empty_state(self):
        ui=Mock();ui.wait.return_value=self.rows()
        with patch.object(TOOL.RUNTIME.time,'sleep'):TOOL.RUNTIME.check_empty_state(ui)
        self.assertEqual([c.args[1] for c in ui.click_label.call_args_list],['Try again','Launch Unknown Nova'])
        self.assertEqual([c.args[1] for c in ui.wait.call_args_list],['empty-visible','empty-after-retry','empty-after-blocked-launch'])
        ui.reset_mock();ui.wait.return_value=self.rows('Loading')
        with patch.object(TOOL.RUNTIME.time,'sleep'),self.assertRaises(ValueError):TOOL.RUNTIME.check_empty_state(ui)
        ui.click_label.assert_not_called()

    def test_candidate_raster_pass_keeps_original_and_thresholds_the_same_image_not_text(self):
        import subprocess
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder);process=Mock();process.poll.return_value=None
            ui=TOOL.RUNTIME.Desktop(process,root,contrast=True);ui.window='123'
            def cmd(args,**kwargs):
                output=b'1000 670' if args[0]=='identify' else b''
                return subprocess.CompletedProcess(args,0,stdout=output,stderr=b'')
            with patch.object(TOOL.RUNTIME,'command',side_effect=cmd) as command,patch.object(TOOL.RUNTIME,'words',return_value=[]):
                ui.capture('fixture')
            converts=[list(c.args[0]) for c in command.call_args_list if c.args[0][0]=='convert']
            self.assertEqual(len(converts),3)
            self.assertEqual(converts[0][1],root/'fixture.png');self.assertEqual(converts[1][1],root/'fixture.png')
            self.assertIn('-threshold',converts[1]);self.assertIn('60%',converts[1]);self.assertNotIn('-annotate',converts[1])
            self.assertEqual(converts[2][1],root/'fixture.png');self.assertIn('270x70+50+545',converts[2]);self.assertNotIn('-annotate',converts[2])

    def test_full_32_checkpoint_candidate_proof_fits_existing_eight_notice_budget(self):
        import io
        from contextlib import redirect_stdout
        ui,_=self.ui()
        for phase in ui['phases']:
            names=['main-visible','empty-visible','empty-after-retry','empty-after-blocked-launch','settings-open','before-close']
            names+=['login-visible','profile-entered','memory-edited'] if phase['phase']=='create' else ['restored-memory']
            phase['screenshots']=[{'checkpoint':name,'file':name+'.png','labels':['No client available','Try again','Launch Unknown Nova'],'sha256':'a'*64} for name in names]
        report={'schema':1,'scope':TOOL.SCOPE,'source_commit':'a'*40,'version':'0.3.0-beta.2','run_id':12345678901,'installed_binary':{'size':20855712,'sha256':'b'*64},'package_sha256':'c'*64,'transport_sha256':'d'*64,**ui,'ocr_modes':['original','grayscale-threshold60-inverted','lower-left-normalized-threshold60-crop']}
        self.assertEqual(sum(len(p['screenshots']) for p in ui['phases']),32)
        with tempfile.TemporaryDirectory() as folder:
            path=Path(folder)/'proof.json';path.write_text(json.dumps(report,sort_keys=True,separators=(',',':'))+'\n')
            output=io.StringIO()
            with redirect_stdout(output):TOOL.RUNTIME.emit_proof(path)
            self.assertLessEqual(len(output.getvalue().splitlines()),8)

    def test_raster_ocr_duplicate_glyphs_are_one_action_but_distant_duplicates_remain_ambiguous(self):
        first=self.rows(); other=copy.deepcopy(first)
        for row in other: row['row']=('inverted',*row['row']); row['x']+=1
        self.assertEqual(TOOL.RUNTIME.find_phrase(first+other,'Try again'),TOOL.RUNTIME.find_phrase(first,'Try again'))
        for row in other: row['y']+=30
        with self.assertRaisesRegex(ValueError,'Ambiguous'):TOOL.RUNTIME.find_phrase(first+other,'Try again')

    def test_nonhosted_candidate_never_runs_commands_or_creates_work(self):
        with tempfile.TemporaryDirectory() as folder,patch.dict(os.environ,{},clear=True),patch.object(TOOL,'command') as command:
            root=Path(folder)
            with self.assertRaises(ValueError):TOOL.run(root/'download',root/'transport.json',root/'work')
            command.assert_not_called();self.assertFalse((root/'work').exists())

    def test_published_default_stays_pinned_while_candidate_entrypoint_cannot_accept_a_foreign_context(self):
        self.assertEqual(TOOL.RUNTIME.VERSION,'0.3.0-beta.1')
        self.assertEqual(TOOL.RUNTIME.record()['sha256'],TOOL.RUNTIME.PACKAGE_SHA)
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder);(root/'CANDIDATE-CONTEXT.json').write_text(json.dumps({'source_commit':'b'*40}))
            with patch.object(TOOL.RUNTIME,'hosted'),patch.dict(os.environ,{'GITHUB_SHA':'a'*40}),patch.object(TOOL.RUNTIME,'inside') as session:
                with self.assertRaisesRegex(ValueError,'context source differs'):TOOL.inside(root)
                session.assert_not_called()

    def run_fixture(self,root,mode=None):
        import hashlib
        import subprocess
        import test_installer_payloads as IP
        source=CD.SOURCE;version='0.3.0-beta.2';work=root/'nova-production-runtime';data=root/'userdata'
        download=root/'download';transport=root/'transport/REMOTE-INTEGRITY.json'
        binary=root/'installed';plugin=root/'plugin';plugin.write_bytes(b'fixture plugin')
        package=root/'fixture.deb';package.write_bytes(b'fixture package')
        payload=IP.binary('linux-x86_64');digest={'size':len(payload),'sha256':hashlib.sha256(payload).hexdigest()}
        context={'source_commit':source,'version':version,'package':{'sha256':hashlib.sha256(package.read_bytes()).hexdigest(),'size':package.stat().st_size,'payload':digest},'transport_sha256':'b'*64}
        calls=[]
        def command(args,**kwargs):
            args=list(map(str,args));calls.append(args)
            if args[:2]==['git','rev-parse']:return subprocess.CompletedProcess(args,0,(source+'\n').encode(),b'')
            if args[:3]==['sudo','-n','apt-get']:
                binary.write_bytes(payload)
                if mode=='install-error':raise ValueError('fixture install failed')
                return subprocess.CompletedProcess(args,0,b'',b'')
            if args[0]=='dpkg-query':return subprocess.CompletedProcess(args,0,('install ok installed\n'+version+'\namd64\n').encode(),b'')
            if args[:3]==['sudo','-n','unshare']:
                self.assertEqual(args[-1],'candidate')
                if mode=='runtime-error':
                    (data/'foreign.txt').write_text('preserve on failure');raise ValueError('fixture runtime failed')
                ui,expected=self.ui()
                for phase in ui['phases']:phase['installed_binary']=digest
                if mode=='bad-proof':ui['phases'][0]['empty_state_retry_blocked_launch_verified']=False
                for target,spec in TOOL.RUNTIME.TARGETS.items():
                    folder=TOOL.RUNTIME.target_root(data,target)
                    (folder/'settings.json').write_text(json.dumps(dict(TOOL.RUNTIME.initial_settings(target),memory_mb=spec['saved'])))
                    (folder/'profile-selection.json').write_text(json.dumps({'schema':1,'profile':{'kind':'offline','name':spec['name']}}))
                (work/'UI-RUNTIME.json').write_text(json.dumps(ui))
                return subprocess.CompletedProcess(args,0,b'',b'')
            if args[:3]==['sudo','-n','dpkg']:
                if binary.exists():binary.unlink()
                if mode=='remove-error':raise ValueError('fixture remove failed')
                return subprocess.CompletedProcess(args,0,b'',b'')
            self.fail('Unexpected command '+str(args))
        env={'GITHUB_SHA':source,'GITHUB_RUN_ID':'42','RUNNER_TEMP':str(root)}
        with patch.dict(os.environ,env,clear=True),patch.object(TOOL.RUNTIME,'hosted'), \
             patch.object(TOOL,'candidate_input',return_value=(context,package)),patch.object(TOOL,'command',side_effect=command), \
             patch.object(TOOL.INSTALL,'user_directory',return_value=data),patch.object(TOOL.INSTALL,'deb_preflight',return_value=[binary]), \
             patch.object(TOOL.RUNTIME,'BINARY',binary),patch.object(TOOL.INSTALL,'GST_PATH',str(plugin)), \
             patch.object(TOOL.INSTALL,'GST_SHA256',hashlib.sha256(plugin.read_bytes()).hexdigest()),patch('builtins.print'):
            if mode:
                with self.assertRaises(ValueError):TOOL.run(download,transport,work)
                self.assertFalse((work/'CANDIDATE-RUNTIME.json').exists())
                self.assertTrue(data.exists(),'failure must preserve the owned fixture rather than erase unknown state')
                if mode=='runtime-error':self.assertEqual((data/'foreign.txt').read_text(),'preserve on failure')
            else:
                result=TOOL.run(download,transport,work)
                self.assertEqual(result['version'],version);self.assertEqual(result['source_commit'],source)
                self.assertTrue(result['empty_state_verified']);self.assertFalse(result['publish_ready']);self.assertFalse(result['release_mutated'])
                self.assertFalse(data.exists());self.assertTrue((work/'CANDIDATE-RUNTIME.json').exists())
            self.assertFalse(binary.exists())
        self.assertTrue(any(c[:4]==['sudo','-n','dpkg','--remove'] for c in calls))

    def test_mocked_candidate_install_ui_remove_contract_and_exact_owned_cleanup(self):
        with tempfile.TemporaryDirectory() as folder:self.run_fixture(Path(folder))

    def test_mocked_failure_always_attempts_removal_but_never_writes_acceptance_or_erases_unknown_data(self):
        for mode in ['install-error','runtime-error','bad-proof','remove-error']:
            with self.subTest(mode=mode),tempfile.TemporaryDirectory() as folder:self.run_fixture(Path(folder),mode)

    def test_candidate_workflow_is_separate_readonly_same_run_consumer_not_publication(self):
        workflow=(TOOL.ROOT/'.github/workflows/launcher-candidate.yml').read_text().split('  production-ui-runtime:',1)[1]
        self.assertIn('needs: download-integrity',workflow)
        self.assertIn('actions/download-artifact@v4',workflow)
        self.assertIn('candidate-runtime-smoke.py',workflow)
        self.assertIn('if: always()',workflow)
        self.assertNotIn('gh release',workflow);self.assertNotIn('releases/assets/',workflow)
        shell=(TOOL.ROOT/'launcher/tools/offline-production-runtime.sh').read_text()
        self.assertIn('candidate) script=candidate-runtime-smoke.py',shell)
        self.assertIn('published) script=production-runtime-smoke.py',shell)
        self.assertIn('exec setpriv --reuid=',shell);self.assertNotIn('DISABLE_SANDBOX',shell)


if __name__=='__main__':unittest.main()
