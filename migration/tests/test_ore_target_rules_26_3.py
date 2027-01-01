"""Source wiring and preservation contracts; Java behavior is exercised by JUnit/native CI."""
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('target_rules_port',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
BASE=ROOT/'unknown-nova/Spectre-26.2/src/main/java'
PREFIX='net/spectre/client/util/seedscan/'
class OreTargetPortTests(unittest.TestCase):
    def generated(self,name):
        path=PREFIX+name+'.java';return PORT.transform_for_file((BASE/path).read_text(),'26.3',path,CONFIG)
    def test_whole_predicates_are_retained_and_compression_checked(self):
        text=self.generated('OreSpec')
        for expected in ['OreTargetRules targets,', 'TargetDescriptor target = targetOf(id, config)',
                         'target.rules()', 'predicates.add(test)', 'OreTargetRules.compile(predicates)',
                         'written == VBlock.OTHER || written == VBlock.AIR || kind != -1 && kind != written',
                         'throw unsupported(id, "empty targets")', 'height_specific_ore_replaceables', 'Blocks.TUFF']:
            self.assertIn(expected,text)
        helper=(ROOT/'unknown-nova/ports/shared/src/main/java'/PREFIX/'OreTargetRules.java').read_text()
        for expected in ['stone != deep', 'matches(rules, 0, y)', 'mask != ALL_BASE && mask != WITHOUT_TUFF',
                         'object.keySet().equals(Set.of(keys))', 'depth > 16', 'intValueExact()',
                         'case "minecraft:any_of", "minecraft:all_of"', 'case "minecraft:not"',
                         'case "minecraft:height_match"', 'y >= min && y <= max', 'throw invalid("unknown predicate ']:
            self.assertIn(expected,helper)
        for forbidden in ['RandomSource', 'nextFloat', 'nextInt', 'catch (IllegalStateException', '.bindTags(']:
            target_body=text[text.index('   private static TargetDescriptor targetOf('):text.index('   static void checkTags()')]
            self.assertNotIn(forbidden,helper+target_body)
    def test_flat_prediction_path_is_byte_for_byte_original_body(self):
        original=(BASE/PREFIX/'OrePredictor.java').read_text();generated=self.generated('OrePredictor')
        start=original.index('      public byte base(int x, int y, int z) {')
        body=original[start+len('      public byte base(int x, int y, int z) {'):original.index('      private boolean ownFogCovers(',start)]
        start=generated.index('      private byte baseWithoutHeightTargets(int x, int y, int z) {')
        actual=generated[start+len('      private byte baseWithoutHeightTargets(int x, int y, int z) {'):generated.index('      private boolean ownFogCovers(',start)]
        self.assertEqual(actual,body)
        for expected in ['if (!rules.restrictedAt(y)) return this.baseWithoutHeightTargets(x, y, z)',
                         'this.inputs.shown(x, y, z), this.inputs.othersMayWrite(x, y, z)',
                         'rules.afterWrite(base, ChunkDecoration.kind(write), ChunkDecoration.possible(write), y)',
                         'if (fog.contains(x, y, z)) return 2']:
            self.assertIn(expected,generated)
    def test_simulation_random_geometry_and_work_budget_paths_are_unchanged(self):
        original=(BASE/PREFIX/'OreSim.java').read_text();generated=self.generated('OreSim')
        # All production simulation text except the reviewed target eligibility adapter is unchanged.
        path=PREFIX+'OreSim.java'
        expected=original
        rules=CONFIG['target_file_replacements']['26.3'][path]
        for before in sorted(rules,key=len,reverse=True):expected=expected.replace(before,rules[before])
        self.assertEqual(generated,PORT.transform(expected,PORT.replacements_for('26.3',CONFIG)))
        for token in ['random.setFeatureSeed(decoration, spec.index(), spec.step())',
                      'random.nextFloat() >= discard', 'clearOfAir(world, written',
                      'state.skip(sure + kx)', 'states = distinct(next)',
                      'states.size() > MAX_STATES || work > MAX_WORK']:
            self.assertEqual(original.count(token),generated.count(token))
    def test_target_rules_are_required_by_package_and_tested_in_focused_target(self):
        build=(ROOT/'unknown-nova/ports/spectre-candidate.gradle').read_text()
        self.assertIn("sourceSets.test.java.srcDir file('../tests/junit')",build)
        verifier=(ROOT/'launcher/tools/verify-client.py').read_text()
        self.assertIn('net/spectre/client/util/seedscan/OreTargetRules.class',verifier)
        tests=(ROOT/'unknown-nova/ports/tests/junit'/PREFIX/'OreTargetRulesTest.java').read_text()
        self.assertEqual(tests.count('@Test '),10)
        for needle in ['exactCoalShapePreservesNegationAndInclusiveHeights', 'unrepresentableCompressedStateAndNonbaseRulesFailClosed',
                       'previousCertainAndPossibleWritesUseThreeValuedJoin', 'unknownShownExternalAndGenericStatesNeverBecomeCertain']:
            self.assertIn(needle,tests)
    def test_26_2_and_deferred_26_4_sources_are_not_changed_or_silently_adapted(self):
        for name in ['OreSpec','OrePredictor','OreSim']:
            path=PREFIX+name+'.java';source=(BASE/path).read_text()
            self.assertEqual(PORT.transform_for_file(source,'26.4.1',path,CONFIG),PORT.transform(source,PORT.replacements_for('26.4.1',CONFIG)))
            for before in CONFIG['target_file_replacements']['26.3'][path]:
                with self.subTest(name=name,before=before[:30]),self.assertRaises(ValueError):
                    PORT.transform_for_file(source.replace(before,'SOURCE DRIFT'),'26.3',path,CONFIG)
