"""Bounded API metadata and pinned installer/build agreement; game compatibility needs CI."""
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]

class FabricApiCompatibility(unittest.TestCase):
    def test_only_known_build_api_versions_can_be_selected(self):
        source=(ROOT/'unknown-nova/fabric/build.gradle').read_text()
        for text in ["'0.155.2+26.2' : '0.170.0+26.3'", "['0.164.0+26.3','0.165.0+26.3','0.165.2+26.3','0.166.0+26.3','0.166.2+26.3','0.167.0+26.3','0.168.0+26.3','0.169.0+26.3','0.169.4+26.3','0.170.0+26.3']", "gradleProperty('novaFabricApi').getOrElse(defaultApi)", "if (!supportedApis.contains(api)) throw new GradleException", "'>=0.164.0 <=0.170.0'", 'apiCompatibility: apiCompatibility']:
            self.assertIn(text,source)
        self.assertNotIn('latest.release',source)
        self.assertNotIn('0.170.+',source)

    def test_metadata_keeps_exact_minecraft_but_does_not_exact_pin_26_3_api(self):
        text=(ROOT/'unknown-nova/fabric/src/main/resources/fabric.mod.json').read_text()
        for target,api,loader,compat in [('26.2','0.155.2+26.2','0.19.3','=0.155.2+26.2'),('26.3','0.170.0+26.3','0.20.1','>=0.164.0 <=0.170.0')]:
            data=json.loads(text.replace('${version}','fixture').replace('${target}',target).replace('${api}',api).replace('${loader}',loader).replace('${apiCompatibility}',compat))
            self.assertEqual(data['depends']['minecraft'],'='+target)
            self.assertEqual(data['depends']['fabric-api'],compat)
            self.assertEqual(data['depends']['java'],'>=25')
        self.assertNotIn('"fabric-api": "=${api}"',text)

    def test_release_builder_pins_same_default_and_fixture_checks_it(self):
        spec=importlib.util.spec_from_file_location('api_compat_release',ROOT/'launcher/tools/build-release.py')
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        self.assertEqual(module.TARGETS,{'26.2':('0.19.3','0.155.2+26.2'),'26.3':('0.20.1','0.170.0+26.3')})
        source=(ROOT/'launcher/tools/tests/test_release.py').read_text()
        self.assertIn("self.assertIn('0.170.0+26.3',url)",source)

    def test_every_published_26_3_api_has_real_native_and_world_matrix(self):
        source=(ROOT/'.github/workflows/build.yml').read_text()
        part=source.split('  api-compatibility:',1)[1].split('  distribution-smoke:',1)[0]
        self.assertIn("contains(fromJSON(needs.impact.outputs.targets), '26.3')",part)
        self.assertEqual(part.count('-PnovaFabricApi=${{ matrix.api }}'),2)
        apis=['0.164.0+26.3', '0.165.0+26.3', '0.165.2+26.3', '0.166.0+26.3', '0.166.2+26.3', '0.167.0+26.3', '0.168.0+26.3', '0.169.0+26.3', '0.169.4+26.3', '0.170.0+26.3']
        for api in apis[:-1]:self.assertIn(api,part)
        for text in ['-PfoundationSmoke=true','-PworldSmoke=true','UNKNOWN_NOVA_FOUNDATION_SMOKE_PASS:','UNKNOWN_NOVA_FOUNDATION_SMOKE_FAIL:','UNKNOWN_NOVA_WORLD_SMOKE_PASS:','UNKNOWN_NOVA_WORLD_SMOKE_FAIL:','set -o pipefail','600s','900s','needs.fabric.result == \'success\'']:
            self.assertIn(text,part)
        self.assertNotIn('26.4',part)
