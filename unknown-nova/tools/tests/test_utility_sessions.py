"""Structural boundaries only; Java/native/world execution must come from exact CI runs."""
from pathlib import Path
import json,re,unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
class UtilitySessionContracts(unittest.TestCase):
    def test_bounded_arithmetic_and_owner_thread_models(self):
        text=(CORE/'main/java/dev/unknownnova/core/features/combined/UtilitySessions.java').read_text()
        for token in ['UtilityHudRules.inventory(counts)','new TreeMap<Integer,Integer>()','new long[7]','mask>127','Long.MAX_VALUE','LIMIT=60','size=Math.min(LIMIT,size+1)','value==null||value<0?-1:value','(percent*sorted.size()+99)/100-1','Math.floorMod(ticks,24000L)','delta==0)delta=24000','entries.size()==8','stamp==revision','captured-last','last=captured','List.copyOf(entries)','Utility laps owner thread']:self.assertIn(token,text)
        for token in ['net.minecraft','UUID','Files.','Socket','currentTimeMillis','keyCode','nanoTime']:self.assertNotIn(token,text)
    def test_reuses_received_reads_and_cleans_each_activation_window(self):
        text=(JAVA/'UtilityHudModules.java').read_text()
        self.assertEqual(text.count('getItem(slot)'),1)
        for token in ['stackCounts=List.copyOf(counts)','UtilitySessions.stacks(stackCounts)','keyTotals.observe(keyMask)','else keyTotals.gap()','laps.observe(elapsed.seconds())','fpsDistribution.add(fps)','latencyDistribution.add(latency)','clockTicks=ticks','keyTotals.clear()','laps.reset()','fpsDistribution.clear()','latencyDistribution.clear()','clockAvailable=false','static UtilityHudModules forRegistry']:self.assertIn(token,text)
        for token in ['.setDown(','.setItem(','.setPos(','.sendPing(','.setClipboard(','.getEntities(','.getChunk(']:self.assertNotIn(token,text)
        self.assertIn('utilityHud.closeTools()',(JAVA/'NovaClient.java').read_text())
    def test_guarded_native_reviews_and_no_profile_or_module_increase(self):
        hub=(JAVA/'UtilityToolsScreen.java').read_text();review=(JAVA/'ValueReviewScreen.java').read_text().split('static ValueReviewScreen utilityDetails(',1)[1].split('static ValueReviewScreen waypointSet(',1)[0]
        for token in ['captured==generation','minecraft.gui.screen()==this','minecraft.isWindowActive()','minecraft.level==level','tools.lapAllowed()','generation++','tools.laps().prepare(false)','tools.laps().prepare(true)']:self.assertIn(token,hub)
        for token in ['null,()->true,()->false,null','registry.revision()==lifecycle','tools.timerRulesRevision()==rules','mc.player==player','plan.current()','plan.apply()']:self.assertIn(token,review)
        self.assertIn('new UtilityToolsScreen(this,registry,utility,definition.id())',(JAVA/'ModuleSettingsScreen.java').read_text())
        keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text().split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]);self.assertEqual(len(keys),127)
        work=json.loads((ROOT/'provenance/module-worklist.json').read_text());self.assertEqual(len(work['implemented_canonical_ids']),37)
        verify=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        for token in ['MAX_ENTRIES=320','UtilitySessions.class','UtilityToolsScreen.class']:self.assertIn(token,verify)
    def test_executable_core_native_and_world_fixtures_are_invoked(self):
        core=(CORE/'test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('utilitySessionTools();',core.split('public static void main(',1)[1])
        for token in ['trial<2000','for(int mask=0;mask<128','Long.MIN_VALUE,Long.MAX_VALUE','capture.apply()','clearing.apply()','threadReview.apply()','laps.entries().getFirst().number()==13']:self.assertIn(token,core)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testUtilityToolsNoWorld(client)','phase>=109 && phase<=114','phase>=115 && phase<=120','phase==121','UNKNOWN_NOVA_UTILITY_TOOLS_SCREEN_PASS','one hundred twenty-three themed screens','No-world direct lap callback navigated','Utility hub overlap']:self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testUtilitySessionTools();','UNKNOWN_NOVA_UTILITY_TOOLS_WORLD_PASS','actual utility settings/hub/review reaches populated tool','stack histogram matches real36 copied slot counts','utility mapping totals stop in real GUI','lap stores explicitly captured time','reviewed lap clearing preserves running elapsed timer','lap confirmation rejects timer-rule ABA before tick','actual fixed Nether clock suppresses nominal milestone schedule','actual disconnect clears utility session tools']:self.assertIn(token,world)
if __name__=='__main__':unittest.main()
