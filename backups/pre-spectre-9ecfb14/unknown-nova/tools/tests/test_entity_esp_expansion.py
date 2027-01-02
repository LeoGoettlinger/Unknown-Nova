"""Exact pins and mandatory camera-render boundaries; not game/pixel proof."""
import hashlib,json,re,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class EntityEspExpansion(unittest.TestCase):
    def test_pins_identity_and_settings(self):
        d=json.loads((ROOT/'provenance/entity-esp-expansion.json').read_text());self.assertFalse(d['all_three_clients_complete']);self.assertEqual(len(d['six_feature_areas']),6);self.assertEqual(len(d['new_profile_fields']),25)
        current=json.loads((ROOT/d['superseded_by']).read_text()) if d.get('superseded_by') else d
        for r in d['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/r['path']).read_bytes()).hexdigest(),r['sha256'])
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text();runtime=(JAVA/'UtilityModules.java').read_text()
        for key in d['new_profile_fields']:self.assertIn('"'+key+'"',profile);self.assertIn('"'+key.rsplit('.',1)[1]+'"',runtime)
        self.assertEqual(runtime.count('super("player-esp"'),1)
        self.assertIn('"setting.player-esp.entity-list"',profile.split('private static boolean resourceKey',1)[1].split('\n',1)[0])
    def test_actual_render_only_glow_not_team_flag_or_world_edits(self):
        s=(JAVA/'UtilityModules.java').read_text();esp=s.split('static boolean shouldOutline',1)[1].split('private abstract static class Base',1)[0]
        for token in ['!owner.mc.isSameThread()','entity.level()!=owner.mc.level','entity.isRemoved()','entity==owner.mc.player.getVehicle()','FeatureRules.outlineSelection(','FeatureRules.outlineSelf(','ToolRules.member(','VisualRules.outlinePriority(','entity.getEyePosition().distanceTo(','mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult','observations.size()==16']:self.assertIn(token,esp)
        for token in ['.setGlowingTag(','.setTeam(','.setSharedFlag(','.setPos(','.send(','.setClipboard(','.getServer()','entitiesForRendering()']:self.assertNotIn(token,esp)
        mixin=(JAVA/'mixin/FullbrightEntityMixin.java').read_text();self.assertIn('state.outlineColor=NovaRendering.outlineColor(entity,state.outlineColor)',mixin);self.assertIn('at=@At("RETURN"),require=1',mixin)
        self.assertIn('require=1',(JAVA/'mixin/PlayerOutlineMixin.java').read_text())
        self.assertIn('observations.clear();',s.split('private static final class Outline',1)[1]);self.assertIn('published=definition.settings().stream()',s)
        self.assertNotIn('switch(entity.getType().getCategory())',s) # No new enum-switch synthetic class at the full cap.
    def test_all_behavior_fixtures_are_mandatory(self):
        base=ROOT/'unknown-nova';core=(base/'core/src/test/java/dev/unknownnova/core/VisualContracts.java').read_text()
        for token in ['outlineColors();','0xffff00','0x7f7f00','outlinePriority(original','outlinePriority(0,']:self.assertIn(token,core)
        profile=(base/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('entityEspUpgrade(temp);',profile)
        screen=(base/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testEntityEspNoWorld(client);','d.settings().size()!=31','added.size()!=25','UNKNOWN_NOVA_ENTITY_ESP_SCREEN_PASS']:self.assertIn(token,screen)
        parent=(base/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text();self.assertIn('new WorldInventorySmokeEntityEsp(context,world,nova,this::check).run();',parent)
        fixture=(base/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeEntityEsp.java').read_text()
        for token in ['sample[0]>before','actual normal entity extraction color','actual server-ridden vehicle','actual server Vanilla Glowing','client.hitResult instanceof EntityHitResult','ordinary rendering never repopulates','exact owned settings/profile/perspective','UNKNOWN_NOVA_ENTITY_ESP_WORLD_PASS']:self.assertIn(token,fixture)
        for token in ['registry().tick(','modules.tick(','new EntityRenderState(','outlineColor(friend,0x2d4359)']:self.assertNotIn(token,fixture)
