"""Waypoint source/lifecycle bounds; core/native/real-world runs provide executable evidence."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class WaypointContracts(unittest.TestCase):
    def test_passive_session_service_uses_play_connection_not_dimension_boundaries(self):
        service=(JAVA/'WaypointService.java').read_text()
        for token in ['ClientPlayConnectionEvents.JOIN','ClientPlayConnectionEvents.DISCONNECT','connection==handler','mc.getConnection()==connection','book.clear()','mc.player.blockPosition()','Andere Dimension:','!connection.getConnection().isConnected()','ClientTickEvents.END_CLIENT_TICK']:
            self.assertIn(token,service)
        for token in ['Files.','getServerData','sendCommand','sendUnsignedCommand','getChunk(','Thread(','setPos(','ServerLevel','Setting.']:
            self.assertNotIn(token,service)
        client=(JAVA/'NovaClient.java').read_text();self.assertIn('waypoints.close()',client);self.assertIn('literal("waypoints")',client)
        world_change=client.split('if (previousLevel != client.level)')[1].split('previousLevel = client.level;')[0]
        self.assertNotIn('waypoints.',world_change)
    def test_screen_is_explicit_bounded_stable_id_and_revision_confirmed(self):
        screen=(JAVA/'WaypointScreen.java').read_text()
        for token in ['point.id()','pendingRevision=book.revision()','book.remove(pendingId,pendingRevision)','void removed(){discard()','void init(){','isWindowActive()','setMaxLength(32)','setMaxLength(64)','book.view','WaypointBook.clipboard']:
            self.assertIn(token,screen)
        for token in ['.enable(','.disable(','.save(','.load(','Files.','sendCommand','getClipboard','new Thread','book.clear()']:
            self.assertNotIn(token,screen)
        self.assertIn('result.addAll(waypoints.hud());',(JAVA/'ViewModules.java').read_text())
        self.assertIn('Component.literal("Wegpunkte")',(JAVA/'NovaScreen.java').read_text())
    def test_actual_world_probes_cover_route_profiles_dimensions_and_disconnect(self):
        source=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_WAYPOINT_WORLD_PASS','UNKNOWN_NOVA_WAYPOINT_CONNECTION_PASS','same-dimension navigation includes','actual PLAY disconnect clears all waypoint','explicit Nether mark','profile schema/settings bytes unchanged','editing discards destructive waypoint preview','resize discards destructive waypoint preview']:
            self.assertIn(token,source)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_WAYPOINT_SCREEN_PASS',native);self.assertIn('one hundred twenty-three themed screens',native)
if __name__=='__main__':unittest.main()
