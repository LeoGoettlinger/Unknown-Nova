"""Appearance wiring guards only; Java, native extraction and world evidence are separate."""
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
CORE=ROOT/'core/src/main/java/dev/unknownnova/core'
FABRIC=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class ProgressAppearanceContracts(unittest.TestCase):
    def test_three_bounded_settings_preserve_default_palette_geometry_and_background(self):
        model=(CORE/'features/timers/ProgressMilestones.java').read_text()
        for token in ['"hud-scale"','100,50,200','"hud-palette"','0,0,2','"hud-opacity"','100,0,100','settings(){return List.of(stages,bases,x,y,scale,palette,opacity);']:
            self.assertIn(token,model)
        style=(CORE/'features/timers/ProgressStyle.java').read_text()
        for token in ['new Style(100,0,100)','(216*scalePercent+99)/100','(124*scalePercent+99)/100','0xffb694ec','0xffe879b9','242*opacityPercent','0x001f162b']:
            self.assertIn(token,style)
        for token in ['CountdownTimers','ModuleRegistry','Files.','Minecraft','Thread']:
            self.assertNotIn(token,style)
    def test_shared_renderer_scales_whole_card_but_only_background_alpha(self):
        source=(FABRIC/'TimerHud.java').read_text()
        for token in ['module.milestones().appearance()','ProgressStyle.Style style','g.pose().pushMatrix()','g.pose().translate(','g.pose().scale(style.scale(),style.scale())','style.background()','style.stageColor()','style.barColor()','finally{g.pose().popMatrix();g.disableScissor();}']:
            self.assertIn(token,source)
        self.assertEqual(source.count('style.background()'),1)
        preview=(FABRIC/'HudLayoutScreen.java').read_text()
        for token in ['style(c).width()','style(c).height()','b.height()),style(c))','card().scale.revision()!=dragScaleRevision','anchorScaleRevisions.equals(scaleRevisions())']:
            self.assertIn(token,preview)
        model=(CORE/'features/timers/ProgressMilestones.java').read_text()
        for token in ['progress.scale.revision()','placement.cancel()','scaleRevision=current','geometryCurrent() && placement.finish(']:self.assertIn(token,model)
    def test_native_controls_are_reachable_without_module_activation_or_persistence(self):
        source=(FABRIC/'ProgressScreen.java').read_text()
        for token in ['static final class Appearance','new Appearance(this,module)','model::setScalePercent','model::setOpacityPercent','model.setPalette(','"Nova","Ozean","Abend"','new Preview(this,module)']:
            self.assertIn(token,source)
        for token in ['.enable(','.start(','.save(','.load(','Files.']:
            self.assertNotIn(token,source)
        self.assertIn('new ProgressScreen.Appearance(this,feature)',(FABRIC/'TimerScreen.java').read_text())
    def test_profiles_require_explicit_review_with_builtin_not_live_style_defaults(self):
        manager=(CORE/'profiles/ProfileManager.java').read_text()
        for key in ['hud-scale','hud-palette','hud-opacity']:self.assertIn('"setting.progress-timers.'+key+'"',manager)
        contracts=(ROOT/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        for token in ['optional.size()==34','staged.additions().size()==34','mask<8','manager.load("appearance")','new ProgressStyle.Style(180,2,30)','rejects(()->manager.prepareImport']:
            self.assertIn(token,contracts)
        proof=json.loads((ROOT.parent/'provenance/progress-appearance.json').read_text())
        self.assertEqual(proof['canonical_module_count'],19)
        self.assertEqual(proof['explicit_known_additive_profile_fields'],34)
        self.assertEqual(proof['new_profile_setting_keys'],['setting.progress-timers.'+key for key in ['hud-scale','hud-palette','hud-opacity']])
        self.assertIn('scale ABA invalidates deferred geometry',(ROOT/'core/src/test/java/dev/unknownnova/core/MilestoneContracts.java').read_text())
    def test_native_and_real_world_probes_cover_controls_geometry_and_extraction(self):
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_PROGRESS_APPEARANCE_SCREEN_PASS','testProgressAppearance(client)','Dedicated preview scale ABA must cancel','Shared preview scale ABA must cancel','TimerHud.lastStyle()','new ProgressScreen.Appearance(workspace,timers)','one hundred twenty-three themed screens']:
            self.assertIn(token,native)
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_PROGRESS_APPEARANCE_WORLD_PASS','testProgressAppearance();','expected.equals(TimerHud.lastStyle())','nova-progress-style-preview-','nova-progress-style-layout-','appearance leaves manual counters, module and countdown state unchanged']:
            self.assertIn(token,world)
        self.assertNotIn('modules().tick()',world)
if __name__=='__main__':unittest.main()
