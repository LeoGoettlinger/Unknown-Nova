"""Pinned feature inventories and required wiring; source checks are not gameplay evidence."""
import hashlib,json,re,unittest,zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class CombatModules(unittest.TestCase):
    def test_pinned_inventory_and_all_settings(self):
        p=json.loads((ROOT/'provenance/combat-modules.json').read_text())
        with zipfile.ZipFile(ROOT/'donut-client-main.zip') as z:
            for source in p['reference_files']:self.assertEqual(hashlib.sha256(z.read('donut-client-main/'+source['path'])).hexdigest(),source['sha256'])
        for module,clazz in [('triggerbot','TriggerbotModule'),('anchor-macro','AnchorMacroModule')]:
            self.assertEqual(len(p['modules'][module]['settings']),14)
            s=(JAVA/(clazz+'.java')).read_text()
            for setting in p['modules'][module]['settings']:self.assertIn('"'+setting+'"',s)
            for forbidden in ['dev.donut.client','HudCards','HudElementRegistry','Serverbound','getServer()','sendCommand','setClipboard']:self.assertNotIn(forbidden,s)
    def test_triggerbot_all_gates_and_real_attack(self):
        s=(JAVA/'TriggerbotModule.java').read_text()
        for token in ['MIN_ATTACK_GAP = 2','manualAttackSerial','nova$queuedClicks()','nova$missTime()','getAttackStrengthScale(0.5F)','player.raycastHitResult(1.0F,player)','targetReady = tick + reaction.value() + jitter()','chargeReady = tick + jitter()','player.getVehicle()','ArmorStand','isAttackable()','isInvisible()','isAlliedTo','isFriend(other.getGameProfile().name())','PIERCING_WEAPON','isItemEnabled','cannotAttackWithItem','ATTACK_RANGE','isWithinEntityInteractionRange','ClipContext.Block.COLLIDER','getItemBlockingWith()','BLOCKS_ATTACKS','bypassedBy()','resolveBlockedDamage','disableBlockingForSeconds()','client.gameMode.attack(player, target)','PlatformCombat.attackSwing(player)','aim.preferTarget']:self.assertIn(token,s)
    def test_anchor_complete_state_machine_and_geometry(self):
        s=(JAVA/'AnchorMacroModule.java').read_text()
        for token in ['WAIT_PLACE','WAIT_CHARGE','WAIT_GUARD','WAIT_CLEAR','NEXT_CYCLE','SWITCH_BACK','i < 5','lastUse == tick','currentSequence()','useItemOn(','CombatRules.confirmationTicks','pending.reported','pending.acknowledged && step != Step.WAIT_GUARD','ownedSlot','expectedSlot()','guardLook.matches(player)','pendingRestore','RESPAWN_ANCHOR_WORKS','Level.NETHER','getOffhandItem().is(Items.GLOWSTONE)','mode.value() == 1','cycles < 2','available > reserved','enabled && (step != Step.IDLE']:self.assertIn(token,s)
        geometry=(JAVA/'AnchorGuard.java').read_text()
        for token in ['MIN_BLOCKED_SAMPLES = 7','FACE_INSET = 0.002','x < 3','y < 5','z < 3','box.intersects(body)','box.clip(eye, anchorAim)','EntityBlock','FallingBlock','Blocks.TNT','Blocks.RESPAWN_ANCHOR','isCollisionShapeFullBlock','CollisionContext.of(player)','isFaceSturdy','ProjectileUtil.getEntityHitResult','BlockPlaceContext']:self.assertIn(token,geometry)
    def test_priority_and_required_hooks(self):
        boot=(JAVA/'NovaClient.java').read_text();self.assertLess(boot.index('new AnchorMacroModule('),boot.index('new TriggerbotModule('))
        for token in ['inventory.busyThisTick()||AnchorMacroModule.busy()','anchorMacro.ownsInteraction()','anchorMacro.worldChanged()','triggerbot.worldChanged()','anchorMacro.close()']:self.assertIn(token,boot)
        for clazz in ['InventoryModules','UtilityModules']:self.assertIn('AnchorMacroModule.busy()',(JAVA/(clazz+'.java')).read_text())
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text());self.assertEqual(config['injectors']['defaultRequire'],1)
        for hook in ['CombatKeyAccessor','CombatInputAccessor','CombatPredictionAccessor','CombatActionsMixin','CombatPacketMixin','FullbrightLuminanceMixin','FullbrightEntityMixin','FullbrightEffectAccessor']:
            self.assertEqual(config['client'].count(hook),1);s=(JAVA/'mixin'/(hook+'.java')).read_text();self.assertNotIn('require=0',s)
            if hook.endswith('Mixin'):self.assertIn('require=1',s)
        self.assertIn('consumeUse((Minecraft)',(JAVA/'mixin/CombatActionsMixin.java').read_text())
    def test_exact_reviewed_boundary_and_combined_fixtures(self):
        p=json.loads((ROOT/'provenance/combat-modules.json').read_text());self.assertEqual(len(p['reviewed_classfiles']),14)
        verifier=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text();self.assertIn('MAX_ENTRIES=377',verifier)
        for name in p['reviewed_classfiles']:self.assertIn(name,verifier)
        profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text();keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]);self.assertEqual(len(keys),372);self.assertEqual(len(set(keys)),372)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('testCombatNoWorld(client)',native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text();self.assertIn('new WorldInventorySmokeCombat(context,world,nova,this::check).run()',world)
        helper=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeCombat.java').read_text()
        for token in ['UNKNOWN_NOVA_TRIGGERBOT_WORLD_PASS','UNKNOWN_NOVA_ANCHOR_WORLD_PASS','authoritative server damage','Double Anchor fast refill','manual slot choice cancels']:self.assertIn(token,helper)
if __name__=='__main__':unittest.main()
