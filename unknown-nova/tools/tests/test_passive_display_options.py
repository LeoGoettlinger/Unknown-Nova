"""Source integration boundaries; these tests do not execute Minecraft or Java."""
import json
import re
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT / 'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE = ROOT / 'unknown-nova/core/src/main/java/dev/unknownnova/core'
KEYS = {'setting.status-hud.health-warning-percent', 'setting.status-hud.effect-category',
        'setting.status-hud.attack-cooldown', 'setting.tnt-timer.proximity-warning',
        'setting.break-progress.target-details', 'setting.world-info.chunk-details'}
class PassiveDisplayOptionsContracts(unittest.TestCase):
    def test_six_typed_defaults_and_exact_additive_inventory(self):
        telemetry = (JAVA / 'TelemetryModules.java').read_text()
        view = (JAVA / 'ViewModules.java').read_text()
        for setting, maximum in [('health-warning-percent', 100), ('effect-category', 3), ('proximity-warning', 128)]:
            self.assertRegex(telemetry, r'Setting.integer\("' + setting + r'","[^"]+",0,0,' + str(maximum) + r'\)')
        for setting in ['attack-cooldown', 'target-details']:
            self.assertRegex(telemetry, r'Setting.flag\("' + setting + r'","[^"]+",false\)')
        self.assertRegex(view, r'Setting.flag\("chunk-details","[^"]+",false\)')
        profile = (CORE / 'profiles/ProfileManager.java').read_text().split('ADDITIVE_KEYS=Set.of(', 1)[1].split(');', 1)[0]
        actual = re.findall(r'"((?:setting|favorite)\.[^"]+)"', profile)
        self.assertEqual(len(actual),399)
        self.assertEqual(len(set(actual)),399)
        self.assertTrue(KEYS <= set(actual))
        metadata = json.loads((ROOT / 'provenance/module-worklist.json').read_text())['passive_display_options']
        self.assertEqual(metadata['known_additive_fields'], 65)
        self.assertEqual(set(metadata['new_profile_fields']), KEYS)

    def test_passive_bounded_adapters_no_new_hooks_or_actions(self):
        telemetry = (JAVA / 'TelemetryModules.java').read_text()
        for token in ['HudRules.healthWarning(p.getHealth(),p.getMaxHealth()', 'getAttackStrengthScale(0f)',
                      'HudRules.acceptEffect(switch(', 'HudRules.effectFilter(', 'HudRules.proximityWarning(sample.distanceSquared()',
                      'reads<ENTITY_BUDGET', 'mc.level.hasChunkAt(pos)', 'ViewRules.targetContext(',
                      'Blickziel, kein bestätigter Abbaublock', 'stage=-1;lines=List.of();']:
            self.assertIn(token, telemetry)
        for forbidden in ['.attack(', '.swing(', 'resetAttackStrengthTicker', '.setHealth(', '.setFuse(',
                          'setDestroy', 'continueDestroyBlock', '.getChunk(', '.send(', 'Files.', 'Socket']:
            self.assertNotIn(forbidden, telemetry)
        self.assertEqual(telemetry.count('entitiesForRendering()'), 1)
        view = (JAVA / 'ViewModules.java').read_text()
        self.assertIn('if(chunkDetails.value())result.addAll(ViewRules.chunkLines(pos.getX(),pos.getY(),pos.getZ()))', view)
        self.assertEqual(len([n for n in json.loads((ROOT / 'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())['client'] if not n.startswith(('Freecam','AimAssist','Fly','Combat','Fullbright','ZoomHud','RespawnScreen','ToolMining','Sprint','ComfortWeather','ComfortEffectFog','ComfortFog','ComfortActivation','AmbienceFog','AmbienceBackground'))]), 7)

    def test_policies_and_executable_contracts_are_invoked(self):
        rules = (CORE / 'features/combined/HudRules.java').read_text()
        coordinates = (CORE / 'features/combined/ViewRules.java').read_text()
        for token in ['percent>0', 'Double.isFinite(health)', 'health/maximum<=percent/100d',
                      'filter>3', 'blocks>128', 'distanceSquared<=(double)blocks*blocks', 'Math.floor(strength*100)']:
            self.assertIn(token, rules)
        for token in ['Math.floorDiv(x,16)', 'Math.floorDiv(y,16)', 'Math.floorMod(z,16)']:
            self.assertIn(token, coordinates)
        tests = ROOT / 'unknown-nova/core/src/test/java/dev/unknownnova/core'
        pure = (tests / 'ViewContracts.java').read_text()
        profiles = (tests / 'ProfileContracts.java').read_text()
        self.assertIn('passiveDisplayOptions();', pure.split('public static void main(', 1)[1])
        self.assertIn('passiveDisplayUpgrade(temp);', profiles.split('public static void main(', 1)[1])
        for token in ['mask<64', 'Arrays.equals(live,f.manager.snapshot())', 'store.read("old")']:
            self.assertIn(token, profiles)
        for token in ['Integer.MIN_VALUE', 'random.nextInt()', 'HudRules.acceptEffect(category,filter)']:
            self.assertIn(token, pure)

    def test_native_world_calls_and_restoration_are_present_not_runtime_proof(self):
        native = (ROOT / 'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world = (ROOT / 'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testGameplayOptions(client);', 'checkedControls!=15', 'upgrade.additions().size()!=6',
                      'UNKNOWN_NOVA_PASSIVE_DISPLAY_OPTIONS_SCREEN_PASS']:
            self.assertIn(token, native)
        for marker in ['PASSIVE_STATUS', 'CHUNK_DETAILS', 'TNT_PROXIMITY', 'BREAK_TARGET_DETAILS']:
            self.assertIn('UNKNOWN_NOVA_' + marker + '_WORLD_PASS', world)
        for token in ['testPassiveStatusOptions();', 'actual passive six-field upgrade saves built-in defaults',
                      'passiveDisplayCoverage==127', 'UNKNOWN_NOVA_PASSIVE_DISPLAY_OPTIONS_WORLD_PASS', 'empty category retains explicit label',
                      'effect clear @a minecraft:weakness', 'removeEffect(net.minecraft.world.effect.MobEffects.GLOWING)',
                      'proximity reuses bounded sample, no second scan', 'zero health warning leaves ordinary row']:
            self.assertIn(token, world)
        helper = world.split('private void testPassiveStatusOptions()', 1)[1].split('private void testEquipmentAndUrgency()', 1)[0]
        self.assertNotIn('profileFeatures().apply(', helper)  # must not bypass the active-module load gate
        self.assertIn('encoded=before.get("setting.status-hud."+id)', helper)

if __name__ == '__main__':
    unittest.main()
