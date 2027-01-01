"""Exact-target source contracts; vanilla terrain ownership proven by recorded bytecode, not live parity."""
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('terrain_port',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
BASE=ROOT/'unknown-nova/Spectre-26.2/src/main/java'
FILES=['net/spectre/client/util/seedscan/SeedWorldgen.java','net/spectre/client/util/seedscan/OreSpec.java']
class TerrainPipeline263(unittest.TestCase):
    def generated(self,index):
        n=FILES[index];return PORT.transform_for_file((BASE/n).read_text(),'26.3',n,CONFIG)
    def test_complete_vanilla_registry_graph_replaces_incomplete_manual_bootstrap(self):
        text=self.generated(0)
        self.assertIn('Provider lookup = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();',text)
        self.assertNotIn('new RegistrySetBuilder()',text)
        self.assertNotIn('.add(Registries.',text)
        for token in ['lookup.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD)',
                      'lookup.lookupOrThrow(Registries.NOISE)',
                      'lookup.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)',
                      'lookup.lookupOrThrow(Registries.PLACED_FEATURE).listElements()',
                      'lookup.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)',
                      'RandomState.create(lookup.lookupOrThrow(Registries.NOISE), seed, this.settings)']:
            self.assertIn(token,text)
        for bad in ['catch (', '.bindTags(', '.resetTags(', 'RegistryAccess.EMPTY']:
            self.assertNotIn(bad,text)
    def test_predictor_bootstrap_remains_seed_local_not_live_world_data(self):
        text=self.generated(0)
        start=text.index('private SeedWorldgen(long seed)');end=text.index('public static SeedWorldgen create(',start)
        constructor=text[start:end]
        for retained in ['this.seed = seed;', 'new NoiseBasedChunkGenerator(this.biomeSource, settingsHolder)',
                         'OreSpec.derive(steps, biomes, this.generator', 'new WorldOptions(seed, false, false)']:
            self.assertIn(retained,constructor)
        for forbidden in ['Minecraft.getInstance()', 'client.level', 'getServer()', '.registryAccess()',
                          'new MappedRegistry', 'registerForHolder', 'bindTag']:
            self.assertNotIn(forbidden,constructor)

    def test_whole_vanilla_pipeline_finishes_before_terrain_status(self):
        text=self.generated(0)
        start=text.index('public ProtoChunk generateTerrain(');end=text.index('public TerrainChunk terrain(',start)
        method=text[start:end]
        self.assertEqual(method.count('this.generator.buildTerrain('),1)
        self.assertIn('chunk, Blender.empty(), this.randomState, this.noStructures,\n         this.biomeManager, null, Set.of()).join();',method)
        positions=[method.index(t) for t in ['this.fillBiomes(chunk)','this.generator.buildTerrain(',').join();','chunk.setPersistedStatus(ChunkStatus.TERRAIN)','return chunk;']]
        self.assertEqual(positions,sorted(positions))
        self.assertNotIn('catch',method)  # failures must propagate, never return a fake complete chunk
        for obsolete in ['fillFromNoise','ChunkStatus.NOISE','ChunkStatus.SURFACE','ChunkStatus.CARVERS','this.carve(', 'void carve(', 'CarvingContext','ConfiguredWorldCarver','randomState.sampler()','getOrCreateCarvingMask']:
            self.assertNotIn(obsolete,text)
    def test_old_manual_carver_state_removed_but_seed_biomes_and_structure_isolation_kept(self):
        text=self.generated(0)
        self.assertNotIn('CARVER_REGISTRIES',text);self.assertNotIn('carverBiomes',text)
        for token in ['this.seed = seed','new WorldOptions(seed, false, false)',
                      'BiomeManager.obfuscateSeed(seed)','new BiomeManager(this::storedBiome, this.zoomSeed)',
                      'this.generator.createBiomes(this.randomState, Blender.empty(), this.noStructures, chunk).join()',
                      'if (this.storedBiomes.size() > 4096)', 'short[] quarts = new short[1536]',
                      'throw new UnsupportedOperationException("structure-free level: " + method)']:
            self.assertIn(token,text)
    def test_typed_ore_feature_and_replacement_accessors_keep_values(self):
        text=self.generated(1)
        for token in ['Feature configured = placed.feature().value()', 'configured instanceof OreFeature config',
                      'config.size()', 'config.discardChanceOnAirExposure()',
                      'for (BlockReplacement target : config.targetStates())', 'target.target()', 'VBlock.of(target.state())']:
            self.assertIn(token,text)
        for token in ['ConfiguredFeature','OreConfiguration','TargetBlockState','Feature.ORE']:
            self.assertNotIn(token,text)
    def test_ore_placement_biome_tag_and_unknown_format_rejection_unchanged(self):
        text=self.generated(1)
        for token in ['checkTags();','mods.size() != 4','throw unsupported(id, "second modifier")',
                      'throw unsupported(id, "third modifier")','throw unsupported(id, "fourth modifier")',
                      'throw unsupported(id, "first modifier " + first)',
                      'generator.getBiomeGenerationSettings(biome).hasFeature(placed)',
                      'carriers.size() == biomes.size() ? null : Set.copyOf(carriers)',
                      'tags.equals(Set.of("minecraft:base_stone_overworld"))',
                      '"minecraft:stone_ore_replaceables", "minecraft:deepslate_ore_replaceables"',
                      'if (!have.equals(want))', 'RuleTest.CODEC.encodeStart', '"minecraft:tag_match"']:
            self.assertIn(token,text)
    def test_target_specific_tag_equality_remains_strict_without_mutating_live_tags(self):
        text=self.generated(1)
        self.assertIn('expect(BlockTags.DEEPSLATE_ORE_REPLACEABLES, Blocks.DEEPSLATE);',text)
        self.assertNotIn('expect(BlockTags.DEEPSLATE_ORE_REPLACEABLES, Blocks.DEEPSLATE, Blocks.TUFF);',text)
        for retained in ['expect(BlockTags.BASE_STONE_OVERWORLD, Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.TUFF, Blocks.DEEPSLATE)',
                         'expect(BlockTags.STONE_ORE_REPLACEABLES, Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE)',
                         'if (!have.equals(want))', 'throw new IllegalStateException("block tag "']:
            self.assertIn(retained,text)
        for forbidden in ['have.containsAll', 'want.containsAll', '.bindTags(', '.resetTags(', 'catch (IllegalStateException']:
            self.assertNotIn(forbidden,text)
        inventory=(ROOT/'unknown-nova/tools/describe-interaction-hooks.init.gradle').read_text()
        for retained in ['deepslate_ore_replaceables', 'height_specific_ore_replaceables', "MessageDigest.getInstance('SHA-256')", "zip.getEntry(path)"]:
            self.assertIn(retained,inventory)

    def test_other_targets_files_and_source_drift_remain_fail_closed(self):
        for n in FILES:
            source=(BASE/n).read_text()
            self.assertEqual(PORT.transform_for_file(source,'26.4.1',n,CONFIG),PORT.transform(source,PORT.replacements_for('26.4.1',CONFIG)))
            self.assertEqual(PORT.transform_for_file(source,'26.3','unrelated/Example.java',CONFIG),PORT.transform(source,PORT.replacements_for('26.3',CONFIG)))
            for before in CONFIG['target_file_replacements']['26.3'][n]:
                with self.subTest(file=n,before=before[:50]),self.assertRaises(ValueError):
                    PORT.transform_for_file(source.replace(before,'SOURCE DRIFT'),'26.3',n,CONFIG)
