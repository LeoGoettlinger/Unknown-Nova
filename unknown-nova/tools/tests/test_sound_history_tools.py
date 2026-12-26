"""Source-boundary checks only; executable core and real playback fixtures are separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
FABRIC=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined'
class SoundHistoryToolsContracts(unittest.TestCase):
    def test_read_only_bounded_normalized_view(self):
        view=(CORE/'SoundHistoryView.java').read_text()
        for token in ['Normalizer.Form.NFKD','Locale.ROOT','query.length()>64','Math.floor','Order.NEAREST','origin==null','toList()','SoundHistory.LIMIT']:
            self.assertIn(token,view)
        for token in ['Minecraft','Files.','System.nanoTime','player.','setClipboard','new Thread']:
            self.assertNotIn(token,view)
    def test_one_shot_revision_identity_owner_bound_reviews(self):
        history=(CORE/'SoundHistory.java').read_text()
        for token in ['IdentityHashMap','e==entry','revision==owner.revision','review.used=true','review.owner!=this','review.action!=action','text.length()>8192','unknown-nova-sound-observations','prepareRemoval','prepareClear','prepareExport']:
            self.assertIn(token,history)
        for token in ['hudHistory','SoundRoutes','Files.','Minecraft','setClipboard']:
            self.assertNotIn(token,history)
    def test_screen_requires_explicit_captured_review_and_lifetime_revision(self):
        screen=(FABRIC/'SoundHistoryScreen.java').read_text()
        for token in ['SoundHistoryView.find','captureOrigin()','Standort neu','ValueReviewScreen.soundDetails','ValueReviewScreen.soundHistory','prepareRemoval','prepareClear','prepareExport','captured==generation','minecraft.getConnection()==sourceConnection','viewGeneration==view','minecraft.isWindowActive()','shownLifetime','height-154']:
            self.assertIn(token,screen)
        review=(FABRIC/'ValueReviewScreen.java').read_text()
        sound=review[review.index('static ValueReviewScreen soundDetails'):review.index('List<String> capturedLines')]
        for token in ['entry.id()','entry.x()','entry.count()','sounds.age(entry)','lifetime==sounds.historyLifetimeRevision()','plan.current()','model.remove(plan)','model.clear(plan)','model.export(plan)']:
            self.assertIn(token,sound)
        for token in ['sounds.clearHistory()', 'routes().clear()', '.enable(','.disable(', 'Files.']:
            self.assertNotIn(token,sound)
    def test_real_world_and_native_fixtures_cover_six_features_honestly(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_SOUND_HISTORY_TOOLS_WORLD_PASS','testSoundHistoryTools(soundProbe)','multiword ID plus floored coordinates','new real playback does not rewrite frozen','confirmed export writes exact','changed-and-restored lifetime','history-only clear includes filter-hidden','captured-entry removal changes only','screen.resize(320,240)']:
            self.assertIn(token,world)
        self.assertNotIn('nova.soundFeatures().onPlaySound(',world)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_SOUND_HISTORY_TOOLS_SCREEN_PASS','synthetic model records','one hundred twenty-three themed screens','testSoundHistoryTools(client)']:
            self.assertIn(token,native)
if __name__=='__main__':unittest.main()
