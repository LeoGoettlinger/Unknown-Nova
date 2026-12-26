"""Explicit coordinate entry and captured session exchange; runtime evidence is separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class WaypointExchangeContracts(unittest.TestCase):
    def test_bounded_format_and_atomic_book_owned_append(self):
        codec=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointExchange.java').read_text()
        for token in ['MAX_BYTES=32768','CodingErrorAction.REPORT','WaypointBook.LIMIT+1','fields.length!=5','Integer.toString(result).equals(value)','return List.copyOf(points)']:
            self.assertIn(token,codec)
        for token in ['Files.','Path.of','URL','sendCommand','selected(']:
            self.assertNotIn(token,codec)
        model=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointBook.java').read_text()
        for token in ['staged.owner!=this','if(!staged.current())return false','prepareImport(staged.points)','this.points=List.copyOf(points)','nextId>Long.MAX_VALUE-drafts.size()','j<i']:
            self.assertIn(token,model)
        append=model.split('public boolean append(Import staged)')[1].split('public record Route')[0]
        self.assertNotIn('select(',append)
        self.assertNotIn('points.clear()',append)
    def test_pending_screens_are_captured_explicit_and_cancelled(self):
        for filename in ['WaypointEntryScreen.java','WaypointTransferScreen.java']:
            code=(JAVA/filename).read_text()
            for token in ['void removed(){discard()','void onClose(){discard()','void init(){','minecraft.isWindowActive()','service.book().append(']:
                self.assertIn(token,code)
            for token in ['.enable(','.disable(','.save(','.load(','.setPos(','Files.','sendCommand','getChunk(','book().clear()']:
                self.assertNotIn(token,code)
        transfer=(JAVA/'WaypointTransferScreen.java').read_text()
        self.assertEqual(transfer.count('getClipboard()'),1)
        self.assertIn('String text=export;discard()',transfer)
        self.assertIn('setClipboard(text)',transfer)
        self.assertIn('revision!=service.book().revision()',transfer)
        entry=(JAVA/'WaypointEntryScreen.java').read_text()
        self.assertNotIn('getClipboard()',entry)
        self.assertIn('values[index]=value;discard()',entry)
    def test_native_world_and_core_have_real_boundaries(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ViewContracts.java').read_text()
        self.assertIn('UNKNOWN_NOVA_WAYPOINT_EXCHANGE_SCREEN_PASS',native)
        self.assertIn('one hundred twenty-three themed screens',native)
        for token in ['UNKNOWN_NOVA_WAYPOINT_EXCHANGE_WORLD_PASS','export preview never overwrites clipboard','confirmed import uses captured valid Unicode points','coordinate edit cancels pending manual append','revision change invalidates transfer approval']:
            self.assertIn(token,world)
        for token in ['waypointExchanges();','target.append(foreign)','WaypointExchange.MAX_BYTES+1','target.points().equals(snapshot)','full.points().size()==64']:
            self.assertIn(token,core)
if __name__=='__main__':unittest.main()
