import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
import zipfile
ROOT=Path(__file__).resolve().parents[2]
REPO=ROOT.parent
spec=importlib.util.spec_from_file_location('verify_foundation',ROOT/'tools/verify-foundation.py')
verify=importlib.util.module_from_spec(spec);spec.loader.exec_module(verify)


class IndependentFoundationContracts(unittest.TestCase):
    def test_active_java_is_own_namespace_without_donor_imports_or_old_assets(self):
        files=list(ROOT.glob('*/src/main/java/**/*.java'))
        self.assertGreaterEqual(len(files),10)
        for path in files:
            text=path.read_text()
            self.assertIn('package dev.unknownnova.',text)
            for token in ['net.spectre','dev.donut','meteordevelopment','net.ccbluex','spectre:']:
                self.assertNotIn(token,text,str(path))
        self.assertFalse((ROOT/'Spectre-26.2').exists())
        self.assertFalse((REPO/'Spectre-main.zip').exists())
        self.assertFalse((REPO/'upstream/donut-client-main').exists())
        self.assertFalse((REPO/'donut-client-main.zip').exists())

    def test_donor_audit_approves_no_automatic_reimport(self):
        audit=json.loads((REPO/'provenance/donut-audit.json').read_text())
        self.assertTrue(audit['files'])
        self.assertTrue(any(f['explicit_legacy_reference'] for f in audit['files']))
        self.assertTrue(all(f['import_approved'] is False and len(f['sha256'])==64 for f in audit['files']))

    def test_two_isolated_builds_and_zero_ported_modules_are_explicit(self):
        build=(ROOT/'fabric/build.gradle').read_text()
        for value in ['0.19.3','0.20.1','0.155.2+26.2','0.169.0+26.3','build/${target}',"project(':core')"]:self.assertIn(value,build)
        bootstrap=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        self.assertNotIn('modules.register(',bootstrap)
        self.assertIn('literal("nova")',bootstrap)
        self.assertIn('CLIENT_STOPPING',bootstrap)
        self.assertIn('END_CLIENT_TICK',bootstrap)
        self.assertFalse(list(ROOT.rglob('*.accesswidener')))
        core_build=(ROOT/'core/build.gradle').read_text()
        self.assertIn('check.dependsOn contractTest',core_build)
        self.assertIn("mainClass = 'dev.unknownnova.core.CoreContracts'",core_build)

    def test_package_boundary_rejects_legacy_names_foreign_code_and_false_port_claims(self):
        def metadata():return {'id':'unknown-nova','environment':'client','depends':{'minecraft':'=26.2'},'entrypoints':{'client':['dev.unknownnova.fabric.NovaClient']},'custom':{'novaFoundation':1,'novaTarget':'26.2','portedModules':0}}
        with tempfile.TemporaryDirectory() as tmp:
            for problem in ['none','namespace','legacy','target','entrypoint','mixins','ports']:
                meta=metadata();extra=[]
                if problem=='namespace':extra=['dev/donut/Fake.class']
                if problem=='legacy':extra=['assets/spectre/icon.png']
                if problem=='target':meta['depends']['minecraft']='~26.3'
                if problem=='entrypoint':meta['entrypoints']['client']=['dev.donor.Client']
                if problem=='mixins':meta['mixins']=['old.mixins.json']
                if problem=='ports':meta['custom']['portedModules']=120
                path=Path(tmp)/f'{problem}.jar'
                with zipfile.ZipFile(path,'w') as jar:
                    jar.writestr('fabric.mod.json',json.dumps(meta))
                    for name in ['dev/unknownnova/fabric/NovaClient.class','dev/unknownnova/fabric/NovaScreen.class','dev/unknownnova/core/ModuleRegistry.class','LICENSE',*extra]:jar.writestr(name,b'fixture-not-java-bytecode')
                if problem=='none':verify.verify(path,'26.2')
                else:
                    with self.assertRaises(ValueError):verify.verify(path,'26.2')

    def test_runtime_probe_is_separate_and_no_world_acceptance_claimed(self):
        build=(ROOT/'fabric/build.gradle').read_text()
        self.assertIn("gradleProperty('foundationSmoke')",build)
        self.assertIn('build/smoke/${target}',build)
        self.assertIn("sourceSets.main.java.srcDir 'src/smoke/java'",build)
        self.assertNotIn('FoundationSmoke',(ROOT/'fabric/src/main/resources/fabric.mod.json').read_text())
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        self.assertIn('UNKNOWN_NOVA_FOUNDATION_SMOKE_PASS:',workflow)
        self.assertIn('UNKNOWN_NOVA_FOUNDATION_SMOKE_FAIL:',workflow)
        self.assertIn('no world',workflow)

    def test_publication_and_legacy_distribution_remain_blocked(self):
        for name in ['client-release.yml','preview-release.yml','launcher-release.yml']:
            workflow=(REPO/'.github/workflows'/name).read_text()
            self.assertIn('exit 1',workflow)
            self.assertNotIn('contents: write',workflow)
        core=(REPO/'launcher/crates/nova-core/src/lib.rs').read_text()
        self.assertIn('self.schema == 2',core)
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        self.assertNotIn('published-client-game-smoke',workflow)
        self.assertIn('compilation is NOT game acceptance',workflow)
