"""Diagnostic transport tests, not game/API acceptance."""
import importlib.util
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT/'unknown-nova/tools/summarize-port-diagnostics.py'


class PortDiagnosticsContracts(unittest.TestCase):
    def test_compact_keeps_unique_source_context_not_runner_paths_or_download_noise(self):
        spec = importlib.util.spec_from_file_location('port_diagnostics',SCRIPT)
        module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
        error = '/home/runner/project/build/generated/nova-source-port/net/spectre/Foo.java:12: error: cannot find symbol\n  example();\n  ^\n  symbol: method example()\n  location: class Foo\n'
        report = module.compact('Downloading something\n'+error+error)
        self.assertNotIn('Downloading',report)
        self.assertNotIn('/home/runner',report)
        self.assertEqual(report.count('12: cannot find symbol'),1)
        self.assertIn('symbol: method example()',report)
        self.assertIn('net/spectre/Foo.java',report)

    def test_annotations_escape_workflow_commands_and_missing_log_is_not_fake_pass(self):
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp)/'port.log'
            path.write_text('/tmp/Foo.java:3: error: percent % and ::error::\n')
            result = subprocess.run([sys.executable,str(SCRIPT),'--log',str(path),'--part','0'],capture_output=True,text=True,check=True)
            self.assertIn('%25',result.stdout)
            self.assertIn('::notice::NOVA_COMPILER_DETAIL_BLOCK=',result.stdout)
            missing = subprocess.run([sys.executable,str(SCRIPT),'--log',str(path.parent/'absent'),'--part','0'],capture_output=True,text=True,check=True)
            self.assertIn('earlier workflow failures remain failures',missing.stdout)
            self.assertNotIn('PASS',missing.stdout)

    def test_remaining_blocker_signatures_use_actual_classpath_without_executing_game(self):
        task=(ROOT/'unknown-nova/ports/describe-blocker-api.gradle').read_text()
        for token in ['configurations.compileClasspath','javap','NOVA_BLOCKER_API_BLOCK','NoiseBasedChunkGenerator','FeatureRenderDispatcher','FirstPersonHandsAndItemsRenderer','56000','3500']:
            self.assertIn(token,task)
        self.assertNotIn('Class.forName',task)
        self.assertNotIn('JavaExec',task)
        workflow=(ROOT/'.github/workflows/source-ports.yml').read_text()
        self.assertIn('describeBlockerApi -PnovaBlockerPart=0',workflow)
        self.assertIn('describeBlockerApi -PnovaBlockerPart=1',workflow)

    def test_semantic_render_inspection_selects_bounded_bytecode_not_guessed_int_arguments(self):
        task=(ROOT/'unknown-nova/ports/describe-blocker-api.gradle').read_text()
        for token in ['describeRenderBlockerCode','drawToSlot','renderPlayerHand','renderMapHand',
                      'clearColorAndDepthTextures',"javap, '-p', '-c'",'NOVA_RENDER_BLOCKER_CODE',
                      "No reviewed renderer method found",'56000']:
            self.assertIn(token,task)
        workflow=(ROOT/'.github/workflows/source-ports.yml').read_text()
        for part in [0,1]:
            self.assertIn('describeRenderBlockerCode -PnovaRenderBlockerPhase=terrain -PnovaRenderBlockerPart='+str(part),workflow)

    def test_historical_bulk_reports_do_not_exhaust_default_compiler_annotation_budget(self):
        text=(ROOT/'.github/workflows/source-ports.yml').read_text()
        for title in ['Inspect exact gameplay packet and animation contracts part 1',
                      'Inspect exact gameplay packet and animation contracts part 2',
                      'Inspect exact target prediction API declarations part 1',
                      'Inspect exact target prediction API declarations part 2']:
            self.assertIn('- name: '+title+"\n        if: github.event_name == 'workflow_dispatch'",text)
        for title in ['Inspect remaining worldgen render-pass and hand-state blocker declarations part 1',
                      'Inspect terrain pipeline entrypoint and owned noise lifecycle part 1']:
            self.assertIn('- name: '+title+'\n        working-directory:',text)
        self.assertIn('Compile real foundation and source-built browser against exact game target',text)
        self.assertIn('summarize-port-diagnostics.py',text)

    def test_material_phase_discovers_actual_consumers_and_omits_huge_static_initializers(self):
        text=(ROOT/'unknown-nova/ports/describe-blocker-api.gradle').read_text()
        for token in ["phase == 'materials'",'StandardCharsets.ISO_8859_1',"symbols.contains('shadeDirectionOverride')",
                      "symbols.contains('/FaceBakery')",'wanted.size() > 24',"!body.startsWith('  static {};')",
                      'Material baking caller semantics missing','Material shading consumer semantics missing']:
            self.assertIn(token,text)

    def test_terrain_phase_exposes_replacements_without_executing_or_omitting_generation(self):
        text=(ROOT/'unknown-nova/ports/describe-blocker-api.gradle').read_text()
        for token in ["apiPhase == 'terrain'", "phase == 'terrain'", 'lambda$buildTerrain$',
                      "'OreFeature'", "'WorldCarver'", "'TargetBlockState'", "'Registries'", 'novaBlockerApiPhase']:
            self.assertIn(token,text)
        workflow=(ROOT/'.github/workflows/source-ports.yml').read_text()
        self.assertIn('-PnovaBlockerApiPhase=terrain',workflow)
        self.assertIn('Compile real foundation and source-built browser',workflow)

    def test_terrain_ownership_and_ore_record_discovery_are_explicit(self):
        text=(ROOT/'unknown-nova/ports/describe-blocker-api.gradle').read_text()
        for token in ["'AbstractOreFeature'", "'BlockReplacement'", "'SamplerContext'", "'CarverOutput'",
                      "'generateCarvers'", "'createNoiseChunk'", "simple.contains('Material')"]:
            self.assertIn(token,text)
