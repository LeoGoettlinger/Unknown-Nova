"""Finite per-module scope inventory and required production paths; not gameplay evidence."""
import hashlib,json,unittest,zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class ModuleParityAudit(unittest.TestCase):
    def test_every_registered_id_has_an_honest_status(self):
        audit=json.loads((ROOT/'provenance/module-parity-audit.json').read_text());work=json.loads((ROOT/'provenance/module-worklist.json').read_text())
        ids=[m['id'] for m in audit['modules']];self.assertEqual(len(ids),54);self.assertEqual(len(set(ids)),54);self.assertEqual(ids,work['implemented_canonical_ids'])
        self.assertEqual(sum(m['status']=='original-nova-feature' for m in audit['modules']),30)
        for module in audit['modules']:self.assertFalse(module['all_three_clients_complete']);self.assertTrue(module['scope'])
        for feature in audit['current_expansion'].values():self.assertTrue(feature['limits'])
    def test_reference_hashes_and_all_settings(self):
        audit=json.loads((ROOT/'provenance/module-parity-audit.json').read_text())
        with zipfile.ZipFile(ROOT/'donut-client-main.zip') as z:
            for f in audit['reference_files']:
                content=z.read(f['path']) if 'archive' in f else (ROOT/f['path']).read_bytes();self.assertEqual(hashlib.sha256(content).hexdigest(),f['sha256'])
        for id,filename,settings_key in [('auto-totem','TotemSequence.java','donor_settings'),('fullbright','VisualModules.java','settings')]:
            source=(JAVA/filename).read_text()
            for setting in audit['current_expansion'][id][settings_key]:self.assertIn('"'+setting+'"',source)
    def test_totem_full_states_and_owned_actions(self):
        source=(JAVA/'TotemSequence.java').read_text()
        for token in ['MAX_INVENTORY_SWAPS = 2','RETRY_COOLDOWN = 4','INVENTORY_SWAP','INVENTORY_CLOSE','HOTBAR_SWAP','HOTBAR_RETURN','reactionAt','activeMode != settings.mode.value()','isWindowActive()','client.isPaused()','needsOffhand()','return armed && !hasOffhandTotem()','reserve >= 0','slot != reserve','getCarried().isEmpty()','client.gui.screen() == openedInventory','inventory.getSelectedSlot() == totemSlot','Math.clamp(latency / 25 + 4, 10, 40)','handleContainerInput(','SWAP_ITEM_WITH_OFFHAND','budget.run(','settings.jitter.value()']:self.assertIn(token,source)
        self.assertNotIn('getServer()',source);self.assertNotIn('sendCommand',source)
        inventory=(JAVA/'InventoryModules.java').read_text();self.assertIn('sequence.options().mode.value()!=0',inventory);self.assertIn('totem.sequence.ownsInventory()',inventory)
        for f in ['InventoryModules.java','UtilityModules.java']:self.assertIn('TotemSequence.busy()',(JAVA/f).read_text())
    def test_brightness_real_bridges_and_effect_ownership(self):
        source=(JAVA/'VisualModules.java').read_text()
        for token in ['VisualRules.ramp(','levelExtractor.allChanged()','publishedMode==2','publishedMode==1||publishedMode==4','?420:1337','potion.close()','mode.value()!=publishedMode','worldChanged()']:self.assertIn(token,source)
        lease=(JAVA/'NightVisionLease.java').read_text()
        for token in ['new MobEffectInstance(effect)','effect!=owned','originalAt','player.tickCount','player.removeEffect(MobEffects.NIGHT_VISION)','player.addEffect(restore)','stillOwned(player.getEffect','effect.getAmplifier()==lastAmplifier','effect.isAmbient()==lastAmbient','effect.showIcon()==lastIcon']:self.assertIn(token,lease)
        self.assertNotIn('getServer()',lease);self.assertNotIn('.gamma().set',source)
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        for name in ['FullbrightLuminanceMixin','FullbrightEntityMixin','FullbrightEffectAccessor']:
            self.assertEqual(config['client'].count(name),1);self.assertNotIn('require=0',(JAVA/'mixin'/(name+'.java')).read_text())
        self.assertIn('lambda$static$0',(JAVA/'mixin/FullbrightLuminanceMixin.java').read_text());self.assertIn('getSkyLightLevel',(JAVA/'mixin/FullbrightEntityMixin.java').read_text())
    def test_packaging_and_executable_fixture_boundaries(self):
        audit=json.loads((ROOT/'provenance/module-parity-audit.json').read_text());self.assertEqual(len(audit['reviewed_classfiles']),8)
        verifier=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text();self.assertIn('MAX_ENTRIES=358',verifier)
        for name in audit['reviewed_classfiles']:self.assertIn(name,verifier)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeParity.java').read_text()
        for token in ['hurtServer(','displaced items conserved','carried cursor blocks','manual slot supersedes','server replacement','UNKNOWN_NOVA_TOTEM_PARITY_WORLD_PASS','UNKNOWN_NOVA_FULLBRIGHT_PARITY_WORLD_PASS']:self.assertIn(token.lower(),world.lower())
        self.assertIn('new WorldInventorySmokeParity(context,world,nova,this::check).run()',(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text())
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('testExpandedParityNoWorld(client)',native);self.assertIn('extra.size()!=12',native)
if __name__=='__main__':unittest.main()
