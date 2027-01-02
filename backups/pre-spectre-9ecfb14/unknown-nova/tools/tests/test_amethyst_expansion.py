"""Own scanner/immutable marker boundary; target native/world runs are separate evidence."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class AmethystExpansionContracts(unittest.TestCase):
    def test_disposable_growth_stage_fixture_disables_natural_random_growth_first(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        self.assertLess(world.index('gamerule minecraft:random_tick_speed 0'),world.index('setblock 1 200 0 minecraft:budding_amethyst'))
        self.assertIn('result().matches()==3',world)

    def test_adapter_retains_loaded_only_bounded_reads_and_kind_restarts(self):
        source=(JAVA/'ObservationModules.java').read_text()
        for token in ['Blocks.SMALL_AMETHYST_BUD','Blocks.MEDIUM_AMETHYST_BUD','Blocks.LARGE_AMETHYST_BUD','!level.hasChunkAt(sample)','mask!=selected','if(selected==0)','clearMarkers()','AmethystMarkers.lines','Setting.flag("outlines"']:
            self.assertIn(token,source)
        for token in ['getChunk(', 'sendCommand', 'getServer()', 'Files.', 'new Thread', 'setBlock(']:
            self.assertNotIn(token,source)
    def test_marker_draw_reads_only_extracted_primitives_and_not_live_world(self):
        source=(JAVA/'AmethystOverlay.java').read_text()
        for token in ['LevelExtractionEvents.END_EXTRACTION','LevelRenderEvents.COLLECT_SUBMITS','RenderStateDataKey<Frame>','mc.gui.hud.isHidden()','mc.level!=context.level()','RenderTypes.lines()','frame.epoch()!=epoch','line.x1()-camera.x','setLineWidth(2)']:
            self.assertIn(token,source)
        draw=source.split('LevelRenderEvents.COLLECT_SUBMITS.register')[1]
        for token in ['Minecraft.getInstance','getBlockState','mc.player','mc.level','observations.','enable(', 'getChunk(', 'setBlock(', 'setAlwaysOnTop','setDepth','disableDepth']:
            self.assertNotIn(token,draw)
        self.assertIn('observations.closeRendering()',(JAVA/'NovaClient.java').read_text())
    def test_list_has_captured_stale_result_guards_and_explicit_search(self):
        source=(JAVA/'ObservationScreen.java').read_text()
        for token in ['setMaxLength(64)','final var hit=','final var captured=shownResult','observations.result()==captured','prepareRemoval(member.input())','if(tab!=actionTab)return','Art: Knospen']:
            self.assertIn(token,source)
        self.assertNotIn('int index=page*rows()+row;',source)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_AMETHYST_EXPANSION_WORLD_PASS','actual submit callback writes two vertices','stale amethyst widget','all scan kinds disabled performs zero','amethyst world markers respect F1','actual dimension replacement clears all amethyst','actual disconnect clears amethyst overlay']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
