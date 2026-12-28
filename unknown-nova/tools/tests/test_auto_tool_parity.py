"""Source integrity/registration boundaries. Java/game tests carry behavioral evidence."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class AutoToolParity(unittest.TestCase):
    def test_donor_files_are_pinned_and_all_settings_use_existing_id(self):
        meta=json.loads((ROOT/'provenance/auto-tool-expansion.json').read_text())
        self.assertFalse(meta['all_three_clients_complete'])
        for ref in meta['reference_files']+meta['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/ref['path']).read_bytes()).hexdigest(),ref['sha256'])
        self.assertEqual(len(meta['implementation_files']),10)
        self.assertIn('not new success evidence',meta['evidence']['core']['final_core_job'])
        runtime=(JAVA/'UtilityModules.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        self.assertEqual(len(meta['new_profile_fields']),19)
        for key in meta['new_profile_fields']:self.assertIn('"'+key+'"',profile);self.assertIn('"'+key.rsplit('.',1)[1]+'"',runtime)
        self.assertIn('registry.register(autoTool)',runtime)
        self.assertIn('resourceKey(entry.getKey())',profile)
        self.assertIn('Registry-ID-Profiltyp erwartet',profile)
    def test_scoring_filters_and_action_hook_are_not_placeholder_settings(self):
        runtime=(JAVA/'UtilityModules.java').read_text()
        for token in ['ToolRules.meteor(','ToolRules.liquid(','ToolRules.silkAllows(','ToolRules.member(','ToolRules.protectedTool(','timing.ready(','timing.returnReady(','entry.getKey().is(key)','stack.getEnchantments().entrySet()','pos.immutable()','player.hurtTime>0','lastCombat<40']:
            self.assertIn(token,runtime)
        mixin=(JAVA/'mixin/ToolMiningMixin.java').read_text()
        for token in ['method="startDestroyBlock"','method="continueDestroyBlock"','method="attack"','result.setReturnValue(false)','NovaRendering.noteToolCombat()']:self.assertIn(token,mixin)
        self.assertNotIn('require=0',mixin);self.assertNotIn('keyAttack.setDown',runtime)
        self.assertIn('ToolMiningMixin',json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())['client'])
    def test_legacy_and_context_ownership_remain_explicit(self):
        runtime=(JAVA/'UtilityModules.java').read_text()
        for token in ['if(mode.value()==0)return FeatureRules.toolScore','FreecamModule.active()','AnchorMacroModule.busy()','TotemSequence.busy()','lease.maySelect(current)','lease.suspend(current,restore.value()','mc.isWindowActive()','mc.isPaused()']:self.assertIn(token,runtime)
        screen=(JAVA/'ModuleSettingsScreen.java').read_text();self.assertIn('setting.id().equals("friends")?',screen);self.assertIn('ToolRules.cleanIds(text)',screen)
    def test_executable_contracts_are_called(self):
        combined=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('autoToolUnion();',combined.split('public static void main(',1)[1])
        profile=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('autoToolUpgrade(temp);',profile.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('testAutoToolNoWorld(client);',native);self.assertIn('UNKNOWN_NOVA_AUTOTOOL_SCREEN_PASS',native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testAutoToolUnion();','UNKNOWN_NOVA_AUTOTOOL_UNION_WORLD_PASS','client.gameMode.startDestroyBlock(','client.gameMode.continueDestroyBlock(','authoritative protected tool retained with exact damage']:self.assertIn(token,world)
