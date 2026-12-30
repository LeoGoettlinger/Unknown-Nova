"""Source boundaries only; Java/native/real received-profile execution is recorded separately."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
MODEL=ROOT/'core/src/main/java/dev/unknownnova/core/features/combined/ObservationRules.java'
FABRIC=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class WatchManagementContracts(unittest.TestCase):
    def test_search_distinguishes_unknown_from_sampled_absence_and_does_not_sample(self):
        source=MODEL.read_text().split('public List<Member> find(')[1].split('public static final class Removal')[0]
        for token in ['query.length()>64','Character::isISOControl','Locale.ROOT','m.sampled() && m.present()','m.sampled() && !m.present()','case UNKNOWN->!m.sampled()','m.input()+" "+m.name()']:self.assertIn(token,source)
        for forbidden in ['sample(', 'history.clear', 'revision++', 'getOnlinePlayers', 'Files.']:self.assertNotIn(forbidden,source)
    def test_removal_captures_all_observed_revisions_and_preserves_other_uuid_events(self):
        source=MODEL.read_text()
        for token in ['private Removal(', 'owner.sampleRevision==samples','owner.historyRevision==history','plan.owner!=this','plan.used=true;members.removeIf','history.removeIf(e->e.id().equals(plan.member.id()))','if(!before.equals(members))sampleRevision++']:self.assertIn(token,source)
        removal=source.split('public boolean remove(Removal plan)')[1].split('public static final class HistoryClear')[0]
        self.assertNotIn('history.clear()',removal)
        self.assertIn('if(!plan.current())return false',removal)
        history=source.split('public boolean clearHistory(HistoryClear plan)')[1].split('/** Only explicit input definitions')[0]
        for forbidden in ['members.clear()', 'members.remove', 'sample(', 'sampleRevision++']:self.assertNotIn(forbidden,history)
    def test_existing_native_screen_uses_revision_rows_and_separate_full_wrapped_reviews(self):
        ui=(FABRIC/'ObservationScreen.java').read_text()
        for token in ['Beobachtungsliste suchen','watch.find(watchQuery,presence)','rowsCurrent(capturedGeneration,definitions,samples,events,watchLevel,sourceConnection)','ValueReviewScreen.watchRemoval','ValueReviewScreen.watchHistory','shownDefinitions!=watch.revision()','shownSamples!=watch.sampleRevision()','shownEvents!=watch.historyRevision()','void removed(){generation++;viewGeneration++']:self.assertIn(token,ui)
        self.assertNotIn('watch().remove(member.input())',ui)
        self.assertNotIn('watch().clearHistory()',ui)
        review=(FABRIC/'ValueReviewScreen.java').read_text()
        for token in ['"Eintrag entfernen",plan::current','"Profilverlauf leeren",plan::current','watch.remove(plan)','watch.clearHistory(plan)','font.plainSubstrByWidth(rest','minecraft.level!=level','minecraft.getConnection()!=connection','void removed(){discard()']:self.assertIn(token,review)
        for forbidden in ['.enable(', '.save(', 'sendCommand', 'Files.']:self.assertNotIn(forbidden,ui)
    def test_executable_probes_include_real_profile_changes_and_dimension_cleanup(self):
        core=(ROOT/'core/src/test/java/dev/unknownnova/core/EnvironmentContracts.java').read_text()
        for token in ['watchManagement();','count<=32','target<count','mask<256','foreign.remove(watch.prepareRemoval','!watch.clearHistory(stale)','watch.history().equals(history.stream()']:self.assertIn(token,core)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_WATCH_MANAGEMENT_SCREEN_PASS',native)
        for token in ['testWatchManagement();','UNKNOWN_NOVA_WATCH_MANAGEMENT_WORLD_PASS','actual received game-mode change invalidates captured watch removal','new real PlayerInfo event invalidates captured history clear','actual dimension boundary invalidates captured watch removal','confirmed single-entry watch removal preserves unrelated real history']:self.assertIn(token,world)
        self.assertNotIn('modules().tick()',world)
