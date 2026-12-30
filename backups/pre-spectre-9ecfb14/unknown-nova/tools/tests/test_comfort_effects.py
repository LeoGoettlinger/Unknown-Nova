"""Required six render-effect boundaries and explicit archive growth; not GPU/gameplay proof."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class ComfortEffects(unittest.TestCase):
    def test_identity_settings_and_pins(self):
        d=json.loads((ROOT/'provenance/comfort-effects.json').read_text());self.assertFalse(d['all_three_clients_complete']);self.assertEqual(len(d['six_feature_areas']),6);self.assertEqual(len(d['new_profile_fields']),6)
        current=json.loads((ROOT/d['superseded_by']).read_text()) if d.get('superseded_by') else d
        for r in d['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/r['path']).read_bytes()).hexdigest(),r['sha256'])
        s=(JAVA/'ViewModules.java').read_text();self.assertEqual(s.count('super("camera-comfort"'),1)
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for field in d['new_profile_fields']:
            self.assertIn('"'+field+'"',profile);key=field.rsplit('.',1)[1];self.assertRegex(s,'Setting.flag\\("'+key+'",[^\n]*?false\\)')
    def test_six_required_hooks_and_precise_limits(self):
        hud=(JAVA/'mixin/ZoomHudMixin.java').read_text();camera=(JAVA/'mixin/CameraComfortMixin.java').read_text();activation=(ROOT/'unknown-nova/fabric/src/mc26.3/java/dev/unknownnova/fabric/mixin/ComfortActivationMixin.java').read_text()
        self.assertIn('method="extractConfusionOverlay",at=@At("HEAD"),cancellable=true,require=1',hud);self.assertIn('NovaRendering.suppressNauseaOverlay()',hud)
        self.assertIn('Ljava/lang/Math;max(FF)F',camera);self.assertIn('NovaRendering.nauseaWarp(original)',camera)
        self.assertIn('method="displayItemActivation",at=@At("HEAD"),cancellable=true,require=1',activation);self.assertIn('item.is(Items.TOTEM_OF_UNDYING)',activation)
        weather=(JAVA/'mixin/ComfortWeatherMixin.java').read_text();self.assertIn('state.intensity=0;return false',weather);self.assertIn('level.getRainLevel(partial)>0',weather)
        fog=(JAVA/'mixin/ComfortEffectFogMixin.java').read_text();self.assertIn('original && !NovaRendering.suppressRenderEffect',fog);self.assertIn('MobEffects.BLINDNESS?3',fog);self.assertIn('MobEffects.DARKNESS?4',fog)
        self.assertIn('original && !NovaRendering.suppressRenderEffect(5,original)',(JAVA/'mixin/ComfortFogMixin.java').read_text())
        view=(JAVA/'ViewModules.java').read_text();effect=view.split('static boolean suppressEffect(',1)[1].split('private int hurtSuppressed',1)[0]
        for token in ['!active.mc.isSameThread()','active.mc.getCameraEntity()==active.mc.player','!FreecamModule.active()','if(world && player && original)']:self.assertIn(token,effect)
        for token in ['setWeather','removeEffect','setHealth','setItemSlot','setClipboard','options.gamma().set']:self.assertNotIn(token,effect)
    def test_all_fixtures_execute_and_archive_growth_is_exact(self):
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(len(config['client']),40)
        verify=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text();self.assertIn('MAX_ENTRIES=384',verify)
        for name in ['ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin']:
            self.assertEqual(config['client'].count(name),1);self.assertIn(name+'.class',verify);self.assertIn('require=1',(JAVA/'mixin'/f'{name}.java').read_text())
        for target,owner in [('26.2','net.minecraft.client.renderer.GameRenderer'),('26.3','net.minecraft.client.player.LocalPlayer')]:
            activation=(ROOT/f'unknown-nova/fabric/src/mc{target}/java/dev/unknownnova/fabric/mixin/ComfortActivationMixin.java').read_text();self.assertIn('@Mixin('+owner+'.class)',activation);self.assertIn('require=1',activation)
        core=ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core';self.assertIn('effectSelectors();',(core/'ViewContracts.java').read_text());self.assertIn('comfortEffectUpgrade(temp);',(core/'ProfileContracts.java').read_text())
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testComfortEffectsNoWorld(client);','d.settings().size()!=14','subList(8,14)','UNKNOWN_NOVA_COMFORT_EFFECT_SCREEN_PASS']:self.assertIn(token,native)
        fixture=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeComfortEffects.java').read_text()
        for token in ['nauseaOverlay(true)>overlayHidden','nauseaWarp(true)>warpHidden','p.hurtServer(','pop();','exercise(2)','exercise(3)','exercise(4)','exercise(5)','MobEffects.BLINDNESS','MobEffects.DARKNESS','original.isInfiniteDuration()||duration>0','UNKNOWN_NOVA_COMFORT_EFFECT_WORLD_PASS']:self.assertIn(token,fixture)
        for token in ['NovaRendering.suppressRenderEffect(','.registry().tick(','.getDeclaredMethod(','.invoke(']:self.assertNotIn(token,fixture)
        self.assertIn('new WorldInventorySmokeComfortEffects(context,world,nova,this::check).run();',(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text())
