"""Pinned six-feature wiring and mutation boundaries, not substitute game evidence."""
import hashlib
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT / 'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'

class FreecamContinuation(unittest.TestCase):
    def test_pins_identity_defaults_and_explicit_seven_field_upgrade(self):
        meta = json.loads((ROOT/'provenance/freecam-continuation.json').read_text())
        self.assertFalse(meta['all_three_clients_complete'])
        self.assertEqual(len(meta['six_feature_areas']), 6)
        self.assertEqual(len(meta['new_profile_fields']), 7)
        current = json.loads((ROOT/meta['superseded_by']).read_text()) if meta.get('superseded_by') else meta
        for item in meta['reference_files'] + current['implementation_files']:
            self.assertEqual(hashlib.sha256((ROOT/item['path']).read_bytes()).hexdigest(), item['sha256'], item['path'])
        runtime = (JAVA/'FreecamModule.java').read_text()
        profiles = (ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        self.assertEqual(runtime.count('new ModuleDefinition('), 1)
        for key in meta['new_profile_fields']:
            self.assertIn('"'+key+'"', profiles)
            name = key.rsplit('.', 1)[1]
            if name == 'camera-jump-range':
                self.assertIn('64,1,128)', runtime)
            else:
                self.assertRegex(runtime, r'Setting.flag\("'+name+r'",[^\n]*?false\)')
        additive = profiles.split('ADDITIVE_KEYS=Set.of(', 1)[1].split(');', 1)[0]
        self.assertEqual(len(re.findall(r'"([^"]+)"', additive)), 399)

    def test_three_new_hooks_are_required_and_observe_without_cancelling_motion_or_packets(self):
        config = json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(len(config['client']), 40)
        self.assertTrue(config['required'])
        self.assertEqual(config['injectors']['defaultRequire'], 1)
        verify = (ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        self.assertIn('MAX_ENTRIES=384', verify)
        for name, method, phase in [('Fov','getFieldOfViewModifier','RETURN'),('Move','move','HEAD'),('Correction','handleMovePlayer','RETURN')]:
            hook = 'Freecam'+name+'Mixin'
            self.assertEqual(config['client'].count(hook), 1)
            self.assertIn(hook+'.class', verify)
            source = (JAVA/'mixin'/f'{hook}.java').read_text()
            self.assertIn('method="'+method+'"', source)
            self.assertIn('@At("'+phase+'")', source)
            self.assertIn('require=1', source)
            self.assertNotIn('require=0', source)
            if name != 'Fov':
                for forbidden in ['cancellable=true','ci.cancel','setReturnValue','setDeltaMovement','send(']:
                    self.assertNotIn(forbidden, source)
        self.assertIn('FreecamModule.staticBob() || ViewModules.suppressMotion(false)', (JAVA/'NovaRendering.java').read_text())
        camera = (JAVA/'mixin/FreecamCameraMixin.java').read_text()
        self.assertIn('FreecamModule.cameraYaw(partial),FreecamModule.cameraPitch(partial)', camera)

    def test_camera_jump_is_bounded_loaded_only_and_never_uses_block_interaction(self):
        source = (JAVA/'FreecamModule.java').read_text()
        for token in ['entrySneaking=mc.options.keyShift.isDown()', '!mc.player.getAbilities().flying', 'previousYaw=yaw;previousPitch=pitch', 'o.mc.getConnection()!=listener', '!o.mc.isSameThread()', 'target!=o.mc.player', 'FreecamMotion.requestedHorizontal(delta.x,delta.z)', 'options.keyPickItem.consumeClick()', 'ClipContext.Block.OUTLINE', 'ClipContext.Fluid.NONE', 'level.hasChunkAt(', 'level.clip(', 'FreecamMotion.cameraJump(', 'previous=position;cameraJumps++', 'while(key.consumeClick())']:
            self.assertIn(token, source)
        self.assertLess(source.index('level.hasChunkAt('), source.index('level.clip('))
        for forbidden in ['.setPos(', '.setDeltaMovement(', '.send(', '.getChunk(', '.setHealth(', '.setClipboard(', '.getServer(', '.flying=', '.mayfly=', 'fovEffectScale().set(', 'bobView().set(', 'useItemOn(']:
            self.assertNotIn(forbidden, source)
        # Cleanup drains only; a queued pick must not initiate a camera jump on disable.
        cleanup = source.split('private void suppressActions(){',1)[1].split('private static void release',1)[0]
        self.assertNotIn('jumpCamera()', cleanup)
        self.assertIn('FreecamModule.drainActions()', (JAVA/'mixin/FreecamInputMixin.java').read_text())

    def test_combined_core_and_native_fixtures_are_executed(self):
        core = ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core'
        combined = (core/'CombinedContracts.java').read_text()
        self.assertIn('freecamContinuation();', combined.split('public static void main(',1)[1])
        for token in ['interpolateRotation(179,0,-179,0,.5f)', 'cameraJump(p,p,129)', 'requestedHorizontal(Double.NaN,1)']:
            self.assertIn(token, combined)
        profiles = (core/'ProfileContracts.java').read_text()
        self.assertIn('freecamContinuationUpgrade(temp);', profiles.split('public static void main(',1)[1])
        for token in ['missing<=options.size()', 'review.additions().size()==(missing==options.size()?7:1)', 'camera-position','d:128.0']:
            self.assertIn(token, profiles)
        native = (ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testFreecamNoWorld(client)', 'definition.settings().size()!=17', 'followupReview.additions().size()!=7', '"d:64.0":"b:false"', 'extra.size()!=15']:
            self.assertIn(token, native)

    def test_real_world_fixture_is_wired_and_does_not_fake_successful_packet_motion_hooks(self):
        root = ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric'
        self.assertIn('new WorldInventorySmokeFreecam(context,world,nova,this::check).run();', (root/'WorldInventorySmoke.java').read_text())
        fixture = (root/'WorldInventorySmokeFreecam.java').read_text()
        self.assertIn('            continuation();', fixture)
        for token in ['retained entry sneak', 'camera.continuationCounters()[2]>fov', 'camera.continuationCounters()[6]>rotations', 'pressKey(o->o.keyPickItem)', 'camera.continuationCounters()[4]>jumps', 'tp(114.5,221,114.5)', 'camera.continuationCounters()[0]==corrections+1', 'p.setDeltaMovement(new Vec3(.2,0,0))', 'camera.continuationCounters()[1]==requested+1', 'UNKNOWN_NOVA_FREECAM_CONTINUATION_WORLD_PASS', 'authoritative server player', 'exact profile']:
            self.assertIn(token, fixture)
        for forbidden in ['FreecamModule.receivedCorrection(', 'FreecamModule.requestedMove(', 'FreecamModule.staticFov(', 'FreecamModule.staticBob(', 'FreecamModule.drainActions(', 'camera.onTick(', '.registry().tick(']:
            self.assertNotIn(forbidden, fixture)
