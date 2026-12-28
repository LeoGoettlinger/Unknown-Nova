"""Source/packaging contracts, not runtime or whole-client parity evidence."""
import hashlib,json,unittest,zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class AimFlyParity(unittest.TestCase):
    def test_pinned_sources_and_explicit_limits(self):
        p=json.loads((ROOT/'provenance/aim-fly.json').read_text())
        with zipfile.ZipFile(ROOT/'donut-client-main.zip') as z:
            for source in p['reference_files']:
                self.assertEqual(hashlib.sha256(z.read('donut-client-main/'+source['path'])).hexdigest(),source['sha256'])
        self.assertEqual(len(p['reference_files']),8)
        for module in ['aim-assist','fly']:self.assertGreaterEqual(len(p['feature_checklist'][module]),16)
        self.assertGreaterEqual(len(p['limits']),4)
    def test_actual_aim_and_all_settings_not_hud(self):
        s=(JAVA/'AimAssistModule.java').read_text()
        for token in ['target-mode','aim-part','3.2,0,10','90,0,360','.18,.01,1','through-walls','swords','axes','mace','spears-and-tridents','everything','preferTarget','setCombatBusy','retain*retain','level.players()','player.turn(','ClipContext.Block.COLLIDER','ClipContext.Fluid.NONE','PlatformKeys.rightMouseDown(mc)','mc.isWindowActive()','FreecamModule.active()','automationBusy.getAsBoolean()','mc.getCameraEntity()!=player','candidate.level()==level','range.value()<=0']:self.assertIn(token,s)
        for forbidden in ['HudCards','HudElementRegistry','startAttack(','.attack(','Serverbound','.send(']:self.assertNotIn(forbidden,s)
        self.assertIn('1,List.of("Head","Torso","Legs")',s)
    def test_native_physical_mouse_guard_uses_target_backend(self):
        root=ROOT/'unknown-nova/fabric/src'
        glfw=(root/'mc26.2/java/dev/unknownnova/fabric/PlatformKeys.java').read_text();sdl=(root/'mc26.3/java/dev/unknownnova/fabric/PlatformKeys.java').read_text()
        self.assertIn('GLFW.glfwGetMouseButton',glfw);self.assertIn('GLFW_MOUSE_BUTTON_RIGHT',glfw)
        self.assertIn('SDLMouse.SDL_GetMouseState',sdl);self.assertIn('SDL_BUTTON_RMASK',sdl)
        self.assertNotIn('import org.lwjgl.glfw',(JAVA/'AimAssistModule.java').read_text())
    def test_flight_ownership_and_save_projection(self):
        s=(JAVA/'FlyModule.java').read_text()
        for token in ['volatile Session session','private Session serverSession','volatile boolean serverReady','desired.serverPlayer != player','getPlayer(desired.player.getUUID())','server.execute(() -> serverTick(server))','captured.player.connection != handler','current.player.connection != handler','FlightFlags.forMode(mode)','if (!disconnecting) player.onUpdateAbilities()','saved.apply(abilities.pack())','current.serverBaseline().restore(saved)','current.serverPlayer != player','client.player != player || client.level != level','previous.closed = true']:self.assertIn(token,s)
        for token in ['ServerTickEvents.START_SERVER_TICK','ServerLifecycleEvents.SERVER_STOPPING','ServerPlayConnectionEvents.DISCONNECT','ClientPlayConnectionEvents.DISCONNECT','aimAssist.reconcile()','fly.reconcile()','aimAssist.worldChanged()','fly.worldChanged()']:
            self.assertIn(token,(JAVA/'NovaClient.java').read_text())
        for forbidden in ['setFlyingSpeed','setWalkingSpeed','ServerboundMove','setDeltaMovement','HudCards']:self.assertNotIn(forbidden,s)
    def test_three_required_hooks_and_exact_nine_class_growth(self):
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        for name in ['AimAssistFrameMixin','FlyAbilitiesMixin','FlyPlayerSaveMixin']:
            self.assertEqual(config['client'].count(name),1)
            self.assertNotIn('require=0',(JAVA/'mixin'/f'{name}.java').read_text())
        self.assertEqual(config['injectors']['defaultRequire'],1)
        self.assertIn('method="update"',(JAVA/'mixin/AimAssistFrameMixin.java').read_text())
        self.assertIn('handlePlayerAbilities',(JAVA/'mixin/FlyAbilitiesMixin.java').read_text())
        self.assertIn('Abilities$Packed',(JAVA/'mixin/FlyPlayerSaveMixin.java').read_text())
        p=json.loads((ROOT/'provenance/aim-fly.json').read_text());self.assertEqual(len(p['reviewed_classfiles']),9)
        verifier=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        self.assertIn('MAX_ENTRIES=350',verifier)
        for name in p['reviewed_classfiles']:self.assertIn(name,verifier)
    def test_combined_fixtures_and_no_enabled_state_persistence(self):
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/CombinedContracts.java').read_text();self.assertIn('aimAssist();',core.split('public static void main(',1)[1])
        profile=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('aimFlyUpgrade(temp);',profile)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('testAimFlyNoWorld(client)',native);self.assertIn('UNKNOWN_NOVA_AIM_FLY_SCREEN_PASS',native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testFullAimAssist();','testFullFly();','UNKNOWN_NOVA_AIM_WORLD_PASS','UNKNOWN_NOVA_FLY_WORLD_PASS','server.getPlayerList().saveAll()','actual disconnect clears aim and fly sessions']:self.assertIn(token,world)
        self.assertNotIn('aim-assist',(JAVA/'HudLayoutScreen.java').read_text())
        self.assertNotIn('"fly"',(JAVA/'HudLayoutScreen.java').read_text())
if __name__=='__main__':unittest.main()
