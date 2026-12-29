"""Structural boundaries only; JVM/game evidence must come from the executable combined tests."""
from pathlib import Path
import json
import re
import unittest
ROOT=Path(__file__).resolve().parents[3]
FABRIC=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
IDS=['item-counter','experience-hud','weather-hud','mount-hud','bow-charge','movement-odometer']
class AdventureContracts(unittest.TestCase):
    def test_distinct_registered_and_read_only(self):
        runtime=(FABRIC/'AdventureHudModules.java').read_text()
        for id in IDS:self.assertIn('"'+id+'"',runtime)
        for token in ['registry.register(panel)','slot<36','getOffhandItem()','getTicksUsingItem()','getVehicle()','getRainLevel(1f)','experienceProgress','isPassenger()','maxStep.revision()','VisualModules.novaHud','HudCards.draw','clear();active=true','active=false;clear()']:
            self.assertIn(token,runtime)
        for token in ['.enable(','.setDown(','.setItem(','.setPos(','.releaseUsingItem(','.startUsingItem(','sendCommand','getChunk(','getServer(','getEntities(','Files.','new Thread','setClipboard','Socket']:
            self.assertNotIn(token,runtime)
        bootstrap=(FABRIC/'NovaClient.java').read_text()
        self.assertLess(bootstrap.index('new AdventureHudModules(modules)'),bootstrap.index('profiles = new dev.'))
        for token in ['adventureHud.installHud()','adventureHud.worldChanged()']:self.assertIn(token,bootstrap)
    def test_exact_profile_and_canonical_boundary(self):
        ids=json.loads((ROOT/'provenance/module-worklist.json').read_text())['implemented_canonical_ids']
        self.assertEqual(len(ids),54);self.assertEqual(len(set(ids)),54)
        for id in IDS:self.assertIn(id,ids)
        profile=(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        keys=re.findall(r'"(?:setting|favorite)\.[^"]+"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0])
        self.assertEqual(len(keys),294);self.assertEqual(len(set(keys)),294)
        self.assertEqual(sum(any('"'+prefix+id+'.' in k or k=='"favorite.'+id+'"' for id in IDS for prefix in ['setting.']) for k in keys),31)
        self.assertIn('setting==null?"b:false":encode(setting.initialValue(),resourceKey(key))',profile)
        verifier=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text();self.assertIn('MAX_ENTRIES=374',verifier);self.assertIn("'portedModules':54",verifier)
    def test_layout_has_disclosed_samples_not_runtime_reads(self):
        layout=(FABRIC/'HudLayoutScreen.java').read_text()
        for token in ['AdventureHudModules.IDS.stream()','AdventureHudModules.IDS.contains(c.id)','· MUSTER','AdventureHudRules.experience(12,.5,31','AdventureHudRules.bow(12','new AdventureHudRules.Odometer().lines()']:
            self.assertIn(token,layout)
        self.assertNotIn('adventureHudFeatures()',layout)
        tools=(CORE/'main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java').read_text();self.assertIn('MAX_CARDS=36',tools)
        alignment=(CORE/'main/java/dev/unknownnova/core/features/combined/HudAlignment.java').read_text();self.assertIn('MAX_ANCHORS=HudLayoutTools.MAX_CARDS-1',alignment)
    def test_combined_tests_are_invoked(self):
        rules=(CORE/'main/java/dev/unknownnova/core/features/combined/AdventureHudRules.java').read_text()
        for token in ['counts.size()!=36','MAX_DISTANCE=1_000_000_000d','step>limit','if(!eligible){anchored=false','Double.isFinite','Odometer owner thread']:
            self.assertIn(token,rules)
        combined=(CORE/'test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('adventureRules();',combined.split('public static void main(',1)[1])
        profiles=(CORE/'test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('adventureModuleUpgrade(temp);',profiles.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_ADVENTURE_SCREEN_PASS','testAdventureModulesNoWorld(client)','phase>=59 && phase<=64','one hundred forty themed screens','size()!=36']:
            self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_ADVENTURE_WORLD_PASS','testAdventureHudModules();','ride @a[limit=1] mount','ride @a[limit=1] dismount','actual PLAY disconnect disables/clears adventure instrument','six passive instruments never create inventory clicks','six adventure cards inherit F1 gate','large position correction rejected','odometer reset is explicit disable/re-enable']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
