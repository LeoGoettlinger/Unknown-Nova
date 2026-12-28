"""Structural wiring contracts only; executable Java/world evidence is separate."""
from pathlib import Path
import json,re,unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
IDS=['armor-condition','air-supply','effect-timers','heading-hud','recovery-position','attack-cooldown']
class SurvivalModuleContracts(unittest.TestCase):
    def test_six_real_own_only_modules(self):
        s=(JAVA/'SurvivalHudModules.java').read_text()
        for id in IDS:self.assertIn('"'+id+'"',s)
        for token in ['registry.register(panel)','i<4','EquipmentSlot.HEAD','getActiveEffects()','reads>32','isInfiniteDuration()','getLastDeathLocation()','getAirSupply()','getYRot()','getAttackStrengthScale(0f)','VisualModules.novaHud','HudCards.draw','lines=List.copyOf(out)','Setting.decimal("hud-x"']:self.assertIn(token,s)
        for token in ['.enable(','.setItem(','.setDown(','.setPos(','.setClipboard(','.getChunk(','.getEntities(','.sendCommand(','Files.','resetAttackStrengthTicker(']:self.assertNotIn(token,s)
        boot=(JAVA/'NovaClient.java').read_text()
        for token in ['new SurvivalHudModules(modules)','survivalHud.installHud()','survivalHud.worldChanged()']:self.assertIn(token,boot)
    def test_pure_rules_and_current_counts(self):
        s=(CORE/'main/java/dev/unknownnova/core/features/combined/SurvivalHudRules.java').read_text()
        for token in ['100L*left<=(long)maximum*warning','captured.size()>32','Comparator.comparing(Effect::infinite)','thenComparing','((yaw%360)+360)%360','dimension.equals(ownDimension)','Math.hypot','fraction*100>=threshold','List.copyOf(lines)']:self.assertIn(token,s)
        for token in ['net.minecraft','Files.','Socket','System.']:self.assertNotIn(token,s)
        work=json.loads((ROOT/'provenance/module-worklist.json').read_text());self.assertEqual(len(set(work['implemented_canonical_ids'])),52)
        for id in IDS:self.assertIn(id,work['implemented_canonical_ids'])
        p=(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text();keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',p.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]);self.assertEqual(len(keys),191);self.assertEqual(len(set(keys)),191)
        for id in IDS:
            for key in ['favorite.'+id,'setting.'+id+'.hud-x','setting.'+id+'.hud-y']:self.assertIn(key,keys)
        self.assertIn('MAX_CARDS=36',(CORE/'main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java').read_text())
        layout=(JAVA/'HudLayoutScreen.java').read_text()
        for token in ['SurvivalHudModules.IDS.stream()','SurvivalHudRules.sample','SurvivalHudModules.IDS.contains(c.id)']:self.assertIn(token,layout)
    def test_executable_fixtures_are_invoked(self):
        combined=(CORE/'test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('survivalHudRules();',combined.split('public static void main(',1)[1])
        profile=(CORE/'test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('survivalModuleUpgrade(temp);',profile.split('public static void main(',1)[1]);self.assertIn('"survival-upgrade"',profile)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testSurvivalModulesNoWorld(client)','phase>=128 && phase<=133','UNKNOWN_NOVA_SURVIVAL_MODULES_SCREEN_PASS','actual fifty-two-feature bootstrap','one hundred thirty-eight themed screens']:self.assertIn(token,native)
        self.assertIn('target.x()+10,target.y()+10',native)
        self.assertNotIn('target.x()+11,target.y()+11',native[native.index('    private void testHudAlignment('):native.index('    private void testPrivacySelectors(')])
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testSixSurvivalModules();','UNKNOWN_NOVA_SURVIVAL_MODULES_WORLD_PASS','armor module received exact durability','effects module received luck','air module reflects actual own air','heading module matches own negative-yaw','recovery module matches own received death','controlled fixture resets local attack signal','six survival modules inherit F1','six survival modules inherit Nova privacy','actual disconnect clears survival module']:self.assertIn(token,world)
    def test_archive_and_impact_boundaries(self):
        verify=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        for token in ['MAX_ENTRIES=336','SurvivalHudRules.class','SurvivalHudModules.class',"'portedModules':52"]:self.assertIn(token,verify)
        impact=(ROOT/'.github/scripts/ci_impact.py').read_text();self.assertIn("'SurvivalHudRules.java': 'CombinedContracts'",impact)
if __name__=='__main__':unittest.main()
