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
        for token in ['registry.register(panel)','slot<36','getPlayerInfo(mc.player.getUUID())','info.getLatency()','mc.getFps()','getDefaultClockTime()','hasFixedTime()','keySprint.isDown()','elapsed.tick(counting)','VisualModules.novaHud','HudRules.panel','HudCards.draw','Setting.decimal("hud-x"','Setting.decimal("hud-y"']:
            self.assertIn(token,source)
        for token in ['.enable(','.setDown(','.respawn()','Files.','sendCommand','getChunk(','getServer(','clickSlot','new Thread']:
            self.assertNotIn(token,source)
        bootstrap=(JAVA/'NovaClient.java').read_text()
        for token in ['new UtilityHudModules(modules)','utilityHud.installHud()','utilityHud.worldChanged()']:
            self.assertIn(token,bootstrap)
    def test_current_inventory_and_profile_upgrade_are_explicit_not_auto_load(self):
        data=json.loads((ROOT/'provenance/module-worklist.json').read_text())
        self.assertEqual(len(data['implemented_canonical_ids']),54)
        self.assertEqual(len(set(data['implemented_canonical_ids'])),54)
        for id in IDS:self.assertIn(id,data['implemented_canonical_ids'])
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for id in IDS:
            for key in ['favorite.'+id,'setting.'+id+'.hud-x','setting.'+id+'.hud-y']:self.assertIn('"'+key+'"',profile)
        self.assertIn('!NEW_MODULE_FAVORITES.contains(key)',profile)
        self.assertIn('setting==null?"b:false":encode(setting.initialValue(),resourceKey(key))',profile)
    def test_native_and_real_world_fixture_scope_is_honest(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_UTILITY_MODULES_SCREEN_PASS','testUtilityModulesNoWorld(client)','phase>=50 && phase<=55','one hundred forty themed screens','exactly25 new fields']:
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
        self.assertEqual(len([n for n in mixins['client'] if not n.startswith(('Freecam','AimAssist','Fly','Combat','Fullbright','ZoomHud','RespawnScreen','ToolMining','Sprint','ComfortWeather','ComfortEffectFog','ComfortFog','ComfortActivation','AmbienceFog','AmbienceBackground'))]),7)
    def test_extension_defaults_and_exact_allowlist(self):
        runtime=(JAVA/'UtilityHudModules.java').read_text()
        expected={'inventory-summary.slot-breakdown':False,'keystrokes.movement-state':False,'session-timer.count-menus':True,'session-timer.only-focused':False,'world-clock.cycle-details':False,'fps-hud.statistics':False,'connection-hud.warning-ms':0}
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        import re
        for key,default in expected.items():
            self.assertIn('"setting.'+key+'"',profile)
            if isinstance(default,bool):self.assertRegex(runtime,r'Setting.flag\("'+key.split('.')[1]+r'","[^"]+",'+str(default).lower()+r'\)')
            else:self.assertIn('"warning-ms","Latenzwarnung ab ms (0 = aus)",0,0,5000',runtime)
        metadata=json.loads((ROOT/'provenance/module-worklist.json').read_text())['utility_extensions']
        self.assertEqual(metadata['known_additive_fields'],59)
        self.assertEqual(set(metadata['new_profile_fields']),{'setting.'+k for k in expected})
        self.assertEqual(len(re.findall(r'"(?:setting|favorite)\.[^"]+"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0])),399)
    def test_bounded_report_statistics_and_observation_only_adapters(self):
        runtime=(JAVA/'UtilityHudModules.java').read_text()
        rules=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/UtilityHudRules.java').read_text()
        for token in ['LIMIT=60','new int[LIMIT]','next=(next+1)%LIMIT','long sum=0','reports[i]>=0','size=Math.min(LIMIT,size+1)','Math.floorDiv(ticks,24000L)']:
            self.assertIn(token,rules)
        for token in ['statistics.revision()','reports.clear()','UtilityHudRules.splitInventory(counts)','mc.player.isSprinting()','mc.player.isCrouching()','mc.player.onGround()','UtilityHudRules.timerEligible','if(fixed)result.add("Zyklusphase: feste Dimension")','UtilityHudRules.latencyWarning(latency,warning.value())']:
            self.assertIn(token,runtime)
        self.assertEqual(runtime.count('getItem(slot)'),1)
        for token in ['setSprinting(', 'setShiftKeyDown(', 'setOnGround(', 'setLatency(', 'sendPing', 'System.currentTimeMillis']:
            self.assertNotIn(token,runtime)
    def test_executable_extensions_are_invoked_not_just_declared(self):
        combined=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/CombinedContracts.java').read_text()
        profiles=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        self.assertIn('utilityModuleExtensions();',combined.split('public static void main(',1)[1])
        self.assertIn('utilityExtensionUpgrade(temp);',profiles.split('public static void main(',1)[1])
        self.assertIn('mask<128',profiles)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testUtilityExtensionControls(client);','UNKNOWN_NOVA_UTILITY_EXTENSIONS_SCREEN_PASS','editor.resize(320,240)']:
            self.assertIn(token,native)
        for token in ['testUtilityExtensions();','UNKNOWN_NOVA_UTILITY_EXTENSIONS_WORLD_PASS','utilities.fpsObservations()==60','menu exclusion freezes','actual disconnect clears utility extension caches']:
            self.assertIn(token,world)
        # Disconnect assertions belong after the actual integrated world has closed.
        self.assertGreater(world.index('actual PLAY disconnect disables/clears new utility module'),world.index('world=null;context.waitTicks(2);'))
if __name__=='__main__':unittest.main()
