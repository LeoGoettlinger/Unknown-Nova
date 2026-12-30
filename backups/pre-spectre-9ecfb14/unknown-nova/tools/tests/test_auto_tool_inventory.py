"""Source/integrity boundaries only. JVM and actual game fixtures carry behavior evidence."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class AutoToolInventory(unittest.TestCase):
    def test_pinned_sources_and_real_settings_under_same_id(self):
        meta=json.loads((ROOT/'provenance/auto-tool-inventory-expansion.json').read_text())
        self.assertFalse(meta['all_three_clients_complete']);self.assertEqual(len(meta['new_profile_fields']),10)
        current=meta
        if meta.get('superseded_by'):
            current=json.loads((ROOT/meta['superseded_by']).read_text())
            self.assertTrue({r['path'] for r in meta['implementation_files']} <= {r['path'] for r in current['implementation_files']})
        for ref in meta['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/ref['path']).read_bytes()).hexdigest(),ref['sha256'])
        runtime=(JAVA/'UtilityModules.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in meta['new_profile_fields']:self.assertIn('"'+key+'"',profile);self.assertIn('"'+key.rsplit('.',1)[1]+'"',runtime)
        self.assertIn('considerInventory.value()',runtime);self.assertIn('nearBeds.matches(mc,bedDistance.value())',runtime)
    def test_only_shared_guarded_vanilla_swap_can_commit(self):
        controller=(JAVA/'ToolInventoryController.java').read_text();inventory=(JAVA/'InventoryModules.java').read_text()
        self.assertNotIn('handleContainerInput',controller)
        for token in ['inventory.toolSwap(','sameTool(','getDamageValue()<tool.getDamageValue()','getSelectedSlot()!=expectedSelected','first=source;anchor=destination','ToolInventoryRules.Gate','System.nanoTime()']:self.assertIn(token,controller)
        self.assertIn('ToolInventoryController.busy()',inventory)
        bridge=inventory.split('boolean toolSwap(',1)[1].split('private abstract',1)[0]
        for token in ['toolContextAllowed()','busyThisTick()','commitSwap(']:self.assertIn(token,bridge)
        shared=inventory.split('private boolean commitSwap(',1)[1].split('boolean toolContextAllowed',1)[0]
        for token in ['budget.run(','sameStack(menu.getSlot(','ContainerInput.SWAP']:self.assertIn(token,shared)
        client=(JAVA/'NovaClient.java').read_text();self.assertIn('modules.tick();utilities.afterInventoryTick(inventory);freecam.reconcile();',client)
    def test_bed_search_does_not_load_or_invent_world_state(self):
        bed=(JAVA/'ToolBedTracker.java').read_text()
        for token in ['while(lastWork<1024)','mc.level.hasChunkAt(pos)','instanceof BedBlock','ToolInventoryRules.near(','lastTick!=mc.player.tickCount']:self.assertIn(token,bed)
        self.assertNotIn('getChunk(',bed);self.assertNotIn('runCommand',bed)
    def test_actual_fixtures_are_invoked(self):
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('toolInventoryUnion();',core.split('public static void main(',1)[1])
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testAutoToolInventory();','UNKNOWN_NOVA_AUTOTOOL_INVENTORY_WORLD_PASS','authoritative server receives the first tool SWAP','removed bed invalidates cached eligibility','external source replacement cancels restore']:self.assertIn(token,world)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('all32 actual native controls',native);self.assertIn('strict29-field upgrade',native)
