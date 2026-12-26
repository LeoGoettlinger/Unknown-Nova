"""Structural checks only; exact JVM/native/world execution is separately recorded."""
from pathlib import Path
import re,json,unittest
ROOT=Path(__file__).resolve().parents[3]
FABRIC=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
IDS=['target-hud','held-cooldowns','fall-monitor','glide-hud','inventory-delta','fishing-hud']
class FieldSessionContracts(unittest.TestCase):
    def test_six_opt_in_summaries_no_new_modules_or_actions(self):
        s=(FABRIC/'FieldHudModules.java').read_text()
        self.assertIn('Setting.flag("session-summary","Lokale Sitzungsstatistik sammeln",false)',s)
        for token in ['summary.revision()','sessions.target(e,distance)','sessions.cooldown(0,Double.isFinite(fraction)','sessions.fall(!p.onGround()','sessions.glide(true','sessions.inventory(entry.getKey()','sessions.fishing(current','sessions.clear(definition.id())','sessions.gap(definition.id())']:
            self.assertIn(token,s)
        for token in ['.setDown(','.setItem(','.attack(','.useItem(','.send(','.setClipboard(','.getEntities(']:self.assertNotIn(token,s)
        data=json.loads((ROOT/'provenance/module-worklist.json').read_text());self.assertEqual(len(data['implemented_canonical_ids']),37)
        profile=(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text().split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]
        keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',profile);self.assertEqual(len(keys),127);self.assertEqual(len(set(keys)),127)
        for id in IDS:self.assertIn('setting.'+id+'.session-summary',keys)
    def test_bounded_owner_thread_models_and_coherent_inventory(self):
        s=(CORE/'main/java/dev/unknownnova/core/features/combined/FieldSessions.java').read_text()
        for token in ['inventory.size()==64','Long.MAX_VALUE','Field sessions owner thread','step>8','1_000_000_000d','List.copyOf(lines)','cast=null','target=null']:
            self.assertIn(token,s)
        for token in ['net.minecraft','Files.','Socket','currentTimeMillis','UUID']:self.assertNotIn(token,s)
        delta=(CORE/'main/java/dev/unknownnova/core/features/combined/FieldHudRules.java').read_text()
        self.assertIn('deltas=Map.copyOf(observed)',delta);self.assertIn('public Map<String,Long> deltas()',delta)
        self.assertIn('new TreeMap<>(changes.deltas()).entrySet()',(FABRIC/'FieldHudModules.java').read_text())
        verifier=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text();self.assertIn('MAX_ENTRIES=320',verifier)
    def test_details_are_shared_frozen_read_only_not_export(self):
        settings=(FABRIC/'ModuleSettingsScreen.java').read_text();self.assertIn('FieldHudModules.forRegistry(registry)!=null',settings);self.assertIn('Sitzungsdaten ansehen',settings)
        review=(FABRIC/'ValueReviewScreen.java').read_text().split('static ValueReviewScreen fieldSession(',1)[1].split('static ValueReviewScreen hudPosition(',1)[0]
        self.assertIn('null,()->true,()->false,null',review);self.assertNotIn('Clipboard',review)
        bootstrap=(FABRIC/'NovaClient.java').read_text();self.assertIn('fieldHud.closeSessions()',bootstrap)
        preview=(FABRIC/'HudLayoutScreen.java').read_text();self.assertIn('Sitzung: MUSTER · keine Live-Beobachtung',preview)
    def test_combined_tests_and_six_native_reviews_are_invoked(self):
        combined=(CORE/'test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('fieldSessions();',combined.split('public static void main(',1)[1])
        profile=(CORE/'test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('fieldSessionUpgrade(temp);',profile.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['phase>=71 && phase<=76','UNKNOWN_NOVA_FIELD_SESSIONS_SCREEN_PASS','one hundred twenty-three themed screens','Read-only frozen field session screen mutated or activated']:
            self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_FIELD_SESSIONS_WORLD_PASS','target session records windows/distances without identities','held cooldown session counts observed active windows','fall session records actual observed ground end','glide session records eligible received glide observations','inventory session aggregates coherent type gains','fishing session distinguishes observed hook disappearance','actual disconnect clears field session aggregates']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
