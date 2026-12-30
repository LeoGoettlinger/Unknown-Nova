"""Source regression boundaries only; actual runtime evidence comes from dual-target CI."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
CORE = ROOT / 'core/src/main/java/dev/unknownnova/core'
FABRIC = ROOT / 'fabric/src/main/java/dev/unknownnova/fabric'


class DiagnosticDisplayContracts(unittest.TestCase):
    def test_target_reuses_vanilla_hit_and_guards_loaded_read(self):
        source = (FABRIC / 'ViewModules.java').read_text()
        target = source.split('if(targetBlock.value()')[1].split('result.addAll(waypoints.hud())')[0]
        for token in ['mc.hitResult instanceof', 'HitResult.Type.BLOCK', 'ViewRules.targetContext',
                      'mc.gui.screen()!=null', 'mc.isWindowActive()', 'mc.isPaused()', 'p.isAlive()',
                      'p.isSpectator()', 'p.blockInteractionRange()', '!level.isOutsideBuildHeight(target)',
                      'level.hasChunkAt(target)', '!state.isAir()', 'ViewRules.target(']:
            self.assertIn(token, target)
        self.assertLess(target.index('level.hasChunkAt(target)'), target.index('level.getBlockState(target)'))
        for token in ['getChunk(', '.clip(', 'setBlock(', 'Serverbound', 'getServer()', 'Files.']:
            self.assertNotIn(token, source)

    def test_extrema_are_same_bounded_pass_with_deterministic_ties(self):
        source = (CORE / 'features/combined/LightSurvey.java').read_text()
        for token in ['BUDGET=27', 'reads<BUDGET', 'private Sample minimum,maximum',
                      'sample.block()<minimum.block()', 'sample.block()>maximum.block()',
                      'nearer(sample,minimum)', 'nearer(sample,maximum)',
                      'Long.compare(distance(a),distance(b))', 'Integer.compare(a.x(),b.x())',
                      'minimum=maximum=null', 'List.copyOf(block)']:
            self.assertIn(token, source)
        self.assertEqual(source.count('reader.read('), 1)
        for token in ['List<Sample>', 'ArrayList', 'Files.', 'Thread.sleep']:
            self.assertNotIn(token, source)
        view = (FABRIC / 'ViewModules.java').read_text()
        self.assertIn('if(extrema.value())', view)
        self.assertIn('snapshot.minimum()', view)
        self.assertIn('snapshot.maximum()', view)

    def test_survival_is_current_own_player_read_only_and_opt_in(self):
        source = (FABRIC / 'TelemetryModules.java').read_text()
        for token in ['"survival-status","Luft-/Feuerticks anzeigen",false',
                      '"low-food-warning","Hungerwarnung bis (0 = aus)",0,0,20',
                      'if(survival.value())', 'p.getAirSupply()', 'p.getMaxAirSupply()',
                      'p.getRemainingFireTicks()', 'HudRules.foodWarning(food.getFoodLevel()']:
            self.assertIn(token, source)
        for token in ['setAirSupply', 'setRemainingFireTicks', 'setFoodLevel', 'Serverbound', 'getServer()']:
            self.assertNotIn(token, source)

    def test_explicit_upgrade_and_real_tick_fixtures_remain_required(self):
        manager = (CORE / 'profiles/ProfileManager.java').read_text()
        for key in ['world-info.target-block', 'world-info.light-extrema',
                    'status-hud.survival-status', 'status-hud.low-food-warning']:
            self.assertIn('"setting.' + key + '"', manager)
        for token in ['incoming.keySet().equals(expected.keySet())', '!ADDITIVE_KEYS.containsAll(missing)', 'setting.initialValue()']:
            self.assertIn(token, manager)
        native = (ROOT / 'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('explicit 34-field', native)
        self.assertIn('all fifteen optional display controls', native)
        world = (ROOT / 'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testDiagnosticDisplays();', 'UNKNOWN_NOVA_DIAGNOSTIC_DISPLAYS_WORLD_PASS',
                      'UNKNOWN_NOVA_LIGHT_EXTREMA_WORLD_PASS', 'same completed survey renders both extrema',
                      'screen context clears otherwise valid target', 'zero food threshold disables marker',
                      'actual diagnostic upgrade uses built-in default-off']:
            self.assertIn(token, world)
        self.assertNotIn('modules().tick()', world)


if __name__ == '__main__':
    unittest.main()
