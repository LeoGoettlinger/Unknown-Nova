"""Source and exact-target contracts only; generation/network/render/runtime acceptance is separate."""
import importlib.util
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / 'unknown-nova/Spectre-26.2/src/main/java'
ORE = JAVA / 'net/spectre/client/module/impl/render/ore'

class OrePredictionContracts(unittest.TestCase):
    def test_existing_module_retains_received_scanner_and_defaults(self):
        text = (JAVA/'net/spectre/client/module/impl/render/BlockEspModule.java').read_text()
        self.assertIn('new ModeSetting("Block Source", "Received blocks", "Received blocks", "Seed prediction")', text)
        for part in ['implements ChunkScanner.Consumer, HudOverlayProvider', 'ChunkScanner.register(this)', 'this.layer.render(event, this.style', 'this.sBlockColors', 'prediction.disconnect()', 'OrePredictionView.world(', 'OrePredictionView.hud(']:
            self.assertIn(part, text)
        for path in JAVA.rglob('*Module.java'):
            self.assertNotIn('super("ore-prediction"', path.read_text())
        self.assertIn('BlockEspModule.closePrediction()', (JAVA/'net/spectre/client/SpectreClientMod.java').read_text())

    def test_controls_keep_seed_private_and_existing_spectre_widgets(self):
        text = (ORE/'OrePredictionControls.java').read_text()
        self.assertIn('seed.privateValue()', text)
        for control in ['StringSetting', 'ColorSetting', 'NumberSetting', 'ActionSetting']:
            self.assertIn(control, text)
        self.assertIn('state.seed=seed.get()', text)
        self.assertNotIn('ImGui.begin', text)
        view = (ORE/'OrePredictionView.java').read_text()
        for label in ['Original ore prediction', 'Not current-block proof']:
            self.assertIn(label, view)

    def test_worker_and_publication_are_bounded_and_client_world_reads_do_not_request_chunks(self):
        queue = (ORE/'PredictionQueue.java').read_text()
        for item in ['newSingleThreadExecutor', 'this(factory,512,250_000)', 'pending!=null', 'revision.incrementAndGet()', 'generator=factory.open(seed)', 'if(token!=revision.get())releaseGenerator()', 'Thread.currentThread()!=owner']:
            self.assertIn(item, queue)
        controller = (ORE/'OrePredictionController.java').read_text()
        for item in ['MAX_PUBLISHED_MARKERS=8192', 'Level.OVERWORLD', 'mc.level!=level', 'nextSeed!=seed', 'found.sort(', 'mc.level.hasChunkAt(marker.pos())', 'queue.reset()']:
            self.assertIn(item, controller)
        self.assertNotIn('mc.level.getChunk(', controller)
        self.assertNotIn('.send(', controller)

    def test_owned_scratch_full_generation_and_no_gameplay_loop_or_tag_commit(self):
        scratch = (ORE/'PredictionScratch.java').read_text()
        for item in ['LocalFiles.directory(parent)', 'Files.createTempDirectory(', 'Files.walkFileTree(path', 'Files.delete(directory)']:
            self.assertIn(item, scratch)
        self.assertNotIn('FOLLOW_LINKS,', scratch)
        generator = (ORE/'VanillaOreGenerator.java').read_text()
        for item in ['packs.setSelected(List.of("vanilla"))', 'server.overworld().getChunk(chunkX, chunkZ)', 'requests >= 128', 'requests % 8', 'data.setInitialized(true)', 'closeResource(scratch,', 'closeResource(storage,', 'closeResource(stem,']:
            self.assertIn(item, generator)
        for forbidden in ['.updateStaticRegistryTags(', '.runServer(', '.spin(', '.startTcpServerListener(', '.tickServer(']:
            self.assertNotIn(forbidden, generator)
        self.assertIn('PredictionScratch.create(scratchParent)', generator)
        self.assertIn('createAccess("prediction")', generator)

    def test_exact_26_3_migrations_do_not_change_foundation_or_optional_target(self):
        spec = importlib.util.spec_from_file_location('ore_port_source', ROOT/'unknown-nova/tools/prepare-port-sources.py')
        module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
        config = json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
        text = (ORE/'VanillaOreGenerator.java').read_text()
        transformed = module.transform(text, module.replacements_for('26.3', config))
        for before, after in [('RegistryLayer.WORLDGEN', 'RegistryLayer.WORLD'), ('RegistryDataLoader.WORLDGEN_REGISTRIES', 'RegistryDataLoader.WORLD_REGISTRIES'), ('new com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService(Proxy.NO_PROXY)', 'com.mojang.authlib.services.MinecraftServicesDiscoveryService.create(Proxy.NO_PROXY)')]:
            self.assertIn(before, text); self.assertNotIn(before, transformed); self.assertIn(after, transformed)
            self.assertNotIn(before, config['replacements'])
            self.assertNotIn(before, config['target_replacements']['26.4.1'])
        evidence = json.loads((ROOT/'migration/ORE-PREDICTION-API.json').read_text())
        self.assertEqual(set(evidence['targets']), {'26.2','26.3'})
        self.assertIn('CompletableFuture<RegistryAccess.Frozen>', evidence['registry_load_contract'])
