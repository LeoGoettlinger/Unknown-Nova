"""Pinned donor inputs and strict hook/settings/fixture wiring, not game or GPU proof."""
import hashlib
import json
from pathlib import Path
import re
import unittest
ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'

class AmbienceFog(unittest.TestCase):
    def test_reference_and_current_tree_integrity(self):
        meta=json.loads((ROOT/'provenance/ambience-fog.json').read_text())
        self.assertFalse(meta['all_three_clients_complete'])
        self.assertEqual(len(meta['six_feature_areas']),6)
        self.assertEqual(len(meta['new_profile_fields']),20)
        for item in meta['reference_files']+meta['implementation_files']:
            self.assertEqual(hashlib.sha256((ROOT/item['path']).read_bytes()).hexdigest(),item['sha256'],item['path'])
        runtime=(JAVA/'TimeChangerModule.java').read_text()
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in meta['new_profile_fields']:
            self.assertIn('"'+key+'"',profile)
            self.assertIn('"'+key.rsplit('.',1)[1]+'"',runtime)
        self.assertEqual(runtime.count('new ModuleDefinition('),1)
        for key in ['fog-environment-range','fog-render-range','fog-sky-range','fog-cloud-range','fog-final-color','fog-background-color']:
            self.assertRegex(runtime,r'Setting.flag\("'+key+r'",[^\n]*false\)')
        keys=re.findall(r'"([^"]+)"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0])
        self.assertEqual(len(keys),399);self.assertEqual(len(set(keys)),399)

    def test_exact_three_class_growth_and_two_mandatory_mixins(self):
        verify=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        self.assertIn('MAX_ENTRIES=384',verify)
        self.assertIn('VisualClock$FogRange.class',verify)
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(len(config['client']),40);self.assertTrue(config['required']);self.assertEqual(config['injectors']['defaultRequire'],1)
        for name in ['AmbienceFogMixin','AmbienceBackgroundMixin']:
            self.assertEqual(config['client'].count(name),1);self.assertIn(name+'.class',verify)
        fog=(JAVA/'mixin/AmbienceFogMixin.java').read_text()
        self.assertIn('method="setupFog",at=@At("RETURN")',fog)
        self.assertIn('method="updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"',fog)
        self.assertIn('argsOnly=true',fog);self.assertIn('require=1',fog)
        self.assertFalse((JAVA/'mixin/AmbienceBackgroundMixin.java').exists())
        for target,owner in [('26.2','com/mojang/blaze3d/systems/CommandEncoder'),('26.3','com/mojang/renderpearl/api/commands/CommandEncoder')]:
            path=ROOT/f'unknown-nova/fabric/src/mc{target}/java/dev/unknownnova/fabric/mixin/AmbienceBackgroundMixin.java'
            source=path.read_text();self.assertIn('method="lambda$render$0"',source)
            self.assertIn(owner+';clearColorAndDepthTextures',source)
            self.assertIn('index=1,require=1,allow=1',source);self.assertNotIn('require=0',source)
            self.assertNotIn('lambda$addMainPass$',source)

    def test_own_world_render_only_and_no_retained_render_objects(self):
        source=(JAVA/'TimeChangerModule.java').read_text()
        part=source.split('private static TimeChangerModule fogOwner()',1)[1].split('public interface Clock',1)[0]
        for token in ['!self.mc.isSameThread()','self.mc.level==null','self.mc.getCameraEntity()!=self.mc.player','!self.mc.player.isAlive()','fog.environmentalStart=range.start()','fog.renderDistanceEnd=range.end()','fog.skyEnd=','fog.cloudEnd=','new org.joml.Vector4f','self.backgroundAlpha.value()!=0','VisualClock.opacity(self.finalAlpha.value())']:
            self.assertIn(token,part)
        for forbidden in ['.setPos(','.setDeltaMovement(','.send(','.setClipboard(','.getServer(','.removeEffect(','.options.','fogEnabled=','static FogData','static org.joml.Vector4f']:
            if forbidden=='static org.joml.Vector4f':
                self.assertNotRegex(part,r'static org\.joml\.Vector4f\s+\w+\s*[;=]')
            else:self.assertNotIn(forbidden,part)
        self.assertIn('private final float[] fogValues=new float[14]',source)
        self.assertIn('return fogValues.clone()',source)
        self.assertNotIn('original.set(',part)

    def test_core_profile_and_native_fixture_execution(self):
        base=ROOT/'unknown-nova'
        environment=(base/'core/src/test/java/dev/unknownnova/core/EnvironmentContracts.java').read_text()
        self.assertIn('fogRanges();',environment.split('public static void main(',1)[1])
        for token in ['fogRange(b,a,min,max)','new VisualClock.FogRange(Float.NaN,1)','VisualClock.opacity(256)']:
            self.assertIn(token,environment)
        profiles=(base/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        self.assertIn('fogUpgrade(temp);',profiles.split('public static void main(',1)[1])
        for token in ['missing<=options.size()','missing==options.size()?20:1','fog-observed','reversed.put("setting.time-changer.fog-environment-near"']:
            self.assertIn(token,profiles)
        native=(base/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testAmbienceNoWorld(client);','d.settings().size()!=40','extra.size()!=39','UNKNOWN_NOVA_FOG_SCREEN_PASS','prepareUpgrade(fogText).additions().size()!=20','No-world fog delegation']:
            self.assertIn(token,native)

    def test_ordinary_world_consumers_not_direct_successful_bridges(self):
        base=ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric'
        self.assertIn('new WorldInventorySmokeAmbience(context,world,nova,this::check).run();',(base/'WorldInventorySmoke.java').read_text())
        fixture=(base/'WorldInventorySmokeAmbience.java').read_text()
        for token in ['fogContinuation();','module.fogDelegated(p)>before','module.fogChanged(p)>changed[p]','fogExpected(p,module.fogValues())','equal minimum range','equal maximum range','transparent background delegates','final fog alpha0','disabled module delegates fog','UNKNOWN_NOVA_FOG_WORLD_PASS','authoritative server clock','exact profile']:
            self.assertIn(token,fixture)
        for forbidden in ['TimeChangerModule.fogData(','TimeChangerModule.fogColor(','TimeChangerModule.backgroundColor(','registry().tick(','modules.tick(']:
            self.assertNotIn(forbidden,fixture)
