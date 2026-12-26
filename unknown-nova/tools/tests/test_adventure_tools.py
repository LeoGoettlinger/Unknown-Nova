"""Source boundaries, not execution evidence. JVM and dual-target worlds are separate gates."""
from pathlib import Path
import json,re,unittest
ROOT=Path(__file__).resolve().parents[3]
FABRIC=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
KEYS=['item-counter.all-items','item-counter.reserve-minimum','experience-hud.goal-levels','weather-hud.signal-history','mount-hud.trip-meter','bow-charge.draw-guide','bow-charge.guide-percent']
class AdventureToolContracts(unittest.TestCase):
    def test_defaults_and_explicit_upgrade_not_new_modules(self):
        runtime=(FABRIC/'AdventureHudModules.java').read_text()
        for token in ['"all-items","Alle sechs Itemtypen anzeigen",false','"reserve-minimum","Mindestreserve (0 aus)",0,0,4096','"goal-levels","Zusätzliche Ziellevel (0 aus)",0,0,100','"signal-history","Lokales Signaljournal",false','"trip-meter","Lokalen Fahrzeugweg sammeln",false','"draw-guide","Nominale Ziehhilfe anzeigen",false','"guide-percent","Ziehhilfe Kurvenziel %",100,1,100']:
            self.assertIn(token,runtime)
        keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text().split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0])
        self.assertEqual(len(keys),127);self.assertEqual(len(set(keys)),127)
        for key in KEYS:self.assertIn('setting.'+key,keys)
        self.assertEqual(len(json.loads((ROOT/'provenance/module-worklist.json').read_text())['implemented_canonical_ids']),37)
    def test_bounded_models_and_one_pass_collection(self):
        tools=(CORE/'main/java/dev/unknownnova/core/features/combined/AdventureTools.java').read_text()
        for token in ['events.size()==8','entries.size()==8','Long.MAX_VALUE','level>10000','percent>100','epoch!=meter.epoch()','stamp!=revision','if(!current())return false;used=true','List.copyOf(entries)','Weather owner thread','Mount trip owner thread','Checkpoint owner thread']:
            self.assertIn(token,tools)
        for token in ['net.minecraft','UUID','Files.','Socket','currentTimeMillis']:self.assertNotIn(token,tools)
        runtime=(FABRIC/'AdventureHudModules.java').read_text()
        self.assertEqual(runtime.count('p.getInventory().getItem(slot)'),1)
        for token in ['if(allItems.value())for','weatherHistory.revision()','mountTrip.revision()','checkpoints.clear()','weatherLog.gap()','mountMeter.gap()','seenPlayer=null']:
            self.assertIn(token,runtime)
        for token in ['.getEntities(','.getChunk(','.setItem(','.setPos(','.releaseUsingItem(','.setClipboard(']:self.assertNotIn(token,runtime)
    def test_guarded_reviews_and_editor_samples(self):
        ui=(FABRIC/'AdventureToolsScreen.java').read_text()
        for token in ['captured==generation','minecraft.gui.screen()==this','tools.checkpointAllowed()','minecraft.getConnection()==connection','generation++']:
            self.assertIn(token,ui)
        review=(FABRIC/'ValueReviewScreen.java').read_text().split('static ValueReviewScreen adventureCheckpoint(',1)[1].split('static ValueReviewScreen fieldSession(',1)[0]
        for token in ['registry.revision()==revision','tools.stepRevision()==step','plan.current()','tools::checkpointAllowed','plan.apply()']:self.assertIn(token,review)
        self.assertNotIn('Clipboard',review)
        self.assertIn('adventureHud.closeTools()',(FABRIC/'NovaClient.java').read_text())
        samples=(FABRIC/'HudLayoutScreen.java').read_text()
        for option in ['all-items','reserve-minimum','goal-levels','signal-history','trip-meter','draw-guide','guide-percent']:self.assertIn('"'+option+'"',samples)
    def test_combined_execution_fixtures(self):
        combined=(CORE/'test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('adventureTools();',combined.split('public static void main(',1)[1])
        profile=(CORE/'test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('adventureToolUpgrade(temp);',profile.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['phase>=77 && phase<=82','phase>=83 && phase<=88','one hundred twenty-three themed screens','UNKNOWN_NOVA_ADVENTURE_TOOLS_SCREEN_PASS','No-world checkpoint action enabled']:self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_ADVENTURE_TOOLS_WORLD_PASS','all six reserve types share one37-read sample','XP planner uses actual received level','weather journal observes received clear-to-rain','mount trip samples own received vehicle movement','bow guide reaches nominal target without releasing','actual checkpoint confirmation is one-shot','checkpoint resize discards review','reviewed checkpoint clear preserves cumulative travel','actual PLAY disconnect clears adventure tools']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
