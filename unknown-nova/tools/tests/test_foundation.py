import importlib.util
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import zipfile
ROOT=Path(__file__).resolve().parents[2]
REPO=ROOT.parent
spec=importlib.util.spec_from_file_location('verify_foundation',ROOT/'tools/verify-foundation.py')
verify=importlib.util.module_from_spec(spec);spec.loader.exec_module(verify)


class IndependentFoundationContracts(unittest.TestCase):
    def test_active_java_is_own_namespace_without_donor_imports_or_old_assets(self):
        files=list(ROOT.glob('*/src/main/java/**/*.java'))
        self.assertGreaterEqual(len(files),10)
        for path in files:
            text=path.read_text()
            self.assertIn('package dev.unknownnova.',text)
            for token in ['net.spectre','dev.donut','meteordevelopment','net.ccbluex','spectre:']:
                self.assertNotIn(token,text,str(path))
        self.assertFalse((ROOT/'Spectre-26.2').exists())
        self.assertFalse((REPO/'Spectre-main.zip').exists())
        self.assertFalse((REPO/'upstream/donut-client-main').exists())
        ports=json.loads((REPO/'provenance/donut-ports.json').read_text())
        self.assertEqual(hashlib.sha256((REPO/ports['archive']).read_bytes()).hexdigest(),ports['archive_sha256'])

    def test_donor_audit_approves_no_automatic_reimport(self):
        audit=json.loads((REPO/'provenance/donut-audit.json').read_text())
        self.assertTrue(audit['files'])
        self.assertTrue(any(f['explicit_legacy_reference'] for f in audit['files']))
        self.assertTrue(all(f['import_approved'] is False and len(f['sha256'])==64 for f in audit['files']))

    def test_two_isolated_builds_and_canonical_feature_batch_are_explicit(self):
        build=(ROOT/'fabric/build.gradle').read_text()
        for value in ['0.19.3','0.20.1','0.155.2+26.2','0.169.0+26.3','build/${target}',"project(':core')"]:self.assertIn(value,build)
        bootstrap=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        self.assertEqual(bootstrap.count('modules.register('),1)
        self.assertIn('new UtilityModules(modules)',bootstrap)
        utilities=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/UtilityModules.java').read_text()
        for id in ['sprint','auto-tool','auto-respawn','player-esp']:self.assertIn('\"'+id+'\"',utilities)
        self.assertIn('KeyMappingHelper.registerKeyMapping',bootstrap)
        self.assertIn('modules.register(timers)',bootstrap)
        self.assertIn('previousLevel != client.level',bootstrap)
        self.assertIn('literal("nova")',bootstrap)
        self.assertIn('CLIENT_STOPPING',bootstrap)
        self.assertIn('END_CLIENT_TICK',bootstrap)
        self.assertFalse(list(ROOT.rglob('*.accesswidener')))
        core_build=(ROOT/'core/build.gradle').read_text()
        self.assertIn('check.dependsOn contractTest',core_build)
        self.assertIn("mainClass = 'dev.unknownnova.core.CoreContracts'",core_build)

    def test_package_boundary_rejects_legacy_names_foreign_code_and_false_port_claims(self):
        def metadata():return {'license':['AGPL-3.0-only', 'GPL-3.0-only', 'GPL-3.0-or-later', 'MIT'],'id':'unknown-nova','environment':'client','depends':{'minecraft':'=26.2'},'entrypoints':{'client':['dev.unknownnova.fabric.NovaClient']},'mixins':['nova-client.mixins.json'],'custom':{'novaFoundation':1,'novaTarget':'26.2','portedModules':54}}
        with tempfile.TemporaryDirectory() as tmp:
            for problem in ['none','namespace','legacy','target','entrypoint','mixins','ports','foreign-asset','world-probe','license']:
                meta=metadata();extra=[]
                if problem=='world-probe':extra=['dev/unknownnova/fabric/WorldInventorySmoke.class']
                if problem=='foreign-asset':extra=['assets/unknown-nova/foreign.png']
                if problem=='namespace':extra=['dev/donut/Fake.class']
                if problem=='legacy':extra=['assets/spectre/icon.png']
                if problem=='target':meta['depends']['minecraft']='~26.3'
                if problem=='entrypoint':meta['entrypoints']['client']=['dev.donor.Client']
                if problem=='license':meta['license']=['GPL-3.0-only']
                if problem=='mixins':meta['mixins']=['old.mixins.json']
                if problem=='ports':meta['custom']['portedModules']=120
                path=Path(tmp)/f'{problem}.jar'
                with zipfile.ZipFile(path,'w') as jar:
                    for directory in ['assets/','assets/unknown-nova/','assets/unknown-nova/lang/']:jar.writestr(directory,b'')
                    jar.writestr('assets/unknown-nova/lang/de_de.json','{}')
                    jar.writestr('assets/unknown-nova/lang/en_us.json','{}')
                    jar.writestr('fabric.mod.json',json.dumps(meta))
                    jar.writestr('nova-client.mixins.json',json.dumps({'required':True,'package':'dev.unknownnova.fabric.mixin','compatibilityLevel':'JAVA_25','client':['PlayerOutlineMixin','LightmapGammaMixin','CameraZoomMixin','VisualEnvironmentAccessor','VisualTimelineMixin','VisualTimeProbeMixin','AmbienceFogMixin','AmbienceBackgroundMixin','CameraComfortMixin','FreecamCameraMixin','FreecamFovMixin','FreecamMoveMixin','FreecamCorrectionMixin','FreecamMouseMixin','FreecamInputMixin','FreecamHandMixin','FreecamOverlayMixin','FreecamBodyMixin','AimAssistFrameMixin','FlyAbilitiesMixin','FlyPlayerSaveMixin','CombatKeyAccessor','CombatInputAccessor','CombatPredictionAccessor','CombatActionsMixin','CombatPacketMixin','FullbrightLuminanceMixin','FullbrightEntityMixin','FullbrightEffectAccessor','ZoomHudMixin','RespawnScreenMixin','ToolMiningMixin','SprintMovementMixin','SprintJumpMixin','SprintAttackMixin','SprintActionMixin','ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin','ComfortActivationMixin'],'injectors':{'defaultRequire':1}}))
                    for name in ['dev/unknownnova/core/features/combined/SprintRules.class','dev/unknownnova/core/features/combined/SprintRules$State.class','dev/unknownnova/fabric/SprintModule.class','dev/unknownnova/fabric/mixin/SprintMovementMixin.class','dev/unknownnova/fabric/mixin/SprintJumpMixin.class','dev/unknownnova/fabric/mixin/SprintAttackMixin.class','dev/unknownnova/fabric/mixin/SprintActionMixin.class','dev/unknownnova/core/features/combined/ToolInventoryRules.class','dev/unknownnova/core/features/combined/ToolInventoryRules$Gate.class','dev/unknownnova/fabric/ToolInventoryController.class','dev/unknownnova/fabric/ToolBedTracker.class','dev/unknownnova/core/features/combined/ToolRules.class','dev/unknownnova/core/features/combined/ToolTiming.class','dev/unknownnova/fabric/mixin/ToolMiningMixin.class','dev/unknownnova/core/features/combined/ZoomDynamics.class','dev/unknownnova/fabric/mixin/ZoomHudMixin.class','dev/unknownnova/fabric/mixin/RespawnScreenMixin.class','dev/unknownnova/fabric/TotemSequence.class','dev/unknownnova/fabric/TotemSequence$Options.class','dev/unknownnova/fabric/TotemSequence$Step.class','dev/unknownnova/fabric/TotemSequence$InventoryAction.class','dev/unknownnova/fabric/NightVisionLease.class','dev/unknownnova/fabric/mixin/FullbrightLuminanceMixin.class','dev/unknownnova/fabric/mixin/FullbrightEntityMixin.class','dev/unknownnova/fabric/mixin/FullbrightEffectAccessor.class','dev/unknownnova/fabric/PlatformCombat.class','dev/unknownnova/core/features/combined/CombatRules.class','dev/unknownnova/fabric/TriggerbotModule.class','dev/unknownnova/fabric/AnchorMacroModule.class','dev/unknownnova/fabric/AnchorMacroModule$Step.class','dev/unknownnova/fabric/AnchorMacroModule$Pending.class','dev/unknownnova/fabric/AnchorMacroModule$Look.class','dev/unknownnova/fabric/AnchorGuard.class','dev/unknownnova/fabric/AnchorGuard$Spot.class','dev/unknownnova/fabric/mixin/CombatKeyAccessor.class','dev/unknownnova/fabric/mixin/CombatInputAccessor.class','dev/unknownnova/fabric/mixin/CombatPredictionAccessor.class','dev/unknownnova/fabric/mixin/CombatActionsMixin.class','dev/unknownnova/fabric/mixin/CombatPacketMixin.class','dev/unknownnova/core/features/combined/AimAssistRules.class','dev/unknownnova/core/features/combined/AimAssistRules$Delta.class','dev/unknownnova/fabric/AimAssistModule.class','dev/unknownnova/fabric/FlyModule.class','dev/unknownnova/fabric/FlyModule$Session.class','dev/unknownnova/fabric/FlyModule$FlightFlags.class','dev/unknownnova/fabric/mixin/AimAssistFrameMixin.class','dev/unknownnova/fabric/mixin/FlyAbilitiesMixin.class','dev/unknownnova/fabric/mixin/FlyPlayerSaveMixin.class','dev/unknownnova/core/features/combined/FreecamMotion$Position.class','dev/unknownnova/core/features/combined/FreecamMotion$Rotation.class','dev/unknownnova/fabric/FreecamModule$1.class','dev/unknownnova/fabric/mixin/FreecamCameraMixin.class','dev/unknownnova/fabric/mixin/FreecamFovMixin.class','dev/unknownnova/fabric/mixin/FreecamMoveMixin.class','dev/unknownnova/fabric/mixin/FreecamCorrectionMixin.class','dev/unknownnova/fabric/mixin/FreecamMouseMixin.class','dev/unknownnova/fabric/mixin/FreecamInputMixin.class','dev/unknownnova/fabric/mixin/FreecamHandMixin.class','dev/unknownnova/fabric/mixin/FreecamOverlayMixin.class','dev/unknownnova/fabric/mixin/FreecamBodyMixin.class','dev/unknownnova/fabric/FreecamModule.class','dev/unknownnova/core/features/combined/FreecamMotion.class','dev/unknownnova/core/features/combined/SurvivalHudRules.class','dev/unknownnova/fabric/SurvivalHudModules.class','dev/unknownnova/core/features/combined/ItemHudRules.class','dev/unknownnova/fabric/ItemHudModules.class','dev/unknownnova/core/features/combined/UtilitySessions.class','dev/unknownnova/fabric/UtilityToolsScreen.class','dev/unknownnova/core/features/combined/WaypointSetAnalysis.class','dev/unknownnova/fabric/WaypointSetScreen.class','dev/unknownnova/core/features/combined/WaypointGeometry.class','dev/unknownnova/fabric/WaypointGeometryScreen.class','dev/unknownnova/fabric/WaypointReferenceScreen.class','dev/unknownnova/core/features/combined/AdventureTools.class','dev/unknownnova/fabric/AdventureToolsScreen.class','dev/unknownnova/core/features/combined/FieldSessions.class','dev/unknownnova/core/features/combined/FieldHudRules.class','dev/unknownnova/fabric/FieldHudModules.class','dev/unknownnova/core/features/combined/AdventureHudRules.class','dev/unknownnova/fabric/AdventureHudModules.class','dev/unknownnova/core/features/combined/HudLayoutTools.class','dev/unknownnova/core/features/combined/UtilityHudPreview.class','dev/unknownnova/fabric/HudLayoutToolsScreen.class','dev/unknownnova/fabric/HudCardPickerScreen.class','dev/unknownnova/fabric/UtilityHudModules.class','dev/unknownnova/core/features/combined/UtilityHudRules.class','dev/unknownnova/fabric/NovaClient.class','dev/unknownnova/fabric/NovaScreen.class','dev/unknownnova/core/ModuleRegistry.class','LICENSE','LICENSE_donut','dev/unknownnova/core/features/timers/CountdownTimers.class','dev/unknownnova/fabric/TimerScreen.class','dev/unknownnova/fabric/TimerHud.class','dev/unknownnova/fabric/ProgressScreen.class','dev/unknownnova/fabric/ProfileScreen.class','dev/unknownnova/core/profiles/ProfileManager.class','dev/unknownnova/core/profiles/ProfileStore.class','dev/unknownnova/core/profiles/ProfileCodec.class','dev/unknownnova/core/features/timers/ProgressMilestones.class','dev/unknownnova/fabric/UtilityModules.class','dev/unknownnova/fabric/PlatformKeys.class','dev/unknownnova/fabric/mixin/PlayerOutlineMixin.class','LICENSE_meteor','LICENSE_liquidbounce','NOTICE_clients','dev/unknownnova/fabric/VisualModules.class','dev/unknownnova/fabric/InventoryModules.class','dev/unknownnova/core/features/combined/InventoryRules.class','dev/unknownnova/fabric/mixin/LightmapGammaMixin.class','dev/unknownnova/fabric/mixin/CameraZoomMixin.class','dev/unknownnova/fabric/ViewModules.class','dev/unknownnova/fabric/PlatformClocks.class','dev/unknownnova/fabric/ObservationModules.class','dev/unknownnova/fabric/ObservationScreen.class','dev/unknownnova/core/features/combined/ObservationRules.class','dev/unknownnova/fabric/TimeChangerModule.class','dev/unknownnova/core/features/combined/LightSurvey.class','dev/unknownnova/core/features/combined/VisualClock.class','dev/unknownnova/fabric/mixin/VisualEnvironmentAccessor.class','dev/unknownnova/fabric/mixin/VisualTimelineMixin.class','dev/unknownnova/fabric/mixin/VisualTimeProbeMixin.class','dev/unknownnova/fabric/mixin/AmbienceFogMixin.class','dev/unknownnova/fabric/mixin/AmbienceBackgroundMixin.class','dev/unknownnova/core/features/combined/VisualClock$FogRange.class','dev/unknownnova/fabric/SoundDetectorModule.class','dev/unknownnova/fabric/SoundHistoryScreen.class','dev/unknownnova/core/features/combined/SoundHistory.class','dev/unknownnova/core/features/combined/ViewRules.class','dev/unknownnova/fabric/mixin/ComfortWeatherMixin.class','dev/unknownnova/fabric/mixin/ComfortEffectFogMixin.class','dev/unknownnova/fabric/mixin/ComfortFogMixin.class','dev/unknownnova/fabric/mixin/ComfortActivationMixin.class',*extra]:jar.writestr(name,b'fixture-not-java-bytecode')
                if problem=='none':verify.verify(path,'26.2')
                else:
                    with self.assertRaises(ValueError):verify.verify(path,'26.2')

    def test_reviewed_jar_entry_budget_is_finite_and_exact_for_both_targets(self):
        self.assertEqual(verify.MAX_ENTRIES,384)
        def build(path,target,count,omit=None):
            meta={'license':['AGPL-3.0-only','GPL-3.0-only','GPL-3.0-or-later','MIT'],'id':'unknown-nova','environment':'client','depends':{'minecraft':'='+target},'entrypoints':{'client':['dev.unknownnova.fabric.NovaClient']},'mixins':['nova-client.mixins.json'],'custom':{'novaFoundation':1,'novaTarget':target,'portedModules':54}}
            with zipfile.ZipFile(path,'w') as jar:
                jar.writestr('fabric.mod.json',json.dumps(meta));jar.writestr('nova-client.mixins.json',(ROOT/'fabric/src/main/resources/nova-client.mixins.json').read_bytes())
                for name in verify.REQUIRED_FILES:
                    if name!=omit:jar.writestr(name,b'fixture-not-bytecode')
                for i in range(count-len(jar.namelist())):jar.writestr(f'dev/unknownnova/Budget{i}.class',b'fixture-not-bytecode')
        with tempfile.TemporaryDirectory() as tmp:
            for target in ['26.2','26.3']:
                path=Path(tmp)/(target+'.jar')
                for count in [383,384]:
                    build(path,target,count);verify.verify(path,target)
                build(path,target,385)
                with self.assertRaisesRegex(ValueError,'Excessive entries: 385 > 384'):verify.verify(path,target)
                build(path,target,357)
                import warnings
                with warnings.catch_warnings():
                    warnings.simplefilter('ignore',UserWarning)
                    with zipfile.ZipFile(path,'a') as jar:jar.writestr('fabric.mod.json','{}')
                with self.assertRaisesRegex(ValueError,'Duplicate entries'):verify.verify(path,target)
                for required in ['dev/unknownnova/core/features/combined/HudLayoutTools.class','dev/unknownnova/fabric/HudCardPickerScreen.class','dev/unknownnova/fabric/HudLayoutToolsScreen.class']:
                    build(path,target,100,omit=required)
                    with self.assertRaisesRegex(ValueError,'Incomplete foundation'):verify.verify(path,target)

    def test_port_manifest_pins_sources_and_keeps_licenses_and_no_wholesale_dependency(self):
        data=json.loads((REPO/'provenance/donut-ports.json').read_text())
        self.assertEqual([p['id'] for p in data['ports']],['progress-timers'])
        with zipfile.ZipFile(REPO/data['archive']) as archive:
            for source in data['ports'][0]['source_files']:
                self.assertEqual(hashlib.sha256(archive.read('donut-client-main/'+source['path'])).hexdigest(),source['sha256'])
        self.assertIn('Donut Client contributors',(ROOT/'LICENSE_donut').read_text())
        for build in [ROOT/'build.gradle',ROOT/'fabric/build.gradle',ROOT/'settings.gradle']:
            self.assertNotIn('donut-client-main',build.read_text())
        self.assertIn('LICENSE_donut',(ROOT/'fabric/build.gradle').read_text())
        self.assertEqual(json.loads((ROOT/'fabric/src/main/resources/fabric.mod.json').read_text().replace('${version}','fixture').replace('${target}','26.2').replace('${loader}','0.19.3').replace('${api}','0.155.2+26.2'))['custom']['portedModules'],54)

    def test_runtime_probe_is_separate_and_no_world_acceptance_claimed(self):
        build=(ROOT/'fabric/build.gradle').read_text()
        self.assertIn("gradleProperty('foundationSmoke')",build)
        self.assertIn('build/smoke/${target}',build)
        self.assertIn("sourceSets.main.java.srcDir 'src/smoke/java'",build)
        self.assertNotIn('FoundationSmoke',(ROOT/'fabric/src/main/resources/fabric.mod.json').read_text())
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        self.assertIn('UNKNOWN_NOVA_FOUNDATION_SMOKE_PASS:',workflow)
        self.assertIn('UNKNOWN_NOVA_FOUNDATION_SMOKE_FAIL:',workflow)
        self.assertIn('no world',workflow)

    def test_publication_and_legacy_distribution_remain_blocked(self):
        for name in ['client-release.yml','launcher-release.yml']:
            workflow=(REPO/'.github/workflows'/name).read_text()
            self.assertIn('exit 1',workflow)
            self.assertNotIn('contents: write',workflow)
        beta=(REPO/'.github/workflows/preview-release.yml').read_text()
        self.assertIn('full: true',beta)
        self.assertIn("if: needs.preflight.outputs.publish == 'true'",beta)
        self.assertIn('contents: write',beta)
        core=(REPO/'launcher/crates/nova-core/src/lib.rs').read_text()
        self.assertIn('self.schema == 2',core)
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        self.assertNotIn('published-client-game-smoke',workflow)
        self.assertIn('compilation is NOT game acceptance',workflow)

class CombinedFeatureContracts(unittest.TestCase):
    def test_source_attribution_and_batch_ids(self):
        data=json.loads((REPO/'provenance/combined-features.json').read_text())
        self.assertEqual(len(data['features']),4)
        self.assertEqual(len({f['id'] for f in data['features']}),4)
        for feature in data['features']:
            self.assertTrue(feature['limits'])
            for source in feature['sources']:
                self.assertEqual(hashlib.sha256((REPO/source['path']).read_bytes()).hexdigest(),source['sha256'])
        for name in ['LICENSE_meteor','LICENSE_liquidbounce','NOTICE_clients']:self.assertTrue((ROOT/name).is_file())
    def test_input_adapters_are_separate_and_minus_is_rebindable(self):
        glfw=(ROOT/'fabric/src/mc26.2/java/dev/unknownnova/fabric/PlatformKeys.java').read_text()
        sdl=(ROOT/'fabric/src/mc26.3/java/dev/unknownnova/fabric/PlatformKeys.java').read_text()
        self.assertIn('GLFW_KEY_MINUS',glfw);self.assertIn('InputConstants.KEY_MINUS',sdl)
        self.assertNotIn('org.lwjgl.glfw',sdl)
        self.assertIn('src/mc${target}/java',(ROOT/'fabric/build.gradle').read_text())
    def test_allowlisted_render_hooks_no_server_entity_flag_mutation(self):
        config=json.loads((ROOT/'fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(config['client'],['PlayerOutlineMixin','LightmapGammaMixin','CameraZoomMixin','VisualEnvironmentAccessor','VisualTimelineMixin','VisualTimeProbeMixin','AmbienceFogMixin','AmbienceBackgroundMixin','CameraComfortMixin','FreecamCameraMixin','FreecamFovMixin','FreecamMoveMixin','FreecamCorrectionMixin','FreecamMouseMixin','FreecamInputMixin','FreecamHandMixin','FreecamOverlayMixin','FreecamBodyMixin','AimAssistFrameMixin','FlyAbilitiesMixin','FlyPlayerSaveMixin','CombatKeyAccessor','CombatInputAccessor','CombatPredictionAccessor','CombatActionsMixin','CombatPacketMixin','FullbrightLuminanceMixin','FullbrightEntityMixin','FullbrightEffectAccessor','ZoomHudMixin','RespawnScreenMixin','ToolMiningMixin','SprintMovementMixin','SprintJumpMixin','SprintAttackMixin','SprintActionMixin','ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin','ComfortActivationMixin']);self.assertEqual(config['injectors']['defaultRequire'],1)
        code=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/UtilityModules.java').read_text()
        for forbidden in ['setGlowingTag','setSharedFlag','Serverbound','Thread.sleep','clearInventory']:
            self.assertNotIn(forbidden,code)

class VisualFeatureContracts(unittest.TestCase):
    def test_visual_subset_sources_and_registration_are_explicit(self):
        data=json.loads((REPO/'provenance/visual-features.json').read_text())
        self.assertEqual([f['id'] for f in data['features']],['fullbright','hud-privacy'])
        with zipfile.ZipFile(REPO/'donut-client-main.zip') as archive:
            for feature in data['features']:
                self.assertTrue(feature['limits']);self.assertTrue(feature['licenses'])
                for source in feature['sources']:
                    content=archive.read('donut-client-main/'+source['path']) if 'archive' in source else (REPO/source['path']).read_bytes()
                    self.assertEqual(hashlib.sha256(content).hexdigest(),source['sha256'])
        worklist=json.loads((REPO/'provenance/module-worklist.json').read_text())
        self.assertEqual(len(worklist['implemented_canonical_ids']),54)
        self.assertEqual(len(set(worklist['implemented_canonical_ids'])),54)
        client=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        for token in ['new VisualModules(modules)','visuals.worldChanged()','visuals.closeRendering()']:self.assertIn(token,client)

    def test_gamma_is_scoped_to_render_read_not_saved_options_or_effects(self):
        code=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/VisualModules.java').read_text()
        hook=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/mixin/LightmapGammaMixin.java').read_text()
        self.assertIn('LightmapRenderStateExtractor',hook)
        for token in ['Options;gamma()','Double;floatValue()F','ordinal=0','require=1,allow=1']:self.assertIn(token,hook)
        for token in ['.gamma().set','addEffect(','removeEffect(','setDayTime(','setGlowingTag','setItem(','Serverbound']:
            self.assertNotIn(token,code+hook)
        self.assertIn('publishedGamma=publishedMode==3?',code)
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        self.assertIn('dev.unknownnova.core.VisualContracts',workflow)
        self.assertIn('check.dependsOn visualContractTest',(ROOT/'core/build.gradle').read_text())

    def test_privacy_delegates_keeps_layers_and_states_its_limits(self):
        code=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/VisualModules.java').read_text()
        self.assertEqual(code.count('HudElementRegistry.replaceElement('),10)
        self.assertIn('original.extractRenderState(graphics,delta)',code)
        self.assertNotIn('removeElement(',code)
        self.assertIn('Hände, Welt-Namen, Inventar und geöffnete Screens bleiben sichtbar',code)
        smoke=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['Disabled privacy delegation','Enabled privacy suppression','Privacy cleanup delegation','Gamma restoration','LightmapRenderStateExtractor']:self.assertIn(token,smoke)

    def test_display_setup_retries_downloads_and_preserves_failure_diagnostics(self):
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        self.assertIn('Acquire::Retries=3 update',workflow)
        self.assertIn('Acquire::Retries=3 install',workflow)
        self.assertIn('::error::Virtual-display setup failed:',workflow)
        self.assertIn('${{ runner.temp }}/nova-display-setup.log',workflow)
        self.assertNotIn('continue-on-error',workflow)

class InventoryFeatureContracts(unittest.TestCase):
    def test_inventory_feature_sources_and_limits_are_pinned(self):
        data=json.loads((REPO/'provenance/inventory-features.json').read_text())
        self.assertEqual([f['id'] for f in data['features']],['auto-totem','auto-replenish'])
        self.assertTrue(data['common_policy'])
        with zipfile.ZipFile(REPO/'donut-client-main.zip') as archive:
            for feature in data['features']:
                self.assertTrue(feature['licenses']);self.assertTrue(feature['limits'])
                for source in feature['sources']:
                    content=archive.read('donut-client-main/'+source['path']) if 'archive' in source else (REPO/source['path']).read_bytes()
                    self.assertEqual(hashlib.sha256(content).hexdigest(),source['sha256'])

    def test_one_guarded_vanilla_swap_path_without_cursor_or_selected_slot_writes(self):
        code=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/InventoryModules.java').read_text()
        self.assertEqual(code.count('handleContainerInput('),1)
        for token in ['budget.run(', 'player.containerMenu==player.inventoryMenu','containerId==0','getCarried().isEmpty()', 'mc.isWindowActive()', 'mc.isPaused()', 'isSameItemSameComponents', 'ContainerInput.SWAP', 'delay.reset()']:
            self.assertIn(token,code)
        for token in ['Serverbound','connection.send','setSelectedSlot(','.setItem(','.setCarried(','ContainerInput.PICKUP','ContainerInput.THROW','new InventoryScreen','Thread.sleep','Random']:
            self.assertNotIn(token,code)
        bootstrap=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        for token in ['new InventoryModules(modules)','inventory.worldChanged()','inventory.beginTick()']:self.assertIn(token,bootstrap)
        self.assertLess(bootstrap.index('inventory.beginTick()'),bootstrap.index('modules.tick()'))
        self.assertIn('check.dependsOn inventoryContractTest',(ROOT/'core/build.gradle').read_text())
        self.assertIn('dev.unknownnova.core.InventoryContracts',(REPO/'.github/workflows/build.yml').read_text())

    def test_inventory_runtime_probe_does_not_claim_actual_inventory_actions(self):
        smoke=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['"auto-totem"','"auto-replenish"','inventoryFeatures().attempts()!=0','Empty component guard','Empty stack guard']:
            self.assertIn(token,smoke)
        self.assertIn('NOT physical input/world/gameplay/render acceptance',smoke)
        config=json.loads((ROOT/'fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(config['client'],['PlayerOutlineMixin','LightmapGammaMixin','CameraZoomMixin','VisualEnvironmentAccessor','VisualTimelineMixin','VisualTimeProbeMixin','AmbienceFogMixin','AmbienceBackgroundMixin','CameraComfortMixin','FreecamCameraMixin','FreecamFovMixin','FreecamMoveMixin','FreecamCorrectionMixin','FreecamMouseMixin','FreecamInputMixin','FreecamHandMixin','FreecamOverlayMixin','FreecamBodyMixin','AimAssistFrameMixin','FlyAbilitiesMixin','FlyPlayerSaveMixin','CombatKeyAccessor','CombatInputAccessor','CombatPredictionAccessor','CombatActionsMixin','CombatPacketMixin','FullbrightLuminanceMixin','FullbrightEntityMixin','FullbrightEffectAccessor','ZoomHudMixin','RespawnScreenMixin','ToolMiningMixin','SprintMovementMixin','SprintJumpMixin','SprintAttackMixin','SprintActionMixin','ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin','ComfortActivationMixin'])

    def test_display_setup_uses_only_existing_signed_ubuntu_sources(self):
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        self.assertIn('test -r /etc/apt/sources.list.d/ubuntu.sources',workflow)
        self.assertEqual(workflow.count('Dir::Etc::sourcelist=sources.list.d/ubuntu.sources'),4)
        self.assertEqual(workflow.count('Dir::Etc::sourceparts=-'),4)
        self.assertNotIn('allow-unauthenticated',workflow)
        self.assertNotIn('trusted=yes',workflow)

class DisposableWorldProbeContracts(unittest.TestCase):
    def test_world_probe_is_opt_in_isolated_and_not_default_metadata(self):
        build=(ROOT/'fabric/build.gradle').read_text()
        for token in ["gradleProperty('worldSmoke')",'build/world-smoke/${target}',"sourceSets.main.java.srcDir 'src/worldSmoke/java'",'run/world-smoke/${target}',"json.entrypoints['fabric-client-gametest']",'-Dfabric.client.gametest.modid=unknown-nova','require separate disposable runs']:
            self.assertIn(token,build)
        metadata=(ROOT/'fabric/src/main/resources/fabric.mod.json').read_text()
        self.assertNotIn('WorldInventorySmoke',metadata)
        self.assertNotIn('fabric-client-gametest',metadata)
        self.assertNotIn('novaWorldSmokeTest',metadata)
        verifier=(ROOT/'tools/verify-foundation.py').read_text()
        self.assertIn('Disposable test class in default distribution',verifier)

    def test_real_actions_are_not_replaced_by_direct_client_or_fake_acknowledgements(self):
        probe=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['context.worldBuilder().create()', 'world.getServer().runOnServer', 'server.getPlayerList().getPlayers().getFirst()', 'private void syncAction(){context.waitTicks(3);}', 'server total item count conserved', 'server must accept one offhand totem', 'at most one observed click per real client tick', 'actual disconnect disables', 'custom name mismatch rejected']:
            self.assertIn(token,probe)
        for token in ['createServer(','.handleContainerInput(','.swap(', 'modules().tick()', 'inventoryFeatures().beginTick()', 'new Serverbound', '.getClientPlayer().getInventory().setItem(']:
            self.assertNotIn(token,probe)
        workflow=(REPO/'.github/workflows/build.yml').read_text()
        for token in ['-PworldSmoke=true', 'UNKNOWN_NOVA_WORLD_SMOKE_PASS:', 'UNKNOWN_NOVA_WORLD_SMOKE_FAIL:', 'nova-world-smoke.log', 'DISPOSABLE-SINGLEPLAYER-NOT-A-RELEASE']:
            self.assertIn(token,workflow)

class ViewFeatureContracts(unittest.TestCase):
    def test_scoped_camera_hook_and_no_saved_option_or_world_writes(self):
        view=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/ViewModules.java').read_text()
        for token in ['active.zoomKey.isDown()', 'active.mc.isWindowActive()', '!active.mc.isPaused()', 'active.mc.gui.screen()==null', 'level.hasChunkAt(pos)', 'LightLayer.BLOCK', 'LightLayer.SKY', 'lines=List.of()', 'Level.OVERWORLD', 'Level.NETHER']:
            self.assertIn(token,view)
        for token in ['.fov().set(', '.sensitivity().set(', '.setPos(', 'getChunk(', 'send(', 'setBrightness(', 'new Thread(']:
            self.assertNotIn(token,view)
        hook=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/mixin/CameraZoomMixin.java').read_text()
        for token in ['@Mixin(Camera.class)', 'method="calculateFov"', '@At("RETURN")', 'require=1', 'NovaRendering.fov']:
            self.assertIn(token,hook)
        bootstrap=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        for token in ['new ViewModules(modules,waypoints)', 'views.worldChanged()', 'views.closeRendering()']:
            self.assertIn(token,bootstrap)
        self.assertIn('check.dependsOn viewContractTest',(ROOT/'core/build.gradle').read_text())
        self.assertIn('dev.unknownnova.core.ViewContracts',(REPO/'.github/workflows/build.yml').read_text())

    def test_sources_and_connected_runtime_probe_are_explicit(self):
        data=json.loads((REPO/'provenance/view-features.json').read_text())
        self.assertEqual([f['id'] for f in data['features']],['zoom','world-info'])
        for feature in data['features']:
            for source in feature['sources']:
                self.assertEqual(hashlib.sha256((REPO/source['path']).read_bytes()).hexdigest(),source['sha256'])
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['zoomSamples()>zoomBefore', 'hold-to-zoom delegates when key up','saved FOV unchanged','mouse option unchanged','world-info actual coordinates', 'HUD raw light matches actual client world','F1 inherits hidden-HUD gate','disconnect clears HUD snapshot']:
            self.assertIn(token,world)

class MilestoneFeatureContracts(unittest.TestCase):
    def test_source_and_no_duplicate_module_or_donor_artwork(self):
        data=json.loads((REPO/'provenance/progress-milestones.json').read_text())
        self.assertEqual(data['canonical_id'],'progress-timers')
        for source in data['sources']:
            with zipfile.ZipFile(REPO/source['archive']) as archive:
                self.assertEqual(hashlib.sha256(archive.read('donut-client-main/'+source['path'])).hexdigest(),source['sha256'])
        bootstrap=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        self.assertEqual(bootstrap.count('modules.register(timers)'),1)
        state=(ROOT/'core/src/main/java/dev/unknownnova/core/features/timers/ProgressMilestones.java').read_text()
        for token in ['MAX_BASES=999999','STAGES=3','Math.round(travelX*xPercent()/100)','Math.round(travelY*yPercent()/100)']:
            self.assertIn(token,state)
        hud=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/TimerHud.java').read_text()
        for token in ['VanillaHudElements.CHAT','g.enableScissor(','finally{g.pose().popMatrix();g.disableScissor();}','module.timers().formatted(i)','Funde: ']:
            self.assertIn(token,hud)
        screen=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/ProgressScreen.java').read_text()
        for token in ['ClientConfig','ProgressBarShader','textures/','Files.','setCompleted(3)','modules.enable','feature.start']:
            self.assertNotIn(token,screen)
        self.assertIn('check.dependsOn milestoneContractTest',(ROOT/'core/build.gradle').read_text())
        self.assertIn('dev.unknownnova.core.MilestoneContracts',(REPO/'.github/workflows/build.yml').read_text())

    def test_editor_preview_and_live_hud_are_in_opt_in_probes(self):
        smoke=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['new ProgressScreen(workspace,timers)','new ProgressScreen.Preview(workspace,timers)','one hundred forty themed screens']:
            self.assertIn(token,smoke)
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['context.clickScreenButton("Fortschritt")','editor never activates or starts timer','invalid editor counter preserves previous value','preview leaves module disabled','position reset preserves manual progress','actual progress HUD bounds in viewport','progress HUD inherits F1 gate','disabled progress HUD stops extraction','manual progress remains session-only across disconnect']:
            self.assertIn(token,world)

class LocalProfileContracts(unittest.TestCase):
    def test_profile_boundary_and_sources(self):
        data=json.loads((REPO/'provenance/local-profiles.json').read_text())
        for source in data['sources']:
            if 'archive' in source:
                with zipfile.ZipFile(REPO/source['archive']) as archive:content=archive.read('donut-client-main/'+source['path'])
            else:content=(REPO/source['path']).read_bytes()
            self.assertEqual(hashlib.sha256(content).hexdigest(),source['sha256'])
        store=(ROOT/'core/src/main/java/dev/unknownnova/core/profiles/ProfileStore.java').read_text()
        for token in ['SecureDirectoryStream','NOFOLLOW_LINKS','CREATE_NEW','dir.move(temporary,dir,destination)','channel.tryLock()','MAX_PROFILES=32','ProfileCodec.MAX_BYTES+1']:
            self.assertIn(token,store)
        manager=(ROOT/'core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for token in ['incoming.keySet().equals(expected.keySet())','setting.validate(candidate)','ModuleRegistry.State.DISABLED','setDurationSeconds(i,durations[i])']:
            self.assertIn(token,manager)
        for token in ['.enable(', '.resetFault(', 'remainingMillis(', 'getBoundKeyOf', 'http', 'Serverbound']:
            self.assertNotIn(token,manager)
        self.assertIn('check.dependsOn profileContractTest',(ROOT/'core/build.gradle').read_text())
        self.assertIn('dev.unknownnova.core.ProfileContracts',(REPO/'.github/workflows/build.yml').read_text())

    def test_explicit_ui_and_no_automatic_startup_or_shutdown_loading(self):
        bootstrap=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        for token in ['literal("profiles")','getConfigDir().resolve("unknown-nova/profiles")']:
            self.assertIn(token,bootstrap)
        for token in ['profiles.load(', 'profiles.prepareLoad(', 'profiles.save(', 'profiles.list(']:
            self.assertNotIn(token,bootstrap)
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['profile save requires second confirmation','profile load requires second confirmation','profile never activates','active-module profile load refused without partial apply','profile delete requires second confirmation','profile roundtrip restores all settings favorites and durations']:
            self.assertIn(token,world)

class SoundFeatureContracts(unittest.TestCase):
    def test_sources_scoped_listener_and_no_packet_or_audio_mutation(self):
        data=json.loads((REPO/'provenance/sound-detector.json').read_text())
        self.assertEqual(data['canonical_id'],'sound-detector')
        for source in data['sources']:
            with zipfile.ZipFile(REPO/source['archive']) as archive:
                self.assertEqual(hashlib.sha256(archive.read('donut-client-main/'+source['path'])).hexdigest(),source['sha256'])
        module=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/SoundDetectorModule.java').read_text()
        for token in ['SoundEventListener','addListener(this)','removeListener(this)','scope.own','sound.isRelative()','SoundInstance.Attenuation.LINEAR','!mc.isSameThread()','SoundHistory.inRange','VanillaHudElements.CHAT']:
            self.assertIn(token,module)
        for token in ['Serverbound','Clientbound','@Mixin','setVolume','setSound','cancel(','getChunk','playSound','UUID','actorName','Files.']:
            self.assertNotIn(token,module)
        config=json.loads((ROOT/'fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(config['client'],['PlayerOutlineMixin','LightmapGammaMixin','CameraZoomMixin','VisualEnvironmentAccessor','VisualTimelineMixin','VisualTimeProbeMixin','AmbienceFogMixin','AmbienceBackgroundMixin','CameraComfortMixin','FreecamCameraMixin','FreecamFovMixin','FreecamMoveMixin','FreecamCorrectionMixin','FreecamMouseMixin','FreecamInputMixin','FreecamHandMixin','FreecamOverlayMixin','FreecamBodyMixin','AimAssistFrameMixin','FlyAbilitiesMixin','FlyPlayerSaveMixin','CombatKeyAccessor','CombatInputAccessor','CombatPredictionAccessor','CombatActionsMixin','CombatPacketMixin','FullbrightLuminanceMixin','FullbrightEntityMixin','FullbrightEffectAccessor','ZoomHudMixin','RespawnScreenMixin','ToolMiningMixin','SprintMovementMixin','SprintJumpMixin','SprintAttackMixin','SprintActionMixin','ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin','ComfortActivationMixin'])
        self.assertIn('check.dependsOn soundContractTest',(ROOT/'core/build.gradle').read_text())
        self.assertIn('dev.unknownnova.core.SoundContracts',(REPO/'.github/workflows/build.yml').read_text())

    def test_real_sound_test_uses_independent_listener_and_server_command(self):
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['implements net.minecraft.client.sounds.SoundEventListener','execute at @a run playsound minecraft:block.chest.open','real positional playback retained','configured range rejects sound confirmed by independent vanilla listener','block category opt-out rejects real playback','actual monotonic sound expiry','sound HUD inherits F1 visibility gate','re-enable registers exactly one listener','disconnect removes sound listener and observations']:
            self.assertIn(token,world)
        self.assertNotIn('nova.soundFeatures().onPlaySound(',world)
        self.assertNotIn('nova.soundFeatures().history.add(',world)

class EnvironmentFeatureContracts(unittest.TestCase):
    def test_environment_sources_and_precise_partial_scope(self):
        data=json.loads((REPO/'provenance/environment-features.json').read_text())
        self.assertEqual(data['canonical_ids'],['time-changer','world-info'])
        with zipfile.ZipFile(REPO/'donut-client-main.zip') as archive:
            for source in data['sources']:
                self.assertEqual(hashlib.sha256(archive.read('donut-client-main/'+source['path'])).hexdigest(),source['sha256'])
        for source in data['comparisons']:
            self.assertEqual(hashlib.sha256((REPO/source['path']).read_bytes()).hexdigest(),source['sha256'])
        notice=(ROOT/'NOTICE_clients').read_text()
        for token in ['Donut Client contributors','VisualTimeProbeMixin','AmbienceFogMixin','AmbienceBackgroundMixin','Spectre-derived','NOT included','environment-features.json']:self.assertIn(token,notice)
        module=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/TimeChangerModule.java').read_text()
        for token in ['!self.mc.isSameThread()','hasFixedTime()','DimensionType.Skybox.OVERWORLD','attributeProbe()!=probe','!VISUAL.contains(attribute)','environment.invalidateTickCache()','VisualClock.select','world=null;environment=null;']:self.assertIn(token,module)
        for token in ['setDayTime','setGameTime','setWeather','Serverbound','Clientbound','setGamma','getOptions','setVolume','Thread.sleep']:self.assertNotIn(token,module)
        client=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        for token in ['new TimeChangerModule(modules)','time.worldChanged()','time.closeRendering()']:self.assertIn(token,client)
        self.assertIn('check.dependsOn environmentContractTest',(ROOT/'core/build.gradle').read_text())
        self.assertIn('dev.unknownnova.core.EnvironmentContracts',(REPO/'.github/workflows/build.yml').read_text())

    def test_light_reads_bounded_and_only_loaded_and_settings_are_paged(self):
        view=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/ViewModules.java').read_text()
        for token in ['LightSurvey','survey.step(','!level.hasChunkAt(sample)','level.isOutsideBuildHeight(sample)','survey.clear()','cooldown>=20','Keine Lichtquellen-/Spawn-/Basiserkennung']:self.assertIn(token,view)
        for token in ['getChunk(','ChunkStatus','CompletableFuture','new Thread','setBlock','buildBoxes','SessionWorker']:self.assertNotIn(token,view)
        settings=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/ModuleSettingsScreen.java').read_text()
        for token in ['private int rows()','private int pages()','for(var setting:visible())','rebuildWidgets()','page=Math.min(pages()-1,page+1)']:self.assertIn(token,settings)
        smoke=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['actual camera probe samples selected midnight','visual time never changes authoritative server day time','client synchronized time and gameplay sky darkening unchanged','server time update does not overwrite selected visual phase','completed light histograms match independent actual loaded-world reads','paged World Info settings expose radius and threshold controls','disconnect removes visual-time cached environment']:self.assertIn(token,smoke)

    def test_clock_adapters_are_isolated_not_global_clock_mutations(self):
        for target,token in [('26.2','original.getTotalTicks(definition)'),('26.3','original.getInstance(definition)')]:
            code=(ROOT/f'fabric/src/mc{target}/java/dev/unknownnova/fabric/PlatformClocks.java').read_text()
            self.assertIn('definition.is(WorldClocks.OVERWORLD)',code)
            self.assertIn(token,code)
            for forbidden in ['handleUpdates','setTime','@Mixin','event.cancel','setClock']:self.assertNotIn(forbidden,code)
        hook=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/mixin/VisualTimelineMixin.java').read_text()
        self.assertIn('ClockManager nova$visualClock(ClockManager original)',hook)
        self.assertIn('nova$clock==null?original:PlatformClocks.visual(original,nova$clock)',hook)

    def test_metadata_retains_project_agpl_and_all_donor_notices(self):
        metadata=json.loads((ROOT/'fabric/src/main/resources/fabric.mod.json').read_text())
        self.assertEqual(metadata['license'],['AGPL-3.0-only','GPL-3.0-only','GPL-3.0-or-later','MIT'])
        self.assertEqual((ROOT/'LICENSE').read_bytes(),(REPO/'LICENSE').read_bytes())
        self.assertIn('GNU AFFERO GENERAL PUBLIC LICENSE',(ROOT/'LICENSE').read_text())
        self.assertIn('does not relicense donor work',(ROOT/'NOTICE_clients').read_text())


class WorkspaceToolsContracts(unittest.TestCase):
    def test_explicit_profile_review_is_captured_and_one_shot(self):
        base=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
        ui=(base/'ProfileScreen.java').read_text()
        self.assertIn('profiles.prepareLoad(draft)',ui)
        self.assertNotIn('profiles.load(',ui)
        review=(base/'ProfileLoadScreen.java').read_text()
        for token in ['profiles.applyReview(captured)','!review.current()','!minecraft.isWindowActive()','void removed()','profiles.canApply()']:
            self.assertIn(token,review)
        core=(ROOT/'core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for token in ['baseline.clone()','source.clone()','review.used=true','apply(review.source)','List.copyOf(result)']:
            self.assertIn(token,core)

    def test_hotkeys_use_vanilla_storage_and_workspace_composition(self):
        base=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
        bindings=(base/'ModuleBindings.java').read_text()
        for token in ['registerKeyMapping','mc.options.keyMappings','while(key.consumeClick())','mc.isWindowActive()','!mc.isPaused()','mc.gui.screen()==null','State.DISABLED','State.ENABLED']:
            self.assertIn(token,bindings)
        for token in ['Files.','profiles.load','resetFault(','KeyboardHandler','Serverbound']:
            self.assertNotIn(token,bindings)
        for target in ['26.2','26.3']:
            platform=(ROOT/f'fabric/src/mc{target}/java/dev/unknownnova/fabric/PlatformKeys.java').read_text()
            self.assertIn('InputConstants.UNKNOWN.getValue()',platform)
        workspace=(base/'NovaScreen.java').read_text()
        self.assertIn('WorkspaceQuery.find(',workspace)
        self.assertIn('shownStates.equals(states())',workspace)
