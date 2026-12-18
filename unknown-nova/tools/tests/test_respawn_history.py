"""Source guardrails only; core/native/world evidence is reported separately."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core'
class RespawnHistoryContracts(unittest.TestCase):
    def test_single_gated_request_and_frozen_default_off_waypoint(self):
        code=(JAVA/'UtilityModules.java').read_text()
        respawn=code.split('private final class AutoRespawn')[1].split('private static final class Outline')[0]
        self.assertIn('Setting.flag("death-waypoint","Tod-Wegpunkt vor Auto-Respawn",false)',respawn)
        for token in ['capturedPlayer!=mc.player','WaypointBook.observed(', 'capturedWorld==mc.level && navigation.ready()', 'gate.tick(mc.player,','respawns.record(point,deathWaypoint.value(),navigation.book())']:
            self.assertIn(token,respawn)
        self.assertEqual(respawn.count('.respawn()'),1)
        self.assertLess(respawn.index('respawns.record('),respawn.index('.respawn()'))
        self.assertIn('void worldChanged() { respawns.clear();',code)
        self.assertNotIn('respawns.clear()',respawn)
        self.assertIn('"setting.auto-respawn.death-waypoint"',(CORE/'profiles/ProfileManager.java').read_text())
    def test_bounded_ram_append_only_no_success_inference(self):
        model=(CORE/'features/combined/RespawnHistory.java').read_text()
        for token in ['LIMIT=16','List.copyOf(entries)','p->p==entry','nextId++','entries.removeLast()','equalsIgnoreCase(label)','book.append(book.prepareImport(List.of(captured)))','Thread.currentThread()!=owner']:
            self.assertIn(token,model)
        for token in ['.select(','.remove(','.clear(', 'Files.','System.currentTimeMillis','CONFIRMED','SUCCESS','getServer(']:
            if token!='.clear(':self.assertNotIn(token,model)
        self.assertIn('OFF,CREATED,UNAVAILABLE',model)
    def test_explicit_history_actions_and_real_world_evidence_boundaries(self):
        screen=(JAVA/'RespawnHistoryScreen.java').read_text()
        for token in ['history.contains(entry)','minecraft.level==level','service.ready()','service.observe(point.name(),point.x(),point.y(),point.z())','new WaypointEntryScreen(','setClipboard(','Verlauf leeren','Lokaler Versuch ≠ Servererfolg']:
            self.assertIn(token,screen)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_RESPAWN_HISTORY_WORLD_PASS','actual PLAY disconnect clears retained real respawn attempt coordinates','full book skips automatic point without blocking actual respawn','cleared history invalidates captured copy/waypoint widgets','manual cancellation creates neither attempt history nor death waypoint','history manual waypoint handoff uses existing separate confirmation','real post-clear automatic attempt retained']:
            self.assertIn(token,world)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_RESPAWN_HISTORY_SCREEN_PASS',native)
        self.assertIn('Death waypoint upgrade must use built-in false',native)
if __name__=='__main__':unittest.main()
