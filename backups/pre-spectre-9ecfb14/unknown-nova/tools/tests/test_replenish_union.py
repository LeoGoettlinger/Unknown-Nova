"""Source boundaries only; JVM/native/world runs provide behavioral evidence."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class ReplenishUnion(unittest.TestCase):
    def test_integrity_identity_and_exact_settings(self):
        meta=json.loads((ROOT/'provenance/replenish-expansion.json').read_text())
        self.assertFalse(meta['all_three_clients_complete']);self.assertEqual(len(meta['six_feature_areas']),6)
        current=json.loads((ROOT/meta['superseded_by']).read_text()) if meta.get('superseded_by') else meta
        for ref in meta['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/ref['path']).read_bytes()).hexdigest(),ref['sha256'])
        code=(JAVA/'InventoryModules.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        self.assertEqual(len(meta['new_profile_fields']),8)
        for key in meta['new_profile_fields']:self.assertIn('"'+key+'"',profile);self.assertIn('"'+key.rsplit('.',1)[1]+'"',code)
        self.assertEqual(code.count('handleContainerInput('),1)
        for token in ['ContainerInput.PICKUP','.setItem(','.setCarried(','setSelectedSlot(','sendCommand'] :self.assertNotIn(token,code)
    def test_guarded_semantics_and_lifecycle(self):
        code=(JAVA/'InventoryModules.java').read_text()
        for token in ['new ItemStack[10]','sameEnchantments.value()','DataComponents.ENCHANTMENTS','a.setDamageValue(0);b.setDamageValue(0)','context().retainTemplates(manualInventoryKey())','registry.state("auto-totem")==ModuleRegistry.State.ENABLED','Setting::revision','!stamp.equals(revisions)','!sameStack(source,pendingSource)','!sameStack(destination,pendingTarget)','System.nanoTime()/1_000_000','InventoryRules.refillSource(','templates[action.source()]=ItemStack.EMPTY','i==inventory.getSelectedSlot()','ToolRules.member(']:self.assertIn(token,code)
        core=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/InventoryRules.java').read_text();self.assertIn('hotbar && current==0?2:1',core)
    def test_all_executable_fixtures_are_wired(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text();self.assertIn('new WorldInventorySmokeReplenish(context,world,nova,this::check).run();',world)
        fixture=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeReplenish.java').read_text()
        for token in ['UNKNOWN_NOVA_REPLENISH_UNION_WORLD_PASS','runOnServer','getCarried().isEmpty()','ignoring enchantments never ignores custom-name','selected hotbar reserve is never stolen','filter ABA invalidates','threshold zero does not refill','stable candidate delay','exact profile bytes']:self.assertIn(token,fixture)
        for token in ['modules.tick(','modules().tick(','handleContainerInput','.setCarried(']:self.assertNotIn(token,fixture)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('UNKNOWN_NOVA_REPLENISH_UNION_SCREEN_PASS',native);self.assertIn('definition.settings().size()!=13',native)
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('replenishUpgrade(temp);',core)
