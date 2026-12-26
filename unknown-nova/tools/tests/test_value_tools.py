"""Captured defaults/comparison/file boundary source contracts; not Java or game proof."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
CORE=ROOT/'core/src/main/java/dev/unknownnova/core'
FABRIC=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class ValueToolsContracts(unittest.TestCase):
    def test_reset_is_one_module_builtin_only_and_guarded(self):
        code=(CORE/'SettingsReset.java').read_text()
        for token in ['setting.initialValue()','registry.revision()','Setting::revision','State.DISABLED','used=true','validateDefault(setting)','setting.reset()','List.copyOf(changes)']:
            self.assertIn(token,code)
        for token in ['resetFault(','.enable(','.disable(','Files.','timers().','getClipboard','initialValue().set']:
            self.assertNotIn(token,code)
        self.assertLess(code.index('validateDefault(setting)'),code.index('setting.reset()'))
        self.assertIn('ValueReviewScreen.reset(this,registry,definition.id())',(FABRIC/'ModuleSettingsScreen.java').read_text())

    def test_file_review_compares_under_writer_lock_and_never_loads(self):
        store=(CORE/'profiles/ProfileStore.java').read_text()
        section=store[store.index('public void commit(Captured'):store.index('private static void stage(')]
        for token in ['expected.owner!=this','channel.tryLock()','capture(dir,expected.name)','same(expected.attributes,actual.attributes)','Arrays.equals(expected.bytes,actual.bytes)','MAX_PROFILES','dir.deleteFile','stage(dir,']:
            self.assertIn(token,section)
        self.assertLess(section.index('channel.tryLock()'),section.index('capture(dir,expected.name)'))
        manager=(CORE/'profiles/ProfileManager.java').read_text()
        section=manager[manager.index('public static final class FileReview'):manager.index('/** Immutable staged bytes')]
        for token in ['replacement.clone()','owner.loadStamp()','store.capture(name)','review.used=true','store.commit(review.file,review.replacement)']:
            self.assertIn(token,section)
        for token in ['.enable(','.apply(','.setDurationSeconds(','.resetFault(']:self.assertNotIn(token,section)
        ui=(FABRIC/'ProfileScreen.java').read_text()
        self.assertIn('profiles.prepareSave(draft)',ui);self.assertIn('profiles.prepareDelete(draft)',ui)
        self.assertNotIn('profiles.save(draft',ui);self.assertNotIn('profiles.delete(draft',ui)

    def test_reviews_are_wrapped_captured_lifecycle_guarded_and_exercised(self):
        code=(FABRIC/'ValueReviewScreen.java').read_text()
        for token in ['width-24','rest=rest.substring(part.length())','void removed(){discard()','!minecraft.isWindowActive()','minecraft.level!=level','minecraft.getConnection()!=connection','guard();if(!live','initialized && commit!=null','commit.run()']:
            self.assertIn(token,code)
        compare=(FABRIC/'ProfileCompareScreen.java').read_text()
        self.assertIn('profiles.compareSaved(left,right)',compare)
        for token in ['.load(','.apply(','.save(','getClipboard','Files.']:self.assertNotIn(token,compare)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_VALUE_TOOLS_SCREEN_PASS:',native)
        self.assertIn('one hundred twenty-three themed screens',native)
        for token in ['UNKNOWN_NOVA_VALUE_TOOLS_WORLD_PASS:','actual stale defaults callback rejects changed-and-restored values','actual captured delete callback refuses replaced file revision','resize cancels captured save even via obsolete native button callback','actual comparison never loads either saved profile']:
            self.assertIn(token,world)
