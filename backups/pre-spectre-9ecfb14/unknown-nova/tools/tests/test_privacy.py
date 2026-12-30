"""Render-only privacy source boundaries; actual target/native/world evidence is separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class PrivacyContracts(unittest.TestCase):
    def test_only_wraps_existing_layers_and_preserves_original_callbacks(self):
        code=(JAVA/'VisualModules.java').read_text()
        for token in ['VanillaHudElements.CHAT','VanillaHudElements.BOSS_BAR','VanillaHudElements.OVERLAY_MESSAGE','VanillaHudElements.TITLE_AND_SUBTITLE','Surface.NOVA','private final Setting<Boolean> bar,board,tab,chat,boss,messages,nova','original.extractRenderState(graphics,delta)']:
            self.assertIn(token,code)
        for token in ['removeElement(','clearMessages(','getRecentChat(','sendCommand','getBossOverlay(','setTitle(','setOverlayMessage(']:
            self.assertNotIn(token,code)
        self.assertIn('Kein NameProtect/Blur/Vollschutz',code)
    def test_six_huds_gate_extraction_not_samples_or_ticks(self):
        for name in ['TimerHud.java','ViewModules.java','TelemetryModules.java','SoundDetectorModule.java']:
            code=(JAVA/name).read_text()
            self.assertIn('VisualModules.novaHud(',code)
        for name in ['HudLayoutScreen.java','ProgressScreen.java']:
            self.assertNotIn('VisualModules.novaHud(',(JAVA/name).read_text())
        settings=(JAVA/'ModuleSettingsScreen.java').read_text()
        self.assertNotIn('HUD Privacy blendet dies nicht aus',settings)
        self.assertIn('Kein Vollschutz: Welt-Namen / Hände / Screens sichtbar',settings)
    def test_native_masks_and_real_world_collection_recovery(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['mask<128','UNKNOWN_NOVA_PRIVACY_SELECTORS_SCREEN_PASS','Privacy settings inaccessible via native paging']:
            self.assertIn(token,native)
        for token in ['UNKNOWN_NOVA_PRIVACY_WORLD_PASS','privacy suppresses all six Nova HUD frame callbacks','hidden sound HUD still collects real vanilla playback','HUD Privacy never pauses or restarts','privacy leaves actual local typed-chat history intact']:
            self.assertIn(token,world)
        manager=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in ['chat','boss-bars','messages','nova-hud']:
            self.assertIn('"setting.hud-privacy.'+key+'"',manager)
if __name__=='__main__':unittest.main()
