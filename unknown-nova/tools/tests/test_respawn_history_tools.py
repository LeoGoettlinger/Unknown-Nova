"""Source boundaries, not substitutes for core/native/world execution."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
FABRIC=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined'
class RespawnHistoryToolsContracts(unittest.TestCase):
    def test_bounded_composed_read_only_search_and_waypoint_outcomes(self):
        view=(CORE/'RespawnHistoryView.java').read_text()
        for token in ['Normalizer.Form.NFKD','Locale.ROOT','query.length()>64','source.size()>RespawnHistory.LIMIT','ALL,OFF,CREATED,UNAVAILABLE,NO_POSITION','e.point()==null','toList()']:
            self.assertIn(token,view)
        for token in ['Minecraft','Files.','respawn()','setClipboard','System.nanoTime','getServer']:
            self.assertNotIn(token,view)
    def test_identity_revision_thread_action_one_shot_reviews(self):
        model=(CORE/'RespawnHistory.java').read_text()
        for token in ['IdentityHashMap','revision==owner.revision','plan.used=true','plan.owner!=this','plan.action!=action','entries.removeIf(e->e==plan.entries.getFirst())','text.length()>8192','no-server-acknowledgement','prepareRemoval','prepareClear','prepareExport']:
            self.assertIn(token,model)
        for token in ['Files.','Minecraft','respawn()','book.remove','book.clear','book.select']:
            self.assertNotIn(token,model)
    def test_screen_and_frozen_review_have_context_and_no_gameplay_mutation(self):
        screen=(FABRIC/'RespawnHistoryScreen.java').read_text()
        for token in ['RespawnHistoryView.find','setMaxLength(64)','ValueReviewScreen.respawnDetails','ValueReviewScreen.respawnHistory','history.prepareRemoval','history.prepareExport','history.prepareClear','captured==generation','minecraft.getConnection()==connection','viewGeneration==view','minecraft.isWindowActive()']:
            self.assertIn(token,screen)
        self.assertNotIn('history.clear();',screen)
        review=(FABRIC/'ValueReviewScreen.java').read_text()
        part=review[review.index('static ValueReviewScreen respawnDetails'):review.index('List<String> capturedLines')]
        for token in ['plan::current','history.remove(plan)','history.clear(plan)','history.export(plan)','Position: nicht verfügbar (nicht 0 / 0 / 0)','e.waypoint()']:
            self.assertIn(token,part)
        for source in [screen,part]:
            for token in ['.respawn()','.enable(','.disable(','Files.','sendCommand','setPos(']:
                self.assertNotIn(token,source)
    def test_native_synthetic_and_world_real_attempts_remain_distinct(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_RESPAWN_HISTORY_TOOLS_SCREEN_PASS','isolated explicitly synthetic attempt records','one hundred twenty-three themed screens','Frozen full missing-position attempt details']:
            self.assertIn(token,native)
        for token in ['UNKNOWN_NOVA_RESPAWN_HISTORY_TOOLS_WORLD_PASS','testRespawnHistoryTools();','three retained real gated attempts','confirmed filtered attempt export writes exact','whole-history clear reviews both filter-hidden','preserve independent death waypoints','invalidates previous full-revision export']:
            self.assertIn(token,world)
        helper=world[world.index('private void testRespawnHistoryTools'):world.index('private void testUtilityRespawn')]
        self.assertNotIn('.record(',helper)
        self.assertNotIn('kill @a',helper)
if __name__=='__main__':unittest.main()
