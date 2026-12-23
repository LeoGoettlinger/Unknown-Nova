"""Source boundaries for optional gameplay display extensions, not runtime proof."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
BASE=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class GameplayDisplayContracts(unittest.TestCase):
    def test_zoom_shares_existing_read_only_render_bridge(self):
        source=(BASE/'ViewModules.java').read_text()
        for token in ['ZoomTransition','transition-millis','transition.sample(apply,','transition.reset()','ViewRules.zoom(vanilla,apply,factor)','mc.gui.screen()==null','mc.isWindowActive()','!active.mc.isPaused()']:
            self.assertIn(token,source)
        for token in ['setFov','setSensitivity','setKey','Serverbound']:self.assertNotIn(token,source)
        pure=(ROOT/'core/src/main/java/dev/unknownnova/core/features/combined/ZoomTransition.java').read_text()
        for token in ['LongSupplier','if(!eligible){reset();return 1;}','millis>1000','if(now<last)now=last','t*t*(3-2*t)']:self.assertIn(token,pure)

    def test_equipment_and_tnt_reuse_existing_bounded_cards(self):
        source=(BASE/'TelemetryModules.java').read_text()
        for token in ['equipment-durability','equipment-warning-percent','EquipmentSlot.HEAD','EquipmentSlot.OFFHAND','HudRules.equipment','fuse-first','warning-ticks','HudRules.compareTnt','HudRules.fuseLine','reads<ENTITY_BUDGET','HudCards.draw','VisualModules.novaHud']:
            self.assertIn(token,source)
        for token in ['setDamage','setItemSlot','setFuse','getCustomName','getChunk(','Serverbound','Files.']:self.assertNotIn(token,source)
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_GAMEPLAY_DISPLAYS_WORLD_PASS','UNKNOWN_NOVA_SMOOTH_ZOOM_WORLD_PASS','smooth mode key release restores Vanilla immediately','actual received helmet exact durability','fuse-priority mode preserves shared 256-entity sample budget']:
            self.assertIn(token,world)

    def test_explicit_five_field_profile_defaults_and_native_controls(self):
        source=(ROOT/'core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        keys=['setting.zoom.transition-millis','setting.status-hud.equipment-durability','setting.status-hud.equipment-warning-percent','setting.tnt-timer.fuse-first','setting.tnt-timer.warning-ticks']
        for key in keys:self.assertIn('"'+key+'"',source)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_GAMEPLAY_OPTIONS_SCREEN_PASS','explicit 34-field','Gameplay display upgrade must use five built-in defaults']:self.assertIn(token,native)
