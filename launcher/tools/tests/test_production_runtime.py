"""Local synthetic contracts only; actual installed UI acceptance belongs to hosted run."""
import importlib.util
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

SPEC = importlib.util.spec_from_file_location('production_runtime', Path(__file__).resolve().parents[1]/'production-runtime-smoke.py')
TOOL = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(TOOL)


class RuntimeTests(unittest.TestCase):
    def complete(self,data,target):
        root=TOOL.target_root(data,target);spec=TOOL.TARGETS[target]
        (root/'profile-selection.json').write_text(json.dumps({'schema':1,'profile':{'kind':'offline','name':spec['name']}}))
        (root/'settings.json').write_text(json.dumps(dict(TOOL.initial_settings(target),memory_mb=spec['saved'])))
        (root/'operation.lock').touch()

    def test_reviewed_release_record_is_pinned_to_published_payload_not_build_head(self):
        p=TOOL.record()
        self.assertEqual(p['sha256'],TOOL.PACKAGE_SHA)
        self.assertEqual(p['payload']['sha256'],'76335264ebfd47f4d41b5d1128fd8adff9187f805be929d0bcf9b207893a6f7e')
        self.assertEqual(TOOL.RELEASE,506745459);self.assertEqual(TOOL.ASSET,985104438)

    def test_hosted_branch_and_nonroot_guards(self):
        env={'GITHUB_ACTIONS':'true','RUNNER_ENVIRONMENT':'github-hosted','GITHUB_REF':TOOL.BRANCH}
        with patch.dict(TOOL.os.environ,env,clear=True),patch.object(TOOL.sys,'platform','linux'),patch.object(TOOL.os,'getuid',return_value=1001):
            TOOL.hosted()
            for key,value in [('GITHUB_ACTIONS','false'),('RUNNER_ENVIRONMENT','self-hosted'),('GITHUB_REF','refs/heads/main')]:
                with patch.dict(TOOL.os.environ,{key:value}),self.assertRaises(ValueError):TOOL.hosted()
            with patch.object(TOOL.os,'getuid',return_value=0),self.assertRaises(ValueError):TOOL.hosted()

    def test_fixture_target_isolation_exact_world_inventory_and_clean_removal(self):
        with tempfile.TemporaryDirectory() as folder:
            data=Path(folder)/'data';TOOL.create_data(data);TOOL.verify_data(data,set())
            self.complete(data,'26.2');TOOL.verify_data(data,{'26.2'})
            self.complete(data,'26.3');TOOL.verify_data(data,set(TOOL.TARGETS))
            TOOL.clean_data(data,set(TOOL.TARGETS));self.assertFalse(data.exists())

    def test_existing_data_and_symlinked_ancestors_never_adopted(self):
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder);data=root/'data';TOOL.create_data(data)
            with self.assertRaises(ValueError):TOOL.create_data(data)
            (root/'redirect').symlink_to(data,target_is_directory=True)
            with self.assertRaises(ValueError):TOOL.create_data(root/'redirect/new')
            with self.assertRaises(ValueError):TOOL.target_root(data,'26.4.1')

    def test_foreign_changes_reject_acceptance_and_cleanup_without_deleting(self):
        for change in ['world','unknown','profile','settings','lock','symlink']:
            with self.subTest(change=change),tempfile.TemporaryDirectory() as folder:
                data=Path(folder)/'data';TOOL.create_data(data)
                if change=='world':(data/'instances/default/saves/foreign-world/sentinel.txt').write_text('changed')
                elif change=='unknown':(data/'foreign.txt').write_text('do not delete')
                elif change=='profile':(data/'profile-selection.json').write_text('{"schema":1,"profile":{"kind":"microsoft"}}')
                elif change=='settings':(data/'settings.json').write_text(json.dumps(dict(TOOL.initial_settings('26.2'),auto_update=True)))
                elif change=='lock':(data/'operation.lock').write_text('unexpected')
                elif change=='symlink':(data/'unexpected').symlink_to(data/'settings.json')
                with self.assertRaises(ValueError):TOOL.verify_data(data,set())
                before=sorted(str(p.relative_to(data)) for p in data.rglob('*'))
                with self.assertRaises(ValueError):TOOL.clean_data(data,set())
                self.assertEqual(before,sorted(str(p.relative_to(data)) for p in data.rglob('*')))

    def test_target_settings_and_profile_cannot_be_swapped_on_restart(self):
        with tempfile.TemporaryDirectory() as folder:
            data=Path(folder)/'data';TOOL.create_data(data)
            for target in TOOL.TARGETS:self.complete(data,target)
            for name in ['profile-selection.json','settings.json']:
                original=(data/'targets/26.3'/name).read_bytes()
                (data/'targets/26.3'/name).write_bytes((data/name).read_bytes())
                with self.assertRaises(ValueError):TOOL.verify_data(data,set(TOOL.TARGETS))
                (data/'targets/26.3'/name).write_bytes(original)
            TOOL.verify_data(data,set(TOOL.TARGETS))

    def test_app_does_not_inherit_tokens_debug_injection_or_sandbox_disables(self):
        env={'HOME':'/home/runner','PATH':'/usr/bin','DISPLAY':':99','GH_TOKEN':'secret','GITHUB_TOKEN':'secret',
             'LD_PRELOAD':'injection','NOVA_NATIVE_SMOKE_DIR':'debug','WEBKIT_DISABLE_SANDBOX_THIS_IS_DANGEROUS':'1'}
        with patch.dict(TOOL.os.environ,env,clear=True): actual=TOOL.app_environment(Path('/tmp/fixture'))
        for key in ['GH_TOKEN','GITHUB_TOKEN','LD_PRELOAD','NOVA_NATIVE_SMOKE_DIR','WEBKIT_DISABLE_SANDBOX_THIS_IS_DANGEROUS']:self.assertNotIn(key,actual)
        self.assertEqual(actual['DISPLAY'],':99');self.assertEqual(actual['GDK_BACKEND'],'x11')

    def test_network_guard_requires_new_namespace_loopback_only_and_no_routes(self):
        def output(value):return subprocess.CompletedProcess([],0,json.dumps(value).encode(),b'')
        with patch.object(TOOL.os,'getuid',return_value=1001),patch.object(TOOL.os,'readlink',return_value='isolated'):
            with patch.object(TOOL,'command',side_effect=[output([{'ifname':'lo'}]),output([])]):TOOL.network_guard('host')
            for outputs in [[output([{'ifname':'lo'},{'ifname':'eth0'}])],[output([{'ifname':'lo'}]),output([{'dst':'default'}])]]:
                with patch.object(TOOL,'command',side_effect=outputs),self.assertRaises(ValueError):TOOL.network_guard('host')
            with self.assertRaises(ValueError):TOOL.network_guard('isolated')

    def test_ocr_exact_labels_coordinates_and_ambiguity_not_substring_clicks(self):
        header='level\tpage_num\tblock_num\tpar_num\tline_num\tword_num\tleft\ttop\twidth\theight\tconf\ttext\n'
        tsv=header+'5\t1\t1\t1\t1\t1\t100\t200\t100\t40\t96\tOffline\n'+'5\t1\t1\t1\t1\t2\t210\t200\t80\t40\t96\tlogin\n'
        rows=TOOL.words(tsv,1000,670);self.assertEqual(TOOL.find_phrase(rows,'Offline login'),(100.0,110.0))
        self.assertIsNone(TOOL.find_phrase(rows,'line'))
        with self.assertRaisesRegex(ValueError,'Ambiguous'):TOOL.find_phrase(rows*2,'Offline login')
        self.assertIsNotNone(TOOL.find_phrase(rows*2,'Offline login',unique=False))
        rows[1]['row']=('2','1','1');self.assertIsNone(TOOL.find_phrase(rows,'Offline login'))
        with self.assertRaises(ValueError):TOOL.words(tsv.replace('\t100\t200\t100','\t2100\t200\t100'),1000,670)

    def test_workflow_read_only_public_asset_no_rebuild_and_explicit_nonacceptance(self):
        workflow=(TOOL.ROOT/'.github/workflows/launcher-production-runtime.yml').read_text()
        self.assertIn('contents: read',workflow);self.assertNotIn('contents: write',workflow)
        self.assertIn('releases/assets/985104438',workflow);self.assertNotIn('cargo build',workflow)
        self.assertIn('if: always()',workflow)
        self.assertIn('NOT accepted here',workflow)
        shell=(TOOL.ROOT/'launcher/tools/offline-production-runtime.sh').read_text()
        self.assertIn('exec setpriv --reuid=',shell);self.assertIn('env -i',shell)
        self.assertNotIn('DISABLE_SANDBOX',shell)


if __name__=='__main__':unittest.main()
