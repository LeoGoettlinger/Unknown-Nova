"""Alignment owns only editor-local geometry; native/world evidence is separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class HudAlignmentContracts(unittest.TestCase):
    def test_bounded_pure_priority_and_immutable_anchor_capture(self):
        rule=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/HudAlignment.java').read_text()
        for token in ['others.size()>MAX_ANCHORS','grid!=8 && grid!=16 && grid!=32','if(viewportSnap)','if(guide!=null)return','distance<best','candidate>=min && candidate<=max']:
            self.assertIn(token,rule)
        for token in ['Setting<','Minecraft','File','Thread','getClipboard']:
            self.assertNotIn(token,rule)
        editor=(JAVA/'HudLayoutScreen.java').read_text()
        for token in ['private int grid','private boolean cardSnap','anchors=cardSnap?otherBounds():List.of()','!anchors.equals(otherBounds())','stableTargets()','cancel();grid=','cancel();cardSnap=','256d*grid','guideX()','guideY()']:
            self.assertIn(token,editor)
        for token in ['Setting.flag','Setting.decimal','.save(','.enable(','.load(']:
            self.assertNotIn(token,editor)
    def test_native_and_world_cover_preview_guides_undo_and_no_activation(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_HUD_ALIGNMENT_SCREEN_PASS','Grid click-only quantized profile','Changed target must invalidate frozen card gesture','Mode switch must discard gesture']:
            self.assertIn(token,native)
        for token in ['UNKNOWN_NOVA_HUD_ALIGNMENT_WORLD_PASS','world raster preview never writes profile','actual world raster undo restores exact','live world HUD consumes raster percentage commit']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
