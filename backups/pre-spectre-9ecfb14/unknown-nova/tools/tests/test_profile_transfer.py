"""Source contracts for bounded explicit transfers; native and filesystem proof is separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
BASE=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class ProfileTransferContracts(unittest.TestCase):
    def test_one_shared_validator_and_create_only_write(self):
        code=(ROOT/'core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for token in ['private Plan validate(byte[] bytes)','var plan=validate(bytes)','transfer(byte[] bytes){validate(bytes)','validate(staged.bytes)','store.save(target,staged.bytes,false)','text.length()>ProfileCodec.MAX_BYTES','text.charAt(i)>127','this.bytes=bytes.clone()']:
            self.assertIn(token,code)
        transfer=code[code.index('public static final class Transfer'):code.index('public void save(')]
        for forbidden in ['.apply(','.enable(','.setDurationSeconds(','.set(','.clear()','Path.of','http','getClipboard']:
            self.assertNotIn(forbidden,transfer)
        tests=(ROOT/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        for token in ['captured source, not a later file revision','other-layout','wrong-thread','remainingMillis(0)','manager.writeTransfer("late",late)','manager.prepareImport(null)']:self.assertIn(token,tests)
    def test_clipboard_read_is_user_initiated_and_confirmation_captured_once(self):
        code=(BASE/'ProfileTransferScreen.java').read_text()
        self.assertEqual(code.count('getClipboard()'),1)
        stage=code[code.index('private void stage(boolean copy)'):code.index('private void failed(')]
        self.assertIn('getClipboard()',stage)
        for token in ['if(pending==null)return','var staged=pending;String targetName=stagedTarget;discard()','profiles.writeTransfer(targetName,staged)','sourceDraft=value;discard()','targetDraft=value;discard()','void removed(){discard()','void onClose(){discard()','!minecraft.isWindowActive()']:
            self.assertIn(token,code)
        for forbidden in ['.load(','.apply(','.save(','.enable(','sendChat','sendCommand','Files.']:
            self.assertNotIn(forbidden,code)
        self.assertIn('Transfer / Kopie',(BASE/'ProfileScreen.java').read_text())
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_PROFILE_TRANSFER_SCREEN_PASS:',native)
    def test_timer_command_and_both_close_routes_keep_parent(self):
        client=(BASE/'NovaClient.java').read_text()
        self.assertIn('new TimerScreen(modules,timers,new NovaScreen(modules,timers,profiles,sounds,observations))',client)
        self.assertIn('setScreen(timerScreen())',client)
        timer=(BASE/'TimerScreen.java').read_text()
        self.assertIn('b->onClose()',timer)
        self.assertIn('void onClose(){discard();minecraft.gui.setScreen(back!=null?back:',timer)
