"""Own sound rule/HUD source contracts; executable core/native/world checks remain separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class SoundRoutingContracts(unittest.TestCase):
    def test_passive_listener_routes_after_existing_category_and_range_gates(self):
        module=(JAVA/'SoundDetectorModule.java').read_text()
        for token in ['routes.route(id)','route.history()','route.hud()','hudHistory','routes.resetCooldowns()','routes.clear()','HudRules.panel','HudCards.draw','!hud.value()','SoundRoutes.direction','Math.floor(entry.x())']:
            self.assertIn(token,module)
        self.assertLess(module.index('SoundHistory.inRange'),module.index('routes.route(id)'))
        for token in ['Files.','sendCommand','setVolume','setSound','cancel(','new Thread','getChunk(','UUID']:
            self.assertNotIn(token,module)
    def test_history_copies_captured_still_current_entry_not_moving_index(self):
        history=(JAVA/'SoundHistoryScreen.java').read_text()
        for token in ['final var entry=shown.get(i)','sounds.observations().contains(entry)','setMaxLength(64)','Sound-Regeln','new SoundRulesScreen','coordinateText(entry)']:
            self.assertIn(token,history)
        rules=(JAVA/'SoundRulesScreen.java').read_text()
        for token in ['setMaxLength(160)','final var rule=shown.get(i);final long id=rule.id()','sounds.routes().remove(captured)','minecraft.level==null','SoundRoutes.LIMIT']:
            self.assertIn(token,rules)
        for source in [history,rules]:
            for token in ['.enable(','.disable(','Files.','sendCommand','setVolume','playSound','new Thread']:
                self.assertNotIn(token,source)
    def test_shared_world_probes_use_real_playback_not_calling_nova_listener(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_SOUND_ROUTES_WORLD_PASS','real playback follows history-only','independent vanilla listener still hears','HUD-only prefix rule','per-rule monotonic cooldown','stale sound copy widget','dimension world boundary clears session sound rules','disconnect clears sound routing rules']:
            self.assertIn(token,world)
        self.assertNotIn('nova.soundFeatures().onPlaySound(',world)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_SOUND_RULES_SCREEN_PASS',native)
        self.assertIn('one hundred twenty-three themed screens',native)
if __name__=='__main__':unittest.main()
