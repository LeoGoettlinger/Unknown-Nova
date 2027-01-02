"""Source/API/provenance contracts. These are not Minecraft, network or visual acceptance."""
import importlib.util
import json
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[2]
JAVA=ROOT/'unknown-nova/Spectre-26.2/src/main/java'

class StaffRosterAndChunkPortContracts(unittest.TestCase):
    def test_roster_enhances_existing_staff_module_and_original_hud(self):
        module=(JAVA/'net/spectre/client/module/impl/misc/StaffListModule.java').read_text()
        self.assertIn('new ModeSetting("Detection Source", "Donut list", "Donut list", "Observed roster")',module)
        self.assertIn('rosterSettings.enabled=isEnabled() && observedRoster()',module)
        self.assertIn('this.rosterMonitor.tick(Minecraft.getInstance())',module)
        self.assertIn('if (this.observedRoster()) return;',module)
        self.assertIn('StaffRosterPresentation.status(view)',module)
        self.assertIn('Presence.ONLINE,false,-1,false,-1,0',module) # no fabricated region/WATCHING flag
        for path in JAVA.rglob('*Module.java'):
            self.assertNotRegex(path.read_text(),r'super\("staff-detector"')
        ui=json.loads((ROOT/'migration/DONUT-UI.json').read_text())
        self.assertEqual(set(ui['source_replacements']),{'HudRenderer.java'})
        self.assertEqual(len(ui['source_replacements']['HudRenderer.java']),1)
        self.assertEqual(ui['source_replacements']['HudRenderer.java'][0]['after'],'         String status = row.statusLabel();')

    def test_roster_private_persistence_and_explicit_interchange_are_wired(self):
        controls=(JAVA/'net/spectre/client/module/impl/misc/staff/StaffRosterControls.java').read_text()
        self.assertIn('persistent.privateValue()',controls)
        self.assertIn('persistent.visibleWhen(()->false)',controls)
        self.assertIn('member.privateValue()',controls)
        self.assertIn('StaffRosterData.restore(state,before)',controls)
        self.assertIn('persistent.notifyChanged()',controls)
        self.assertNotIn('ImGui.begin',controls)
        module=(JAVA/'net/spectre/client/module/impl/misc/StaffListModule.java').read_text()
        self.assertIn('clipboard contains server names, usernames and UUIDs',module)
        self.assertIn('rosterControls.mutate(',module)

    def test_roster_packet_hooks_are_post_vanilla_and_connection_scoped(self):
        mixin=(JAVA/'com/example/client/mixin/MixinDonutStaffRoster.java').read_text()
        for method in ['handlePlayerInfoUpdate','handlePlayerInfoRemove','handleCommandSuggestions']:
            self.assertIn('@Inject(method = "'+method+'", at = @At("RETURN"))',mixin)
        self.assertEqual(mixin.count('(ClientPacketListener) (Object) this'),3)
        registry=json.loads((ROOT/'unknown-nova/Spectre-26.2/src/main/resources/spectre.mixins.json').read_text())
        self.assertIn('MixinDonutStaffRoster',registry['client'])
        monitor=(JAVA/'net/spectre/client/module/impl/misc/staff/StaffRosterMonitor.java').read_text()
        self.assertIn('source != mc.getConnection()',monitor)
        self.assertIn('!mc.isSameThread()',monitor)
        self.assertIn('if(source!=profileConnection)',monitor)
        self.assertIn('receivedProfiles.size()>4096',monitor)
        self.assertIn('StaffRosterData.bind(settings,',monitor)
        self.assertNotIn('getSeenPlayers()',monitor)

    def test_completion_probe_is_default_off_bounded_and_response_matched(self):
        base=JAVA/'net/spectre/client/module/impl/misc/staff'
        settings=(base/'StaffDetectorSettings.java').read_text()
        self.assertIn('public boolean completionChecks, rosterAlerts;',settings)
        controls=(base/'StaffRosterControls.java').read_text()
        self.assertIn('"Opt-in /msg Completion Requests",false',controls)
        monitor=(base/'StaffRosterMonitor.java').read_text()
        self.assertIn('if (!settings.completionChecks)',monitor)
        self.assertIn('packet.id() != self.pendingRequest',monitor)
        self.assertIn('System.nanoTime() > self.queryDeadline',monitor)
        self.assertIn('Integer.MIN_VALUE + requestSequence',monitor)
        self.assertIn('getChild("msg") == null',monitor)
        self.assertIn('MAX_PENDING = 64',monitor)
        self.assertIn('settings.completionIntervalSeconds',monitor)
        self.assertEqual(monitor.count('connection.send('),1)

    def test_typed_chunk_adapter_changes_only_exact_26_3_method_declarations(self):
        spec=importlib.util.spec_from_file_location('chunk_port_source',ROOT/'unknown-nova/tools/prepare-port-sources.py')
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        config=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
        source=(JAVA/'net/spectre/client/util/ChunkPackets.java').read_text()
        transformed=module.transform(source,module.replacements_for('26.3',config))
        evidence=json.loads((ROOT/'migration/CHUNK-PACKET-26.3-API.json').read_text())
        self.assertEqual(evidence['target'],'26.3')
        self.assertEqual(len(evidence['typed_accessor_migrations']),13)
        for item in evidence['typed_accessor_migrations']:
            before=f"public static {item['return']} {item['new']}({item['type']} packet) {{ return packet.{item['old']}(); }}"
            after=before.replace('packet.'+item['old']+'()','packet.'+item['new']+'()')
            self.assertIn(before,source);self.assertIn(after,transformed)
            self.assertNotIn(before,config['replacements'])
            self.assertNotIn(before,config['target_replacements']['26.4.1'])
        for name in evidence['consumer_files']:
            self.assertIn('ChunkPackets.',(JAVA/name).read_text())
        self.assertGreaterEqual(evidence['callsite_count'],38)
        self.assertNotIn('getX()',transformed)
        self.assertIn('data.forEachBlockEntityTag(x,z,output)',transformed)
        self.assertIn('data.getBlockEntitiesTagsConsumer(x,z).accept(output)',source)
        consumer=(JAVA/'net/spectre/client/util/BlockEntityLeakTracker.java').read_text()
        self.assertIn('ChunkPackets.visitBlockEntities(data,',consumer)


    def test_freecam_boost_and_camera_safeguards_do_not_remove_existing_body_controls(self):
        source=(JAVA/'net/spectre/client/module/impl/misc/FreecamModule.java').read_text()
        for setting in ['boost-multiplier','normalize-motion','pitch-movement','keep-walking','body-uses-movement-keys','vertical-speed','smoothing']:
            self.assertIn('"'+setting+'"',source)
        self.assertIn('mc.gui.screen() == null && !mc.isPaused()',source)
        self.assertIn('CameraMotion.step(',source)
        self.assertIn('options.keySprint.isDown()',source)
        self.assertIn('public boolean persistEnabled()',source)
        pure=(JAVA/'net/spectre/client/module/impl/misc/freecam/CameraMotion.java').read_text()
        self.assertNotIn('net.minecraft.',pure)
        self.assertNotIn('.send(',pure)
        self.assertIn('WORLD_EDGE=29_999_984',pure)
