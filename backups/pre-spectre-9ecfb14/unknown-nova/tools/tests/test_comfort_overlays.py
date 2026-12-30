"""Pinned six actual overlay boundaries; source checks are not render/GPU acceptance."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class ComfortOverlays(unittest.TestCase):
    def test_pins_and_default_off_identity(self):
        d=json.loads((ROOT/'provenance/comfort-overlays.json').read_text());self.assertFalse(d['all_three_clients_complete']);self.assertEqual(len(d['six_feature_areas']),6);self.assertEqual(len(d['new_profile_fields']),6)
        current=json.loads((ROOT/d['superseded_by']).read_text()) if d.get('superseded_by') else d
        for r in d['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/r['path']).read_bytes()).hexdigest(),r['sha256'])
        s=(JAVA/'ViewModules.java').read_text();self.assertEqual(s.count('super("camera-comfort"'),1)
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for field in d['new_profile_fields']:
            self.assertIn('"'+field+'"',profile);key=field.rsplit('.',1)[1];self.assertRegex(s,'Setting.flag\\("'+key+'",[^\n]*?false\\)')
    def test_required_independent_render_hooks_and_no_gameplay_writes(self):
        s=(JAVA/'ViewModules.java').read_text();bridge=s.split('static boolean suppressOverlay(',1)[1].split('private int hurtSuppressed',1)[0]
        for token in ['!active.mc.isSameThread()','active.mc.getCameraEntity()==active.mc.player','!FreecamModule.active()','isFirstPerson()','ViewRules.suppressOverlay(','if(world && player)']:self.assertIn(token,bridge)
        comfort=s.split('private final class Comfort',1)[1].split('private abstract static class Base',1)[0]
        for token in ['private volatile int overlayMask','overlayMask=mask','overlayMask=effectMask=0']:self.assertIn(token,comfort)
        for token in ['.setRemainingFireTicks(','.setAirSupply(','.setTicksFrozen(','.setBlock','.setItemSlot(','.setClipboard(','.send(','.getServer()','.options.']:self.assertNotIn(token,comfort)
        screen=(JAVA/'mixin/FreecamOverlayMixin.java').read_text();hud=(JAVA/'mixin/ZoomHudMixin.java').read_text()
        for index,method in enumerate(['submitFire','submitWater','submitBlockSprite']):
            self.assertIn('method="'+method+'",at=@At("HEAD"),cancellable=true,require=1',screen);self.assertIn('suppressOverlay('+str(index)+')',screen)
        self.assertIn('FreecamModule.blockOverlays()',screen)
        for method in ['extractPortalOverlay','extractTextureOverlay']:self.assertIn('method="'+method+'",at=@At("HEAD"),cancellable=true,require=1',hud)
        self.assertIn('NovaRendering.hideZoomHud()',hud);self.assertNotIn('ordinal',hud)
        pure=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/ViewRules.java').read_text()
        self.assertIn('case "minecraft:textures/misc/pumpkinblur.png"',pure);self.assertIn('default->-1',pure)
    def test_tests_execute_real_callbacks_and_explicit_upgrade(self):
        core=ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core';self.assertIn('overlaySelectors();',(core/'ViewContracts.java').read_text());self.assertIn('comfortOverlayUpgrade(temp);',(core/'ProfileContracts.java').read_text())
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testComfortOverlaysNoWorld(client);','d.settings().size()!=14','upgrade.additions().size()!=6','UNKNOWN_NOVA_COMFORT_OVERLAY_SCREEN_PASS']:self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeComfortOverlays.java').read_text()
        for i in range(6):self.assertIn('exercise('+str(i)+')',world)
        for token in ['overlaySuppressed(i)>selected','overlayDelegated(i)>resume','THIRD_PERSON_BACK','setRemainingFireTicks(300)','interior("water")','interior("stone")','nether_portal[axis=x]','carved_pumpkin','interior("powder_snow")','setTicksFrozen(120)','UNKNOWN_NOVA_COMFORT_OVERLAY_WORLD_PASS']:self.assertIn(token,world)
        for token in ['NovaRendering.suppressOverlay(','.registry().tick(','.modules.tick(','.getDeclaredMethod(','.invoke(']:self.assertNotIn(token,world)
        self.assertIn('new WorldInventorySmokeComfortOverlays(context,world,nova,this::check).run();',(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text())
