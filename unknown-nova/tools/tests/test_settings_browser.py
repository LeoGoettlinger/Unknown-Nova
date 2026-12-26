"""Source wiring only; executable Java/native/world evidence is separate."""
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
CORE=ROOT/'core/src/main/java/dev/unknownnova/core'
JAVA=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class SettingsBrowserContracts(unittest.TestCase):
    def test_query_is_metadata_only_bounded_normalized_stable_and_changed_aware(self):
        source=(CORE/'SettingsQuery.java').read_text()
        for token in ['query.length()>128','Character::isISOControl','Normalizer.Form.NFKD','Locale.ROOT','enum Filter { ALL, CHANGED }','Objects.equals(s.value(),s.initialValue())','normalized(s.id()+" "+s.title())','return true;','.toList()']:
            self.assertIn(token,source)
        for token in ['value().toString','Files.','Minecraft','.set(','.reset(','.enable(']:self.assertNotIn(token,source)
    def test_single_reset_reuses_old_validation_and_never_resets_unrelated_settings(self):
        source=(CORE/'SettingsReset.java').read_text()
        for token in ['String settingId','settingId==null?all:List.of(','Unknown setting','ModuleDefinition.id(settingId)','Setting::revision','State.DISABLED','validateDefault(setting)','setting.reset()']:
            self.assertIn(token,source)
        for token in ['.enable(','.disable(','.save(','resetFault(']:self.assertNotIn(token,source)
    def test_browser_reveals_existing_editor_and_uses_captured_review(self):
        source=(JAVA/'SettingsBrowserScreen.java').read_text()
        for token in ['ModuleSettingsScreen.reveal(','ValueReviewScreen.settingReset(','generation==captured','minecraft.gui.screen()==this','minecraft.isWindowActive()','revisions.equals(stamp())','void removed(){generation++']:
            self.assertIn(token,source)
        for token in ['.set(','.reset(','.enable(','.disable(','.save(','setClipboard','Files.']:self.assertNotIn(token,source)
        editor=(JAVA/'ModuleSettingsScreen.java').read_text()
        for token in ['Werte finden','i/rows()','setInitialFocus(field)','reveal=null;page=']:self.assertIn(token,editor)
        review=(JAVA/'ValueReviewScreen.java').read_text()
        self.assertIn('SettingsReset.prepare(registry,definition.id(),setting.id())',review)
        self.assertIn('Diesen Wert zurücksetzen',review)
    def test_core_contracts_exercise_scope_aba_thread_and_predicate_failures(self):
        source=(ROOT/'core/src/test/java/dev/unknownnova/core/CoreContracts.java').read_text()
        for token in ['settingBrowserContracts();','count<=64','unrelated edits survive','"true",SettingsQuery.Filter.ALL','"false",SettingsQuery.Filter.ALL','one.current()','!invalid.apply()']:
            self.assertIn(token,source)
    def test_native_and_world_fixtures_cover_queries_existing_editor_and_rejected_resets(self):
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_SETTINGS_BROWSER_SCREEN_PASS','testSettingsBrowser(client)','one hundred twenty-three themed screens','Single reset resize retained approval']:
            self.assertIn(token,native)
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testSettingsBrowser();','UNKNOWN_NOVA_SETTINGS_BROWSER_WORLD_PASS','java.util.Arrays.equals(beforeQuery,','single reset changes only captured target','actual single reset rejects target revision ABA','single reset rejects active-module lifecycle']:
            self.assertIn(token,world)
        self.assertNotIn('modules().tick()',world)
        proof=json.loads((ROOT.parent/'provenance/settings-browser.json').read_text())
        self.assertEqual(proof['canonical_module_count'],19)
        self.assertEqual(proof['new_profile_setting_keys'],[])
        self.assertEqual(proof['explicit_known_additive_profile_fields'],34)
if __name__=='__main__':unittest.main()
