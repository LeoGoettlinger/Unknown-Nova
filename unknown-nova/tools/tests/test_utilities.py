"""Utility action source gates; actual native/real-world checks are separate evidence."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class UtilitySafetyContracts(unittest.TestCase):
    def test_tool_checks_real_hit_context_loaded_reach_and_manual_lease(self):
        module=(JAVA/'UtilityModules.java').read_text().split('private final class AutoTool')[1].split('private final class AutoRespawn')[0]
        for token in ['HitResult.Type.BLOCK','FeatureRules.toolContext','player.isUsingItem()','player.isPassenger()','mc.isWindowActive()','mc.isPaused()','!mc.level.hasChunkAt(pos)','FeatureRules.toolTarget','player.blockInteractionRange()','lease.suspend','release(false)','inventory.setSelectedSlot(best)']:
            self.assertIn(token,module)
        self.assertLess(module.index('!mc.level.hasChunkAt(pos)'),module.index('mc.level.getBlockState(pos)'))
        for token in ['getChunk(', 'sendCommand','Serverbound','startDestroyBlock','destroyBlock(','setDamageValue','setItem(']:
            self.assertNotIn(token,module)
    def test_respawn_gate_identity_and_focus_do_not_guess_hardcore(self):
        module=(JAVA/'UtilityModules.java').read_text().split('private final class AutoRespawn')[1].split('private static final class Outline')[0]
        for token in ['FeatureRules.respawnContext','getLevelData().isHardcore()','mc.isWindowActive()','gate.tick(mc.player,','mc.player.respawn()','gate.reset()']:
            self.assertIn(token,module)
        rules=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/FeatureRules.java').read_text()
        for token in ['player!=owner','if(sent)return false','!eligible || next==null','keep=yielded && attackHeld','damage>=maxDamage']:
            self.assertIn(token,rules)
    def test_shared_world_uses_actual_held_input_death_and_server_confirmation(self):
        source=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_TOOL_LEASE_WORLD_PASS','UNKNOWN_NOVA_RESPAWN_WORLD_PASS','context.getInput().holdKey(options->options.keyAttack)','world.getServer().runCommand("kill @a")','manual yield survives temporary missed target','server independently confirms actual successful respawn']:
            self.assertIn(token,source)
        self.assertNotIn('nova.utilityFeatures().onTick(',source)
        release=source.split('private void toolRelease')[1].split('private void testUtilityTools')[0]
        self.assertIn('context.waitTicks(2)',release)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_UTILITY_SETTINGS_SCREEN_PASS',native)
        self.assertIn('one hundred twenty-three themed screens',native)
if __name__=='__main__':unittest.main()
