"""Source boundaries; real SWAP/server-state evidence belongs to the disposable world fixture."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core'

class ReplenishModeContracts(unittest.TestCase):
    def test_one_coordinator_and_bounded_transient_exact_templates(self):
        code=(JAVA/'InventoryModules.java').read_text()
        for key in ['empty-hotbar','offhand-stacks']:
            self.assertRegex(code,r'Setting\.flag\("'+key+r'","[^"]+",false\)')
        for token in ['new ItemStack[10]','stack.copyWithCount(1)','java.util.Arrays.fill(templates,ItemStack.EMPTY)','context().retainTemplates(manualInventoryKey())','mc.options.keyDrop.isDown()','mc.options.keySwapOffhand.isDown()','if(skipSelected.value()','if(action==null && (offhand.value() || emptyOffhand.value()))','new InventoryRules.Swap(from,40)','!stack.isEmpty())templates[slot]=!excluded(stack)']:
            self.assertIn(token,code)
        self.assertEqual(code.count('handleContainerInput('),1)
        self.assertLess(code.index('registry.register(totem=new AutoTotem())'),code.index('registry.register(replenish)'))
        for token in ['Files.','setSelectedSlot(','.setItem(','.setCarried(','ContainerInput.PICKUP','getServer()', 'sendCommand']:
            self.assertNotIn(token,code)
        self.assertIn('public void onDisable(){forget();player=null;interrupt();super.onDisable();}',code)

    def test_exact_profile_upgrade_and_core_manual_context_policy(self):
        manager=(CORE/'profiles/ProfileManager.java').read_text()
        for key in ['empty-hotbar','offhand-stacks']:
            self.assertIn('"setting.auto-replenish.'+key+'"',manager)
        for token in ['incoming.keySet().equals(expected.keySet())','setting.initialValue()','!ADDITIVE_KEYS.containsAll(missing)']:
            self.assertIn(token,manager)
        model=(CORE/'features/combined/InventoryRules.java').read_text()
        self.assertIn('!manualInventoryKey',model)
        retain=model.split('public boolean retainTemplates(')[1].split('public boolean allowed()')[0]
        self.assertNotIn('!usingItem',retain)
        self.assertIn('replenishSource(1,templateMax,threshold,compatible,counts)',model)
        profiles=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        self.assertIn('optional.size()==34',profiles)
        self.assertIn('refillKeys=List.of(',profiles)

    def test_real_native_and_world_fixture_cover_refill_not_only_planning(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_REPLENISH_MODES_SCREEN_PASS','Replenish upgrade default must stay false','explicit 34-field']:
            self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testReplenishModes();','UNKNOWN_NOVA_REPLENISH_MODES_WORLD_PASS','server accepts offhand refill','all128 post-fixture items conserved','unobserved empty hotbar and empty offhand never infer','selected empty hotbar remains protected','GUI-cleared slot cannot resurrect','GUI fixture observes authoritative empty slot before close','held use suppresses refill','actual held drop input clears','observed nonstackable replacement cancels','actual dimension replacement clears refill templates','Auto Totem priority prevents any stale competing offhand refill','actual explicit refill upgrade writes built-in false']:
            self.assertIn(token,world)

if __name__=='__main__':unittest.main()
