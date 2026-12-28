"""Feature checklist/wiring contracts; not a substitute for required game execution."""
import json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class FreecamParity(unittest.TestCase):
    def test_full_source_checklist_and_no_hud_substitute(self):
        d=json.loads((ROOT/'provenance/freecam.json').read_text());self.assertGreaterEqual(len(d['feature_checklist']),19);self.assertEqual(len(d['reference_files']),9)
        s=(JAVA/'FreecamModule.java').read_text()
        for t in ['Setting.decimal("speed"','Setting.decimal("boost"','makeJump()','player.input=neutral','stopDestroyBlock()','player.isUsingItem()','scope.own(this::restore)','player.input==neutral','while(key.consumeClick())','keyHotbarSlots','mc.crosshairPickEntity=null','isWindowActive()','suppressActions()']:self.assertIn(t,s)
        for t in ['.setPos(','.setDeltaMovement(','.getAbilities(','.send(','.setClipboard(','HudCards','HudElementRegistry']:self.assertNotIn(t,s)
        self.assertNotIn('freecam',(JAVA/'HudLayoutScreen.java').read_text())
    def test_exact_reviewed_archive_growth(self):
        verifier=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text();self.assertIn('MAX_ENTRIES=336',verifier);self.assertIn('archive316 entries +11 reviewed Freecam classfiles',verifier)
        for name in ['FreecamMotion$Position.class','FreecamMotion$Rotation.class','FreecamModule$1.class']:self.assertIn(name,verifier)
    def test_exact_required_hooks(self):
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text());self.assertTrue(config['required']);self.assertEqual(config['injectors']['defaultRequire'],1)
        for name in ['Camera','Mouse','Input','Hand','Overlay','Body']:
            c='Freecam'+name+'Mixin';self.assertEqual(config['client'].count(c),1)
            paths=[ROOT/f'unknown-nova/fabric/src/mc{target}/java/dev/unknownnova/fabric/mixin/{c}.java' for target in ['26.2','26.3']] if name=='Body' else [JAVA/'mixin'/f'{c}.java']
            for path in paths:
                s=path.read_text();self.assertIn('require=1',s);self.assertNotIn('require=0',s)
        self.assertIn('ScreenEffectRenderer.class',(JAVA/'mixin/FreecamOverlayMixin.java').read_text())
        self.assertIn('method="submit"',(JAVA/'mixin/FreecamOverlayMixin.java').read_text())
        camera=(JAVA/'mixin/FreecamCameraMixin.java').read_text()
        for t in ['alignWithEntity','extractRenderState','detached=true']:self.assertIn(t,camera)
        actions=(JAVA/'mixin/FreecamInputMixin.java').read_text()
        for t in ['handleKeybinds','startUseItem','continueAttack','pickBlockOrEntity','startAttack','method="pick"']:self.assertIn(t,actions)
    def test_lifecycle_automation_and_executable_fixtures(self):
        boot=(JAVA/'NovaClient.java').read_text()
        for t in ['new FreecamModule(modules)','freecam.reconcile()','freecam.worldChanged()','freecam.close()']:self.assertIn(t,boot)
        for name in ['InventoryModules','UtilityModules']:self.assertIn('FreecamModule.active()',(JAVA/f'{name}.java').read_text())
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('freecamMotion();',core.split('public static void main(',1)[1])
        profile=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('freecamUpgrade(temp);',profile.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for t in ['testFreecamNoWorld(client)','UNKNOWN_NOVA_FREECAM_SCREEN_PASS','actual fifty-two-feature bootstrap','one hundred thirty-eight themed screens']:self.assertIn(t,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for t in ['testFullFreecam();','UNKNOWN_NOVA_FREECAM_WORLD_PASS','freecamVanillaCall(client,"startAttack")','authoritative server body','freecam input ownership loss','freecam refuses real manual item use','actual disconnect clears freecam']:self.assertIn(t,world)
if __name__=='__main__':unittest.main()
