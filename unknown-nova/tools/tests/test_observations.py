"""Passive-observation source/provenance wiring only, not Java/game success."""
import hashlib
import json
from pathlib import Path
import unittest
import zipfile
ROOT=Path(__file__).resolve().parents[2]
REPO=ROOT.parent
BASE=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class PassiveObservationContracts(unittest.TestCase):
    def test_references_are_hashed_and_spectre_scanner_is_not_integrated(self):
        data=json.loads((REPO/'provenance/passive-observations.json').read_text())
        self.assertEqual(data['canonical_ids'],['staff-detector','amethyst-scanner'])
        with zipfile.ZipFile(REPO/'donut-client-main.zip') as archive:
            for source in data['sources']:
                self.assertEqual(hashlib.sha256(archive.read('donut-client-main/'+source['path'])).hexdigest(),source['sha256'])
        active=(BASE/'ObservationModules.java').read_text()+(ROOT/'core/src/main/java/dev/unknownnova/core/features/combined/ObservationRules.java').read_text()
        for forbidden in ['PalettedContainer','GeodeGlowScan','Packet','getChunk(','sendCommand','sendChat','HttpClient','CompletableFuture','Thread.sleep','Files.']:
            self.assertNotIn(forbidden,active)
        self.assertIn('GPL-3.0-only / Spectre-derived: NOT integrated',json.dumps(data))
    def test_loaded_only_budget_and_lifecycle_are_explicit(self):
        code=(BASE/'ObservationModules.java').read_text()
        for token in ['level.isOutsideBuildHeight(sample) || !level.hasChunkAt(sample)','Blocks.BUDDING_AMETHYST','Blocks.AMETHYST_CLUSTER','getOnlinePlayers()','p.id(),p.name()','watch.clear();clearScan()','watch.clearSamples()']:
            self.assertIn(token,code)
        self.assertLess(code.index('!level.hasChunkAt(sample)'),code.index('level.getBlockState(sample)'))
        client=(BASE/'NovaClient.java').read_text()
        for token in ['new ObservationModules(modules)','observations.worldChanged()','literal("observe")','observations,0)']:self.assertIn(token,client)
        model=(ROOT/'core/src/main/java/dev/unknownnova/core/features/combined/ObservationRules.java').read_text()
        for token in ['BUDGET=128,LIMIT=32','LIMIT=32,HISTORY=64,MAX_PROFILES=1024','Wrong client thread','Duplicate profile UUID','ambiguous.contains(key)','!bound.add(id)','List.copyOf(hits)']:self.assertIn(token,model)
    def test_shared_screen_never_enables_saves_or_sends_coordinates(self):
        code=(BASE/'ObservationScreen.java').read_text()
        for token in ['setClipboard(hit.x()','watch().add(draft)','ValueReviewScreen.watchRemoval','ValueReviewScreen.watchHistory','private int rows()','!m.sampled()','nicht im Profilbestand','keine Staff-/Vanish-Garantie']:self.assertIn(token,code)
        for token in ['.enable(','.save(','.send(','.sendChat','.sendCommand','getBlockState(']:self.assertNotIn(token,code)
        settings=(BASE/'ModuleSettingsScreen.java').read_text()
        self.assertIn('ObservationModules.IDS.contains(definition.id())',settings)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_OBSERVATION_SCREEN_PASS:',native)
        self.assertIn('UNKNOWN_NOVA_OBSERVATION_WORLD_PASS:',world)
        self.assertIn('actual disconnect clears all transient roster identities',world)
        profiles=(ROOT/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        self.assertIn('no identity/history/scan data in profile',profiles)
