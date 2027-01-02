"""Material consumers generated-source contracts, not resource-pack/OIT/GPU acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('material_port',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
BASE=ROOT/'unknown-nova/Spectre-26.2/src/main/java'
FILES=['net/spectre/client/builder/GhostBlocks.java','net/spectre/client/map/AtlasModels.java',
       'net/spectre/client/module/impl/render/character/WornCharacter.java']
class MaterialSemantics263(unittest.TestCase):
    def generated(self,i):
        name=FILES[i];return PORT.transform_for_file((BASE/name).read_text(),'26.3',name,CONFIG)
    def test_direction_override_precedes_geometric_direction_not_boolean_shade(self):
        for i in [0,1]:
            text=self.generated(i)
            self.assertIn('switch(q.materialInfo().shadeDirectionOverride()!=null?q.materialInfo().shadeDirectionOverride():q.direction())',text)
            self.assertNotIn('.shade()',text)
        self.assertIn('case DOWN->.55F;case EAST,WEST->.8F;default->.9F;',self.generated(0))
        self.assertIn('case UP->1f;case DOWN->.50f;case EAST->.84f;case WEST->.69f;case SOUTH->.77f;case NORTH->.91f;',self.generated(1))
        self.assertIn('texture(sprite.contents().name()),tint,shade,d)',self.generated(1))
    def test_emissive_false_uses_verified_same_bifunction_alias_not_true_default(self):
        text=self.generated(0)
        self.assertIn('RenderTypes.breezeEyes(batch.getKey())',text)
        self.assertIn('RenderTypes.breezeEyes(sprite.atlasLocation())',text)
        self.assertNotIn('entityTranslucentEmissive(',text)
        self.assertIn('submissions.submitCustomGeometry(',text)
        self.assertIn('submissions.submitModel(model,0F',text)
    def test_chest_submission_preserves_uv_outline_tint_without_removed_crumbling_argument(self):
        text=self.generated(0)
        self.assertIn('RenderTypes.breezeEyes(sprite.atlasLocation()),0xF000F0,OverlayTexture.NO_OVERLAY,chest.conflict?0x88FF9999:0x88EBFFFF,sprite,0);',text)
        self.assertNotIn('sprite,0,null)',text)

    def test_worn_ghost_keeps_separate_solid_decal_and_translucent_cull(self):
        text=self.generated(2)
        self.assertIn('this.solid = RenderTypes.entitySolid(texture)',text)
        self.assertIn('this.decal = RenderTypes.entityTranslucent(texture)',text)
        self.assertIn('this.ghost = RenderTypes.entityTranslucentCull(texture)',text)
        self.assertNotIn('entityTranslucentCullItemTarget',text)
    def test_deferred_target_unrelated_files_and_source_drift(self):
        for name in FILES:
            source=(BASE/name).read_text()
            self.assertEqual(PORT.transform_for_file(source,'26.4.1',name,CONFIG),PORT.transform(source,PORT.replacements_for('26.4.1',CONFIG)))
            self.assertEqual(PORT.transform_for_file(source,'26.3','other/Model.java',CONFIG),PORT.transform(source,PORT.replacements_for('26.3',CONFIG)))
            with self.assertRaises(ValueError):PORT.transform_for_file('changed','26.3',name,CONFIG)
