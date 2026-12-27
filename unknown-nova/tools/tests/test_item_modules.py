"""Current six-module wiring/schema contracts, not Java or runtime execution evidence."""
from pathlib import Path
import json,re,unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
IDS=['food-info','enchantment-hud','container-summary','ammo-reserve','item-use-hud','chunk-position']
class ItemModuleContracts(unittest.TestCase):
    def test_six_new_registrations_and_bounded_own_data(self):
        source=(JAVA/'ItemHudModules.java').read_text()
        for id in IDS:self.assertIn('"'+id+'"',source)
        for token in ['registry.register(panel)','DataComponents.FOOD','DataComponents.ENCHANTMENTS','DataComponents.STORED_ENCHANTMENTS','DataComponents.CONTAINER','contents.copyInto(copy)','i<27','entries>32','flag.value()?37:36','getTicksUsingItem()','use.getUseDuration(p)','p.blockPosition()','VisualModules.novaHud','HudCards.draw','Setting.decimal("hud-x"']:self.assertIn(token,source)
        for token in ['.enable(','.setItem(','.setDown(','.setPos(','.setClipboard(','.getChunk(','.getEntities(','.sendCommand(','Files.']:self.assertNotIn(token,source)
        boot=(JAVA/'NovaClient.java').read_text()
        for token in ['new ItemHudModules(modules)','itemHud.installHud()','itemHud.worldChanged()']:self.assertIn(token,boot)
    def test_current_registry_schema_and_hud_samples(self):
        work=json.loads((ROOT/'provenance/module-worklist.json').read_text());self.assertEqual(len(work['implemented_canonical_ids']),43)
        for id in IDS:self.assertIn(id,work['implemented_canonical_ids'])
        profile=(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]);self.assertEqual(len(keys),151);self.assertEqual(len(set(keys)),151)
        for id in IDS:
            for key in ['favorite.'+id,'setting.'+id+'.hud-x','setting.'+id+'.hud-y']:self.assertIn(key,keys)
        layout=(JAVA/'HudLayoutScreen.java').read_text()
        for token in ['ItemHudModules.IDS.stream()','ItemHudRules.sample','ItemHudModules.IDS.contains(c.id)']:self.assertIn(token,layout)
        self.assertIn('MAX_CARDS=30',(CORE/'main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java').read_text())
    def test_pure_rules_and_explicit_profile_upgrade_invoked(self):
        text=(CORE/'main/java/dev/unknownnova/core/features/combined/ItemHudRules.java').read_text()
        for token in ['sampled.size()>32','rows>6','slots.size()!=27','limit(4)','37L*Integer.MAX_VALUE','Math.max(0L,(long)duration-elapsed)','Math.floorDiv(x,16)','Math.floorMod(x,16)','Math.floorDiv(cx,32)','List.copyOf(lines)']:self.assertIn(token,text)
        for token in ['net.minecraft','Files.','Socket','System.']:self.assertNotIn(token,text)
        combined=(CORE/'test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('itemHudRules();',combined.split('public static void main(',1)[1])
        profiles=(CORE/'test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('itemModuleUpgrade(temp);',profiles.split('public static void main(',1)[1]);self.assertIn('review.additions().size()==24',profiles)
    def test_executable_native_world_and_archive_boundaries(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testItemModulesNoWorld(client)','phase>=122 && phase<=127','UNKNOWN_NOVA_ITEM_MODULES_SCREEN_PASS','one hundred twenty-nine themed screens','actual forty-three-feature bootstrap','Item explicit24-field upgrade']:self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testSixItemModules();','UNKNOWN_NOVA_ITEM_MODULES_WORLD_PASS','food module matches received bread component','enchantment module bounds one own hand','never traverses nested diamonds','ammo optional offhand exclusion uses36 reads','item-use module observes manual shield hold','chunk module matches own negative-safe arithmetic','six new modules inherit actual F1 suppression','actual disconnect clears new item module']:self.assertIn(token,world)
        self.assertIn('clicks==nova.inventoryFeatures().attempts()',world)
        self.assertNotIn('clicks==attempts() && clipboard.equals(client.keyboardHandler.getClipboard()),"six item modules',world)
        verify=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        for token in ['MAX_ENTRIES=320','ItemHudRules.class','ItemHudModules.class',"'portedModules':43"]:self.assertIn(token,verify)
if __name__=='__main__':unittest.main()
