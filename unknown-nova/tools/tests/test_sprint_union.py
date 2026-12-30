"""Pinned source/required-path checks, not JVM or game acceptance."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class SprintUnion(unittest.TestCase):
    def test_pinned_sources_and_settings_have_one_existing_identity(self):
        meta=json.loads((ROOT/'provenance/sprint-expansion.json').read_text());self.assertFalse(meta['all_three_clients_complete']);self.assertEqual(len(meta['new_profile_fields']),10)
        current=json.loads((ROOT/meta['superseded_by']).read_text()) if meta.get('superseded_by') else meta
        for ref in meta['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/ref['path']).read_bytes()).hexdigest(),ref['sha256'])
        runtime=(JAVA/'SprintModule.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in meta['new_profile_fields']:self.assertIn('"'+key+'"',profile);self.assertIn('"'+key.rsplit('.',1)[1]+'"',runtime)
        self.assertIn('registry.register(sprint);',(JAVA/'UtilityModules.java').read_text());self.assertIn('FeatureRules.sprint(',runtime)
    def test_required_hooks_act_on_real_vanilla_paths(self):
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        for name in ['SprintMovementMixin','SprintJumpMixin','SprintAttackMixin','SprintActionMixin','ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin']:
            self.assertEqual(config['client'].count(name),1);s=(JAVA/'mixin'/f'{name}.java').read_text();self.assertIn('require=1',s);self.assertNotIn('require=0',s)
        action=(JAVA/'mixin/SprintActionMixin.java').read_text();self.assertIn('finally{SprintModule.afterAttack(',action);self.assertIn('original.call(player,entity)',action)
        attack=(JAVA/'mixin/SprintAttackMixin.java').read_text();self.assertIn('causeExtraKnockback',attack);self.assertIn('setDeltaMovement',attack);self.assertIn('setSprinting',attack)
    def test_lifecycle_ownership_and_server_isolation_are_explicit(self):
        runtime=(JAVA/'SprintModule.java').read_text()
        for token in ['target==s.mc.player','attacker!=s.mc.player','player==mc.player','!mc.options.keySprint.isDown()','!player.isPassenger()','mc.isWindowActive()','mc.isPaused()','STOP_SPRINTING','START_SPRINTING','s.desired()']:self.assertIn(token,runtime)
        for token in ['keySprint.setDown','player.setYRot(','player.setFoodLevel(','removeEffect(']:self.assertNotIn(token,runtime)
    def test_fixtures_are_called_and_report_exact_scope(self):
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('sprintUnion();',core.split('public static void main(',1)[1])
        profile=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('sprintUpgrade(temp);',profile.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('testSprintNoWorld(client);',native);self.assertIn('UNKNOWN_NOVA_SPRINT_SCREEN_PASS',native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text();self.assertIn('new WorldInventorySmokeSprint(context,world,nova,this::check).run();',world)
        fixture=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeSprint.java').read_text()
        for token in ['UNKNOWN_NOVA_SPRINT_WORLD_PASS','causeExtraKnockback','canStartSprinting','shouldStopRunSprinting','jumpFromGround','authoritative server damage','actual gameMode attack','combined attack reaches authoritative server']:self.assertIn(token,fixture)
