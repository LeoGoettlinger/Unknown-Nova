"""Inventory/source wiring checks, not Minecraft runtime or complete donor parity."""
import hashlib
import json
from pathlib import Path
import re
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / 'unknown-nova/Spectre-26.2/src/main/java'


class DonutIntegrationContracts(unittest.TestCase):
    def test_inventory_covers_every_uploaded_donor_module_without_false_parity(self):
        inventory = json.loads((ROOT/'migration/DONUT-INTEGRATION.json').read_text())
        with zipfile.ZipFile(ROOT/inventory['source_archive']) as archive:
            config = next(p for p in archive.namelist() if p.endswith('/config/ClientConfig.java'))
            fields = re.findall(r'public \w+Settings (\w+) =', archive.read(config).decode())
        self.assertEqual(set(fields), {m['donor'] for m in inventory['modules']})
        self.assertFalse(inventory['all_module_parity_accepted'])
        self.assertFalse(inventory['six_feature_batch_accepted'])
        self.assertFalse(inventory['runtime_acceptance'])
        for path, digest in inventory['adapted_source_sha256'].items():
            self.assertEqual(hashlib.sha256((ROOT/path).read_bytes()).hexdigest(), digest, path)
        for new_id in ['sound-detector','progress-bar']:
            matches=[]
            for path in JAVA.rglob('*Module.java'):
                if re.search(r'super\("'+new_id+r'"',path.read_text()): matches.append(path)
            self.assertEqual(len(matches),1,new_id)

    def test_sound_routes_are_actually_dispatched_after_vanilla_and_subscribe_to_pre(self):
        bridge=(JAVA/'com/example/client/mixin/MixinClientPacketListener.java').read_text()
        module=(JAVA/'net/spectre/client/module/impl/misc/SoundDetectorModule.java').read_text()
        for method in ['SoundEvent','SoundEntityEvent','BlockEvent','LevelEvent','BlockDestruction','EntityEvent','DamageEvent','Explosion','StopSoundEvent']:
            self.assertIn(f'@Inject(method = "handle{method}", at = @At("RETURN"))',bridge)
            self.assertIn(f'private void nova$after{method}',bridge)
        self.assertIn('on(PacketAppliedEvent.TYPE, Stage.PRE',module)
        self.assertIn('SoundCapture.forgetChunk',module)
        self.assertIn('engine.reset(); SoundCapture.clear()',module)
        self.assertNotIn('.send(',module)
        mixins=json.loads((ROOT/'unknown-nova/Spectre-26.2/src/main/resources/spectre.mixins.json').read_text())
        self.assertIn('MixinDonutSoundLocal',mixins['client'])
        self.assertIn('MixinDonutAvatarPrivacy',mixins['client'])

    def test_privacy_enhances_existing_module_and_does_not_mutate_game_inventory(self):
        module=(JAVA/'net/spectre/client/module/impl/misc/NoInvLeakModule.java').read_text()
        hands=(JAVA/'com/example/client/mixin/MixinHandsItemInHandRenderer.java').read_text()
        avatar=(JAVA/'com/example/client/mixin/MixinDonutAvatarPrivacy.java').read_text()
        self.assertIn('"hide-held-items"',module)
        self.assertIn('NoInvLeakModule.hidesHeldItems() ? ItemStack.EMPTY : original',hands)
        self.assertIn('avatar != Minecraft.getInstance().player',avatar)
        self.assertNotIn('getInventory()',avatar)
        self.assertNotIn('.send(',avatar)

    def test_visible_brand_paths_use_selected_logo_instead_of_character_geometry(self):
        gui=JAVA/'net/spectre/client/gui'
        for name in ['HudEmblem','SpectreSplash']:
            text=(gui/(name+'.java')).read_text()
            self.assertIn('SpectreBrand.mark(',text)
            self.assertNotIn('WorkspaceMascot.draw',text)
        brand=(gui/'SpectreBrand.java').read_text()
        self.assertIn('var image=logo()',brand)
        self.assertIn('dl.addImage(',brand)
        self.assertIn('/assets/unknownnova/backdrop.png',brand)
        self.assertNotIn('WorkspaceMascot.draw',brand)
        click=(gui/'ClickGuiRenderer.java').read_text()
        self.assertIn('SpectreBrand.mark(dl, bx + bodyW - 58',click)
        self.assertNotIn('studioColor(0xCBDC56',click)

    def test_timer_engine_has_no_persisted_clock_or_per_tick_disk_io(self):
        engine=(JAVA/'net/spectre/client/module/impl/render/progress/ProgressTimers.java').read_text()
        self.assertIn('System::nanoTime',engine)
        self.assertIn('WeakHashMap',engine)
        self.assertNotIn('Files.',engine)
        self.assertNotIn('currentTimeMillis',engine)
        module=(JAVA/'net/spectre/client/module/impl/render/ProgressBarModule.java').read_text()
        self.assertIn('remaining-millis',module)
        self.assertIn('ProgressTimers.captureAndPause(state)',module)
        self.assertIn('30_000_000_000L',module)
        self.assertNotIn('Files.',module)
