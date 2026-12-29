"""Source/integrity checks; JVM and native/world tests are behavioral evidence."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class OffhandPolicies(unittest.TestCase):
    def test_identity_and_pinned_integrity(self):
        meta=json.loads((ROOT/'provenance/offhand-policy-expansion.json').read_text())
        self.assertFalse(meta['all_three_clients_complete']);self.assertEqual(len(meta['six_feature_areas']),6);self.assertEqual(len(meta['new_profile_fields']),8)
        current=json.loads((ROOT/meta['superseded_by']).read_text()) if meta.get('superseded_by') else meta
        for ref in meta['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/ref['path']).read_bytes()).hexdigest(),ref['sha256'])
        code=(JAVA/'InventoryModules.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in meta['new_profile_fields']:self.assertIn('"'+key+'"',profile);self.assertIn('"'+key.rsplit('.',1)[1]+'"',code)
        self.assertEqual(code.count('handleContainerInput('),1)
        for token in ['setHealth(','.setItem(','.setCarried(','ContainerInput.PICKUP','setSelectedSlot(','sendCommand','getServer()']:self.assertNotIn(token,code)
    def test_real_context_lease_and_priority(self):
        code=(JAVA/'InventoryModules.java').read_text()
        for token in ['InventoryRules.wantsTotem(','InventoryRules.offhandChoice(','policyPlayer.getAbsorptionAmount()','policyPlayer.isFallFlying()','EquipmentSlot.HEAD','ItemTags.SWORDS','ItemTags.AXES','!sameStack(inventory.getItem(lease),original)','!sameStack(offhand,leasedTotem)','inventory.getSelectedSlot()!=leaseSelected','!revisions.equals(policyRevisions)','pendingFrom=src.copy();pendingTo=dst.copy()','policyPlayer.isCreative()','preferred.value()==0','Math.max(1,returnDelay.value())','lease=from;leaseSelected=inventory.getSelectedSlot()'] :self.assertIn(token,code)
        self.assertLess(code.index('if(sequence.options().mode.value()!=0)'),code.index('if(policy.value()!=0)'))
    def test_executable_fixtures(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text();self.assertIn('new WorldInventorySmokeOffhand(context,world,nova,this::check).run();',world)
        fixture=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeOffhand.java').read_text()
        for token in ['UNKNOWN_NOVA_OFFHAND_POLICY_WORLD_PASS','health(10,1)','health(10,0)','ServerPlayer::startFallFlying','source replacement/manual selection/GUI/settings ABA','renewed danger interrupts','preserves exact original wear/name','original empty offhand','exact profile','p.isAlive()']:self.assertIn(token,fixture)
        for token in ['modules.tick(','registry().tick(','handleContainerInput','.setCarried(']:self.assertNotIn(token,fixture)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('UNKNOWN_NOVA_OFFHAND_POLICY_SCREEN_PASS',native);self.assertIn('offhandFields.size()!=8',native)
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('offhandUpgrade(temp);',core)
