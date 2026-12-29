"""Source boundary checks, not game or Java execution evidence."""
from pathlib import Path
import json,re,unittest
ROOT=Path(__file__).resolve().parents[3]
FABRIC=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
IDS=['target-hud','held-cooldowns','fall-monitor','glide-hud','inventory-delta','fishing-hud']
class FieldContracts(unittest.TestCase):
    def test_six_registered_read_only_and_bounded_sources(self):
        s=(FABRIC/'FieldHudModules.java').read_text()
        for id in IDS:self.assertIn('"'+id+'"',s)
        for token in ['registry.register(panel)','mc.hitResult instanceof EntityHitResult','p.entityInteractionRange()','getCooldownPercent(main,0f)','p.fallDistance','p.isFallFlying()','p.fishing','current.getOwner()!=p','slot<36','hotbar.value()?0:9','hotbar.revision()','VisualModules.novaHud','HudCards.draw']:
            self.assertIn(token,s)
        for forbidden in ['getEntities(','getChunk(','getServer(','.setItem(','.setPos(','.setDown(','.startFallFlying(','.addCooldown(','.useItem(','.send(','.enable(','.setClipboard(', 'Files.','Socket']:
            self.assertNotIn(forbidden,s)
        bootstrap=(FABRIC/'NovaClient.java').read_text()
        for token in ['new FieldHudModules(modules)','fieldHud.installHud()','fieldHud.worldChanged()']:self.assertIn(token,bootstrap)
        self.assertLess(bootstrap.index('new FieldHudModules(modules)'),bootstrap.index('profiles = new dev.'))
    def test_exact_profile_registry_and_editor_boundaries(self):
        ids=json.loads((ROOT/'provenance/module-worklist.json').read_text())['implemented_canonical_ids']
        self.assertEqual(len(ids),54);self.assertEqual(len(set(ids)),54)
        for id in IDS:self.assertIn(id,ids)
        profile=(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        keys=re.findall(r'"((?:setting|favorite)\.[^"]+)"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]);self.assertEqual(len(keys),302);self.assertEqual(len(set(keys)),302)
        self.assertEqual(sum(any(k=='favorite.'+id or k.startswith('setting.'+id+'.') for id in IDS) for k in keys),31)
        self.assertIn('setting==null?"b:false":encode(setting.initialValue(),resourceKey(key))',profile)
        self.assertIn('MAX_CARDS=36',(CORE/'main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java').read_text())
        verifier=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text();self.assertIn('MAX_ENTRIES=374',verifier);self.assertIn("'portedModules':54",verifier)
    def test_pure_ledger_is_bounded_and_not_pickup_attribution(self):
        s=(CORE/'main/java/dev/unknownnova/core/features/combined/FieldHudRules.java').read_text()
        for token in ['LIMIT=4','slots.size()!=36 && slots.size()!=27','recent.removeFirst()','previous=Map.copyOf(now)','TreeSet<String>(previous.keySet())','changes<Long.MAX_VALUE','Inventory delta owner thread','Keine Pickup-/Verbrauchszuordnung']:
            self.assertIn(token,s)
        for forbidden in ['net.minecraft','Files.','Socket','currentTimeMillis','nanoTime']:self.assertNotIn(forbidden,s)
        layout=(FABRIC/'HudLayoutScreen.java').read_text()
        for token in ['FieldHudModules.IDS.stream()','FieldHudModules.IDS.contains(c.id)','FieldHudRules.target("minecraft:pig"','FieldHudRules.fishing(5,40,true']:
            self.assertIn(token,layout)
        self.assertNotIn('fieldHudFeatures()',layout)
    def test_combined_executable_fixtures_are_invoked(self):
        combined=(CORE/'test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('fieldRules();',combined.split('public static void main(',1)[1])
        profiles=(CORE/'test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('fieldModuleUpgrade(temp);',profiles.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_FIELD_SCREEN_PASS','testFieldModulesNoWorld(client)','phase>=65 && phase<=70','one hundred forty themed screens','Field explicit31-field upgrade','HudLayoutScreen.IDS.size()+" sample cards']:
            self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_FIELD_WORLD_PASS','testFieldHudModules();','field-server-fixture-glide-observation','internal same-type move is not an inventory delta','all six field instruments produce zero inventory clicks','actual PLAY disconnect disables/clears field instrument']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
