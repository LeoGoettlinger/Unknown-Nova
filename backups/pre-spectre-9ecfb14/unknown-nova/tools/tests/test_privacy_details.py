"""Six exact required HUD draw boundaries; source checks are not pixel/anonymity proof."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class PrivacyDetails(unittest.TestCase):
    def test_current_pins_settings_and_identity(self):
        d=json.loads((ROOT/'provenance/privacy-details.json').read_text());self.assertFalse(d['all_three_clients_complete']);self.assertEqual(len(d['six_feature_areas']),6);self.assertEqual(len(d['new_profile_fields']),6)
        current=json.loads((ROOT/d['superseded_by']).read_text()) if d.get('superseded_by') else d
        for r in d['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/r['path']).read_bytes()).hexdigest(),r['sha256'])
        s=(JAVA/'VisualModules.java').read_text();self.assertEqual(s.count('super("hud-privacy"'),1);self.assertEqual(s.count('HudElementRegistry.replaceElement('),10)
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for field in d['new_profile_fields']:
            self.assertIn('"'+field+'"',profile);key=field.rsplit('.',1)[1];self.assertRegex(s,'Setting.flag\\("'+key+'",[^\n]*?false\\)')
    def test_required_independent_hooks_and_no_state_writes(self):
        s=(JAVA/'VisualModules.java').read_text();bridge=s.split('static boolean hideDetail(',1)[1].split('private final long[] suppressed',1)[0]
        for token in ['!mc.isSameThread()','mc.level!=null','mc.player!=null','VisualRules.hideDetail(','if(world && player)']:self.assertIn(token,bridge)
        privacy=s.split('private static final class Privacy',1)[1]
        for token in ['private volatile int detailMask','detailMask=mask','detailMask=0']:self.assertIn(token,privacy)
        for token in ['.removeEffect(','.setItemSlot(','.stopUsingItem(','.setClipboard(','.send(','.getServer()','.options.']:self.assertNotIn(token,privacy)
        hud=(JAVA/'mixin/ZoomHudMixin.java').read_text()
        for i,method in enumerate(['extractCrosshair','extractEffects','extractVignette','extractSpyglassOverlay','extractTitle','extractSelectedItemName']):
            self.assertIn('method="'+method+'",at=@At("HEAD"),cancellable=true,require=1',hud);self.assertIn('hideHudDetail('+str(i)+')',hud)
        for token in ['NovaRendering.hideZoomHud()','NovaRendering.suppressOverlay(3)','NovaRendering.suppressOverlayTexture(texture)']:self.assertIn(token,hud)
        self.assertNotIn('require=0',hud)
    def test_executable_fixtures_are_mandatory(self):
        core=ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core';self.assertIn('hudDetailSelectors();',(core/'VisualContracts.java').read_text());self.assertIn('privacyDetailUpgrade(temp);',(core/'ProfileContracts.java').read_text())
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testPrivacyDetailsNoWorld(client);','d.settings().size()!=13','upgrade.additions().size()!=6','UNKNOWN_NOVA_PRIVACY_DETAIL_SCREEN_PASS']:self.assertIn(token,native)
        fixture=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokePrivacyDetails.java').read_text()
        for i in range(6):self.assertIn('exercise('+str(i)+')',fixture)
        for token in ['detailSuppressed(i)>selected','detailDelegated(i)>resume','MobEffects.SPEED','title @a title','Items.SPYGLASS','client.player.isScoping()','outer gate','disable immediately delegates','UNKNOWN_NOVA_PRIVACY_DETAIL_WORLD_PASS']:self.assertIn(token,fixture)
        self.assertIn('if(speed.isInfiniteDuration()||duration>0)',fixture);self.assertNotIn('if(duration==-1||duration>0)',fixture) # Never resurrect a just-expired finite effect as infinite.
        for token in ['NovaRendering.hideHudDetail(','.registry().tick(','.modules.tick(','.getDeclaredMethod(','.invoke(']:self.assertNotIn(token,fixture)
        self.assertIn('new WorldInventorySmokePrivacyDetails(context,world,nova,this::check).run();',(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text())
