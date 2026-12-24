"""Own six-module wiring/boundaries; executable evidence comes from exact CI."""
from pathlib import Path
import json
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
IDS=['inventory-summary','keystrokes','session-timer','world-clock','fps-hud','connection-hud']
class UtilityModuleContracts(unittest.TestCase):
    def test_six_distinct_runtime_modules_default_off_and_bounded_read_only(self):
        source=(JAVA/'UtilityHudModules.java').read_text()
        for id in IDS:self.assertIn('"'+id+'"',source)
        for token in ['registry.register(panel)','slot<36','getPlayerInfo(mc.player.getUUID())','info.getLatency()','mc.getFps()','getDefaultClockTime()','hasFixedTime()','keySprint.isDown()','elapsed.tick(!mc.isPaused())','VisualModules.novaHud','HudRules.panel','HudCards.draw','Setting.decimal("hud-x"','Setting.decimal("hud-y"']:
            self.assertIn(token,source)
        for token in ['.enable(','.setDown(','.respawn()','Files.','sendCommand','getChunk(','getServer(','clickSlot','new Thread']:
            self.assertNotIn(token,source)
        bootstrap=(JAVA/'NovaClient.java').read_text()
        for token in ['new UtilityHudModules(modules)','utilityHud.installHud()','utilityHud.worldChanged()']:
            self.assertIn(token,bootstrap)
    def test_current_inventory_and_profile_upgrade_are_explicit_not_auto_load(self):
        data=json.loads((ROOT/'provenance/module-worklist.json').read_text())
        self.assertEqual(len(data['implemented_canonical_ids']),25)
        self.assertEqual(len(set(data['implemented_canonical_ids'])),25)
        for id in IDS:self.assertIn(id,data['implemented_canonical_ids'])
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for id in IDS:
            for key in ['favorite.'+id,'setting.'+id+'.hud-x','setting.'+id+'.hud-y']:self.assertIn('"'+key+'"',profile)
        self.assertIn('!NEW_MODULE_FAVORITES.contains(key)',profile)
        self.assertIn('setting==null?"b:false":encode(setting.initialValue())',profile)
    def test_native_and_real_world_fixture_scope_is_honest(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_UTILITY_MODULES_SCREEN_PASS','testUtilityModulesNoWorld(client)','phase>=50 && phase<=55','fifty-seven themed screens','exactly18 new fields']:
            self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_SIX_UTILITY_MODULES_WORLD_PASS','testSixUtilityModules();','reads exactly own36 slots','rather than camera-only time override','existing Nova HUD privacy gate','actual PLAY disconnect disables/clears new utility module']:
            self.assertIn(token,world)
    def test_no_new_mixin_or_dependency_and_pure_rules(self):
        rules=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/UtilityHudRules.java').read_text()
        for token in ['counts.size()!=36','Math.floorMod(ticks,24000L)','previous && eligible','System::nanoTime','Integer value','mask>127']:
            self.assertIn(token,rules)
        for token in ['Minecraft','Files.','Socket','currentTimeMillis']:
            self.assertNotIn(token,rules)
        mixins=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(len(mixins['client']),7)
if __name__=='__main__':unittest.main()
