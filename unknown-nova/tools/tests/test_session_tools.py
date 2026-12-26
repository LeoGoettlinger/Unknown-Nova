"""Source invariants only; pure policies and actual native/world input run separately."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined'
FABRIC=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class SessionToolContracts(unittest.TestCase):
    def test_three_features_are_bounded_captured_and_share_existing_models(self):
        routes=(CORE/'SoundRoutes.java').read_text()
        for token in ['class Edit','class Import','plan.owner!=this','if(!plan.current())return false','prepareEdit(', 'prepareImport(plan.entries)','rules.add(plan.index,desired)','if(!previous.equals(desired))emitted.remove(desired.id())']:
            self.assertIn(token,routes)
        watch=(CORE/'ObservationRules.java').read_text().split('public static final class Watch')[1].split('public enum Kind')[0]
        for token in ['map(Member::input)','class Import','plan.owner!=this','var fresh=prepareImport(plan.entries);for(var entry:fresh.entries)add(entry)','members.size()','revision++']:
            self.assertIn(token,watch)
        codec=(CORE/'SessionExchange.java').read_text()
        for token in ['MAX_CHARS=8192','unknown-nova-sound-rules','unknown-nova-watch','List.copyOf(result)','SoundRoutes.LIMIT','ObservationRules.Watch.LIMIT','SoundRoutes.Route.valueOf','!value.equals(line)']:
            self.assertIn(token,codec)
        for code in [codec,routes,watch]:
            for forbidden in ['Files.','getServer(','.sendCommand(','HttpClient','setClipboard(']:self.assertNotIn(forbidden,code)
    def test_native_forms_have_separate_one_shot_confirm_and_context_guards(self):
        screen=(FABRIC/'SessionTransferScreen.java').read_text()
        for token in ['captured=pending','boolean valid=current() && minecraft.isWindowActive();discard()','minecraft.level==level','minecraft.getConnection()==connection','pending.current().getAsBoolean()','plan::current','()->model.append(plan)','public void removed(){discard()','public void onClose(){discard()','source.imported(minecraft.keyboardHandler.getClipboard())','List<String> previewLines()','int size=previewLines().size()']:
            self.assertIn(token,screen)
        self.assertEqual(screen.count('getClipboard()'),1)
        self.assertEqual(screen.count('setClipboard('),1)
        editor=(FABRIC/'SoundRuleEditScreen.java').read_text()
        for token in ['revision=routes.revision()','revision==routes.revision()','setMaxLength(160)','setMaxLength(5)','setMaxLength(2)','pending=routes.prepareEdit','routes.apply(captured)','private void discard()','setResponder(value->{cooldown=value;discard();})']:
            self.assertIn(token,editor)
        self.assertIn('new SoundRuleEditScreen(this,sounds.routes(),rule)',(FABRIC/'SoundRulesScreen.java').read_text())
        self.assertIn('SessionTransferScreen.watch(this,observations)',(FABRIC/'ObservationScreen.java').read_text())
        for code in [screen,editor]:
            for forbidden in ['modules.enable','registry.enable','sendCommand','Files.']:self.assertNotIn(forbidden,code)
    def test_game_fixture_covers_real_routing_and_both_transfer_boundaries(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testSessionTools(soundProbe)','UNKNOWN_NOVA_SOUND_MANAGEMENT_WORLD_PASS','UNKNOWN_NOVA_WATCH_EXCHANGE_WORLD_PASS','UNKNOWN_NOVA_SESSION_EXCHANGE_BOUNDARY_PASS','real chest now follows higher-priority exact history rule','captured edit confirm rejects intervening structural revision','watch export contains only explicit user inputs','actual PLAY disconnect invalidates captured watch export','actual return dimension transition invalidates prepared watch import','actual dimension transition invalidates prepared sound export','all three session tools leave exact profile bytes','actual 320px preview wraps entire 160-character sound patterns']:
            self.assertIn(token,world)
        stale=world.split('private static void clickSessionButton(')[1].split('private void testSessionTools(')[0]
        self.assertIn('button.onPress(',stale)
        self.assertNotIn('button.mouseClicked(',stale)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_SESSION_TOOLS_SCREEN_PASS',native)
        self.assertIn('one hundred twenty-three themed screens',native)
if __name__=='__main__':unittest.main()
