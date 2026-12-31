"""Fail-closed mod-only beta packaging, not native gameplay acceptance."""
import copy
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('mod_beta', ROOT/'.github/scripts/mod_beta_26_2.py')
BETA = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(BETA)


def zip_bytes(entries):
    out=io.BytesIO()
    with zipfile.ZipFile(out,'w') as jar:
        for name,data in entries.items():
            jar.writestr(name, json.dumps(data) if isinstance(data,dict) else data)
    return out.getvalue()


class ModBetaContracts(unittest.TestCase):
    def fixture(self):
        meta=json.loads((ROOT/'unknown-nova/Spectre-26.2/src/main/resources/fabric.mod.json').read_text())
        meta['version']=BETA.request()['version'];meta['custom']['unknownnova:testingBeta']=True
        mcef='META-INF/jars/mcef-modern-nova-source-26.2.jar'
        nested=[mcef,'META-INF/jars/credential-secure-storage.jar','META-INF/jars/jna-platform.jar']
        meta['jars']=[{'file':name} for name in nested]
        entries={'fabric.mod.json':meta,'spectre.mixins.json':{'client':['MixinMinecraft']},'spectre.accesswidener':'accessWidener v2 named',
                 'LICENSE_spectre':'GPL','GONUTS-LICENSE.txt':'notice','LICENSE_donut-client.txt':'MIT'}
        for name in ['ProtectedCredentialFiles','OsCredentialKeys','PrivacyPolicy','LocalFiles']:
            entries['net/spectre/client/security/'+name+'.class']=b'fixture-not-bytecode'
        for cls in ['render/ProgressBarModule','misc/SoundDetectorModule','render/ore/VanillaOreGenerator','misc/staff/StaffRosterMonitor']:
            entries['net/spectre/client/module/impl/'+cls+'.class']=b'fixture-not-bytecode'
        for name in nested:entries[name]=b'fixture'
        entries[mcef]=zip_bytes({'fabric.mod.json':{'depends':{'minecraft':'=26.2'},'jars':[{'file':'META-INF/jars/jcef-api.jar'}]},'LICENSE_mcef-modern':'LGPL'})
        return entries

    def inspect(self, entries):
        with tempfile.TemporaryDirectory() as tmp:
            path=Path(tmp)/'candidate.jar';path.write_bytes(zip_bytes(entries))
            return BETA.inspect_jar(path,BETA.request()['version'])

    def test_published_beta_scope_is_26_2_mod_and_latest_request_does_not_waive_gates(self):
        request=BETA.request()
        self.assertEqual(request['target'],'26.2')
        self.assertFalse(request['native_gameplay_accepted'])
        self.assertFalse(request['launcher'])
        gates=json.loads((ROOT/'migration/RELEASE-GATES.json').read_text())
        self.assertFalse(gates['publish_ready'])
        self.assertEqual(gates['required_targets'],['26.2','26.3'])
        self.assertEqual(gates['deferred_targets'],['26.4.1'])
        self.assertTrue(gates['user_requested_launcher_release'])

    def test_packaging_fixture_pass_is_not_a_real_build_claim(self):
        self.assertTrue(all(self.inspect(self.fixture()).values()))

    def test_foreign_target_version_and_entrypoints_fail(self):
        for mutate in [lambda m:m['depends'].update(minecraft='=26.3'),lambda m:m.update(version='0.9.1'),
                       lambda m:m['entrypoints']['client'].append('DemoClient')]:
            entries=self.fixture();mutate(entries['fabric.mod.json'])
            with self.assertRaises(ValueError):self.inspect(entries)

    def test_newer_port_test_and_removed_classes_fail(self):
        for name in ['net/spectre/client/input/LegacyKeys.class','net/spectre/client/platform/NativeFileDialogs.class',
                     'some/SmokeClient.class','removed/DiscordPresenceModule.class']:
            entries=self.fixture();entries[name]=b'fixture'
            with self.subTest(name=name),self.assertRaises(ValueError):self.inspect(entries)

    def test_vault_browser_and_licenses_cannot_be_dropped(self):
        for name in ['LICENSE_spectre','GONUTS-LICENSE.txt','META-INF/jars/jna-platform.jar',
                     'net/spectre/client/security/OsCredentialKeys.class']:
            entries=self.fixture();del entries[name]
            with self.subTest(name=name),self.assertRaises((ValueError,KeyError)):self.inspect(entries)
        entries=self.fixture();mcef='META-INF/jars/mcef-modern-nova-source-26.2.jar'
        entries[mcef]=zip_bytes({'fabric.mod.json':{'depends':{'minecraft':'=26.4.1'},'jars':[{'file':'jcef-api.jar'}]},'LICENSE_mcef-modern':'LGPL'})
        with self.assertRaises(ValueError):self.inspect(entries)

    def test_no_production_sources_modified_by_beta_version_packaging(self):
        init=(ROOT/'unknown-nova/tools/beta-26.2.init.gradle').read_text()
        self.assertIn("project.path == ':Spectre-26.2'",init)
        self.assertIn("json.depends.minecraft != '=26.2'",init)
        self.assertNotIn('java.srcDirs',init)
        self.assertNotIn('writeText',init)

    def test_release_scope_rejections_and_untrusted_event_fail_before_git(self):
        with patch.dict(BETA.os.environ,{'GITHUB_REPOSITORY':'foreign/repo'},clear=True),patch.object(BETA,'git',side_effect=AssertionError('no git')):
            with self.assertRaises(ValueError):BETA.context()
        source=(ROOT/'.github/scripts/mod_beta_26_2.py').read_text()
        self.assertIn("'--draft', '--prerelease'",source)
        self.assertIn("'--latest=false'",source)
        self.assertNotIn('--clobber',source)
        self.assertNotIn('--no-verify',source)

    def test_draft_verifier_rejects_wrong_commit_channel_and_asset_set(self):
        data=BETA.request()
        for change in [{'target_commitish':'b'*40},{'draft':False},{'prerelease':False},{'assets':[{'name':'extra'}]}]:
            release={'tag_name':data['tag'],'target_commitish':'a'*40,'draft':True,'prerelease':True,'assets':[]}
            release.update(change)
            with tempfile.TemporaryDirectory() as tmp,patch.object(BETA.subprocess,'check_output',side_effect=AssertionError('no download')):
                with self.assertRaises(ValueError):BETA.verify_remote(release,Path(tmp),'a'*40,True)

    def test_resume_refuses_failed_or_missing_original_native_job(self):
        data=BETA.request()
        run={'path':'.github/workflows/mod-beta-26.2.yml','event':'push','head_branch':BETA.BRANCH,'status':'completed','head_sha':'a'*40}
        jobs={'jobs':[{'name':'source-policy','conclusion':'success'},{'name':'build-candidate','conclusion':'success'},
                      {'name':'native-vault / native-vault (windows-latest)','conclusion':'skipped'}]}
        with patch.object(BETA,'context',return_value=(data,'b'*40)),patch.object(BETA,'api',side_effect=[run,jobs]),patch.object(BETA,'git',side_effect=AssertionError('no inputs inspected')):
            with self.assertRaises(ValueError):BETA.resume_verified_draft(Path('absent'),12,34)

    def test_resume_refuses_unrelated_workflow(self):
        run={'path':'.github/workflows/preview-release.yml','event':'push'}
        with patch.object(BETA,'context',return_value=(BETA.request(),'b'*40)),patch.object(BETA,'api',return_value=run):
            with self.assertRaises(ValueError):BETA.resume_verified_draft(Path('absent'),12,34)

    def test_current_release_uses_new_version_and_pinned_review_without_mutating_original_request(self):
        original=(ROOT/'migration/BETA-26.2.json').read_bytes()
        with patch.dict(BETA.os.environ,{'NOVA_MOD_BETA_REQUEST':'migration/BETA-26.2-0.9.2.json'}):
            data=BETA.request()
            self.assertEqual(data['version'],'0.9.2-nova-beta.1+mc26.2')
            self.assertEqual(BETA.REVIEWED[data['version']],'c2435e4d922b30009b0db845e681d3950412572e')
            entries=self.fixture();del entries['LICENSE_donut-client.txt']
            with self.assertRaises(ValueError):self.inspect(entries)
        self.assertEqual(original,(ROOT/'migration/BETA-26.2.json').read_bytes())

    def test_unreviewed_request_path_is_rejected_before_reading_files(self):
        with patch.dict(BETA.os.environ,{'NOVA_MOD_BETA_REQUEST':'../../untrusted.json'}):
            with self.assertRaisesRegex(ValueError,'Unreviewed'):BETA.request()
