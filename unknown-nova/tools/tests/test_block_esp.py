"""Shared loaded-block scanner boundaries, not runtime or hidden-data acceptance."""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core'

class BlockEspContracts(unittest.TestCase):
    def test_one_scanner_budget_and_renderer_with_default_off_families(self):
        code=(JAVA/'ObservationModules.java').read_text()
        for key in ['storage','ores','spawners']:
            self.assertRegex(code,r'Setting\.flag\("'+key+r'","[^"]+",false\)')
        self.assertEqual(code.count('new ObservationRules.Amethyst()'),1)
        self.assertEqual(code.count('new AmethystOverlay(this)'),1)
        self.assertEqual(code.count('scan.step('),1)
        for token in ['Blocks.TRAPPED_CHEST','Blocks.ENDER_CHEST','Blocks.BARREL','ShulkerBoxBlock','Blocks.HOPPER','Blocks.DEEPSLATE_DIAMOND_ORE','Blocks.DEEPSLATE_EMERALD_ORE','Blocks.ANCIENT_DEBRIS','Blocks.SPAWNER','if(selected==0)']:
            self.assertIn(token,code)
        self.assertIn('"amethyst-scanner","Block ESP / Amethyst"',code)
        for token in ['"block-esp",','getBlockEntity(','getChunk(','sendCommand','getServer()','setBlock(','Files.','getItems(','getSpawner(']:
            self.assertNotIn(token,code)
        self.assertLess(code.index('!level.hasChunkAt(sample)'),code.index('level.getBlockState(sample)'))
        model=(CORE/'features/combined/ObservationRules.java').read_text()
        for token in ['BUDGET=128,LIMIT=32','reads<BUDGET','hits.size()>LIMIT','KINDS[code-1]','group==filter','code > KINDS.length']:
            self.assertIn(token,model)

    def test_shared_search_source_guards_and_explicit_profile_compatibility(self):
        code=(JAVA/'ObservationScreen.java').read_text()
        for token in ['Block-Funde filtern','Art: Lager','Art: Erze','Art: Spawner','hit.kind().matches(kindFilter)','observations.result()!=captured','hit.kind().amethyst()?"Amethyst":hit.kind().label()']:
            self.assertIn(token,code)
        manager=(CORE/'profiles/ProfileManager.java').read_text()
        for key in ['storage','ores','spawners']:
            self.assertIn('"setting.amethyst-scanner.'+key+'"',manager)
        for token in ['incoming.keySet().equals(expected.keySet())','!ADDITIVE_KEYS.containsAll(missing)','setting.initialValue()']:
            self.assertIn(token,manager)
        profile=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        self.assertIn('optional.size()==21',profile)
        self.assertIn('mask<8',profile)
        self.assertIn('a.encodedDefault().equals("b:false")',profile)

    def test_real_native_and_world_consumers_test_families_not_just_tokens(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_BLOCK_ESP_SCREEN_PASS','found.size()!=3','explicit 21-field','Scanner upgrade default must stay false']:
            self.assertIn(token,native)
        for token in ['testAmethystExpansion();testBlockEsp();','UNKNOWN_NOVA_BLOCK_ESP_WORLD_PASS','actual fourteen block kinds','one shared 128-position tick budget','countBlockRowActions()==7','countBlockRowActions()==5','countBlockRowActions()==18','all six families off performs zero reads','"BLOCK"','actual scanner never opens/mutates a received container']:
            self.assertIn(token,world)
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/EnvironmentContracts.java').read_text()
        for token in ['code<=ObservationRules.Kind.values().length','kind.matches(-1)','kind.matches(7)','scan.result().matches()==343','selected==1']:
            self.assertIn(token,core)

if __name__=='__main__':
    unittest.main()
