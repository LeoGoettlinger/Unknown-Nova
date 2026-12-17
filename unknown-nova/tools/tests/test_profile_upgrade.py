"""Explicit additive profile compatibility; native/filesystem/game evidence is separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class ProfileUpgradeContracts(unittest.TestCase):
    def test_known_additions_only_and_pure_builtin_default_read(self):
        manager=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for token in ['ADDITIVE_KEYS=Set.of','expected.keySet().containsAll(incoming.keySet())','!ADDITIVE_KEYS.containsAll(missing)','setting.initialValue()','validate(merged)','List.copyOf(additions)','store.save(target,staged.bytes,false)']:
            self.assertIn(token,manager)
        upgrade=manager.split('private Transfer upgrade(byte[] bytes)')[1].split('public Transfer prepareCopy')[0]
        for token in ['.reset(','.set(','.apply(','.enable(','.load(','.save(']:
            self.assertNotIn(token,upgrade)
        self.assertIn('incoming.keySet().equals(expected.keySet())',manager)
    def test_captured_review_has_no_live_clipboard_or_apply_path(self):
        screen=(JAVA/'ProfileUpgradeScreen.java').read_text()
        for token in ['this.pending=preview','if(initialized){discard()','if(!minecraft.isWindowActive())','var captured=pending;discard()','profiles.writeTransfer(target,captured)','void removed(){discard()','void onClose(){discard()']:
            self.assertIn(token,screen)
        for token in ['getClipboard','prepareUpgrade(','.apply(','.load(','.save(','.enable(','Files.']:
            self.assertNotIn(token,screen)
        transfer=(JAVA/'ProfileTransferScreen.java').read_text()
        self.assertIn('Nova ergänzen: AUS',transfer)
        self.assertIn('new ProfileUpgradeScreen',transfer)
    def test_native_and_shared_world_cover_no_apply_or_overwrite(self):
        smoke=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_PROFILE_UPGRADE_SCREEN_PASS','Upgrade resize did not discard','Reopened upgrade resurrected','Upgrade replaced existing file']:
            self.assertIn(token,smoke)
        for token in ['UNKNOWN_NOVA_PROFILE_UPGRADE_WORLD_PASS','actual upgrade preview never creates','never pauses/restarts timer','never activates guarded utility','old saved source bytes unchanged']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
