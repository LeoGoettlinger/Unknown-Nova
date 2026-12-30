"""Source boundary checks only; real captured row actions are tested in the world fixture."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT / 'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'

class ObservedWaypointContracts(unittest.TestCase):
    def test_both_lists_capture_source_not_indices_or_player_position(self):
        for file in ['ObservationScreen.java', 'SoundHistoryScreen.java']:
            code = (JAVA / file).read_text()
            self.assertIn('Component.literal("Wegpunkt …")', code)
            self.assertIn('final var sourceLevel=minecraft.level', code)
            self.assertIn('minecraft.level!=sourceLevel', code)
            self.assertIn('new WaypointEntryScreen(this,service,service.observe(', code)
            for forbidden in ['.book().add(', '.book().append(', '.book().select(', '.setPos(', 'sendCommand', 'getBlockState(', 'getChunk(']:
                self.assertNotIn(forbidden, code)
        self.assertIn('observations.result()!=captured', (JAVA / 'ObservationScreen.java').read_text())
        self.assertIn('!sounds.observations().contains(entry)', (JAVA / 'SoundHistoryScreen.java').read_text())

    def test_source_is_world_session_and_owner_bound_not_relabelled_after_transition(self):
        service = (JAVA / 'WaypointService.java').read_text()
        for token in ['observation.owner()==this', 'observation.session()==session', 'observation.level()==mc.level', 'book.clear();session++', 'WaypointBook.observed(name,dimension(),x,y,z)']:
            self.assertIn(token, service)
        entry = (JAVA / 'WaypointEntryScreen.java').read_text()
        self.assertIn('if(observation!=null && !service.accepts(observation))sourceValid=false', entry)
        self.assertIn('if(!sourceReady()){discard()', entry)
        self.assertIn('prepare.active=service.ready() && sourceReady()', entry)
        self.assertEqual(entry.count('sourceValid=true'), 1)  # Invalid captures never revive.
        for forbidden in ['getClipboard()', 'setClipboard(', 'mc.player.position()', '.enable(', '.save(']:
            self.assertNotIn(forbidden, entry)
        model = (ROOT / 'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/WaypointBook.java').read_text()
        self.assertIn('!Double.isFinite(value) || Math.abs(value)>COORDINATE_LIMIT', model)
        self.assertIn('return (int)Math.floor(value)', model)

    def test_world_fixture_exercises_both_real_filtered_row_handoffs(self):
        world = (ROOT / 'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testObservedWaypoint(soundPoint,true)', '200,1),false)', 'UNKNOWN_NOVA_OBSERVED_WAYPOINT_', 'source history/scan clear in same world', 'stale sound waypoint widget rejects cleared entry', 'stale amethyst waypoint widget rejects cleared/replaced scan', 'actual dimension transition invalidates captured observation world identity', 'observation handoff has zero profile or clipboard IO', 'exact filtered source screen']:
            self.assertIn(token, world)
        core = (ROOT / 'unknown-nova/core/src/test/java/dev/unknownnova/core/ViewContracts.java').read_text()
        for token in ['observedWaypoints();', 'Math.nextUp(30000000d)', 'Math.nextDown(-30000000d)', 'book.selected().orElseThrow().equals(route)']:
            self.assertIn(token, core)

if __name__ == '__main__':
    unittest.main()
