"""Source/lifecycle regression boundaries; executable Java/native/world proof is separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
CORE=ROOT/'core/src/main/java/dev/unknownnova/core/features/combined/SoundRoutes.java'
UI=ROOT/'fabric/src/main/java/dev/unknownnova/fabric/SoundRulesScreen.java'
class SoundDiagnosticContracts(unittest.TestCase):
    def test_inspection_and_live_route_share_first_match_without_clock_or_emission_access(self):
        source=CORE.read_text()
        inspect=source.split('public Inspection inspect(')[1].split('public record Shadow')[0]
        self.assertIn('first(sound)',inspect)
        live=source.split('public Route route(')[1].split('/** Relative Vanilla yaw')[0]
        self.assertIn('first(sound)',live)
        for forbidden in ['time()', 'clock.', 'emitted.', '.route(', 'revision++']:self.assertNotIn(forbidden,inspect)
        self.assertIn('rule==null?Route.BOTH:rule.route()',source)
    def test_shadow_analysis_is_bounded_full_single_prefix_coverage_and_immutable(self):
        source=CORE.read_text()
        analysis=source.split('private static boolean covers(')[1].split('public static final class Removal')[0]
        for token in ['if(!a.endsWith("*"))return a.equals(b)', 'startsWith(a.substring', 'j<i', 'break;', 'List.copyOf(result)']:self.assertIn(token,analysis)
        for forbidden in ['time()', 'clock.', 'emitted.', 'revision++']:self.assertNotIn(forbidden,analysis)
    def test_removal_is_owner_revision_bound_with_explicit_native_confirmation(self):
        model=CORE.read_text()
        deletion=model.split('public boolean remove(Removal plan)')[1].split('public Route route(')[0]
        for token in ['plan.owner!=this','if(!plan.current())return false','remove(plan.rule.id())']:self.assertIn(token,deletion)
        ui=UI.read_text()
        for token in ['Entfernen bestätigen','prepareRemoval(id)','sounds.routes().remove(captured)','captured.current()','minecraft.level==removalLevel','input.setValue(rule.pattern())','draft=value;discardRemoval();discardTest()','void removed(){discardRemoval();discardTest()']:self.assertIn(token,ui)
        self.assertNotIn('sounds.routes().remove(id)',ui)
        self.assertEqual(ui.count('if(shownRevision!=sounds.routes().revision())refresh()'),2)
        self.assertIn('shownRevision=sounds.routes().revision()',ui)
        self.assertNotIn('if(!shown.equals(sounds.routes().rules()))',ui)
        for forbidden in ['playSound','setVolume','Files.','sendCommand','.enable(','.save(']:self.assertNotIn(forbidden,ui)
    def test_executable_probes_cover_clock_state_real_playback_and_stale_native_actions(self):
        tests=(ROOT/'core/src/test/java/dev/unknownnova/core/SoundContracts.java').read_text()
        for token in ['diagnosticsAndRemoval();','reads.get()==clockReads','model.remove(plan) && !model.remove(plan)','routes.remove(foreign.prepareRemoval','captured.current()']:self.assertIn(token,tests)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_SOUND_DIAGNOSTICS_SCREEN_PASS',native)
        for token in ['testSoundDiagnostics(soundProbe)','UNKNOWN_NOVA_SOUND_DIAGNOSTICS_WORLD_PASS','real first chest still reaches HUD after repeated dry tests','changed-and-restored revision ABA before tick','sound deletion resize cancels obsolete','real chest uses revealed history rule','actual world boundary invalidates captured sound removal plan']:self.assertIn(token,world)
        self.assertNotIn('nova.soundFeatures().onPlaySound(',world)
        self.assertNotIn('modules().tick()',world)
