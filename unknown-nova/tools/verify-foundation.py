#!/usr/bin/env python3
"""Verify the built foundation's package/metadata boundary, not runtime compatibility."""
import argparse
import json
from pathlib import Path
import zipfile

ROOT=Path(__file__).resolve().parents[1]
# Finite reviewed namespace budget for the expanded original Nova implementation.
# Previous built archive316 entries +11 reviewed Freecam classfiles =327.
# +9 reviewed Aim/Fly classfiles (2 rules,1 aim,3 flight,3 hooks) =336.
# +14 reviewed combat classfiles (rules1, trigger1, anchor4, guard2, hooks5, target swing1) =350. No new namespace/assets.
# +8 reviewed Totem/Fullbright support classes =358; no new namespaces.
# +3 reviewed ZoomDynamics / ZoomHud / RespawnScreen classfiles =361.
# +3 AutoTool support classes (rules, timing, required mining hook) =364.
# +3 required camera-effect weather/effect-fog/Vanilla-fog hooks =377; no new renderer/assets.
# +1 target-specific26.2 GameRenderer/26.3 LocalPlayer activation hook =378.
MAX_ENTRIES=378


REQUIRED_FILES = ['dev/unknownnova/fabric/mixin/ComfortActivationMixin.class','dev/unknownnova/fabric/mixin/ComfortWeatherMixin.class','dev/unknownnova/fabric/mixin/ComfortEffectFogMixin.class','dev/unknownnova/fabric/mixin/ComfortFogMixin.class','dev/unknownnova/core/features/combined/SprintRules.class','dev/unknownnova/core/features/combined/SprintRules$State.class','dev/unknownnova/fabric/SprintModule.class','dev/unknownnova/fabric/mixin/SprintMovementMixin.class','dev/unknownnova/fabric/mixin/SprintJumpMixin.class','dev/unknownnova/fabric/mixin/SprintAttackMixin.class','dev/unknownnova/fabric/mixin/SprintActionMixin.class','dev/unknownnova/core/features/combined/ToolInventoryRules.class','dev/unknownnova/core/features/combined/ToolInventoryRules$Gate.class','dev/unknownnova/fabric/ToolInventoryController.class','dev/unknownnova/fabric/ToolBedTracker.class','dev/unknownnova/core/features/combined/ToolRules.class','dev/unknownnova/core/features/combined/ToolTiming.class','dev/unknownnova/fabric/mixin/ToolMiningMixin.class','dev/unknownnova/core/features/combined/ZoomDynamics.class','dev/unknownnova/fabric/mixin/ZoomHudMixin.class','dev/unknownnova/fabric/mixin/RespawnScreenMixin.class','dev/unknownnova/fabric/TotemSequence.class','dev/unknownnova/fabric/TotemSequence$Options.class','dev/unknownnova/fabric/TotemSequence$Step.class','dev/unknownnova/fabric/TotemSequence$InventoryAction.class','dev/unknownnova/fabric/NightVisionLease.class','dev/unknownnova/fabric/mixin/FullbrightLuminanceMixin.class','dev/unknownnova/fabric/mixin/FullbrightEntityMixin.class','dev/unknownnova/fabric/mixin/FullbrightEffectAccessor.class','dev/unknownnova/fabric/PlatformCombat.class','dev/unknownnova/core/features/combined/CombatRules.class','dev/unknownnova/fabric/TriggerbotModule.class','dev/unknownnova/fabric/AnchorMacroModule.class','dev/unknownnova/fabric/AnchorMacroModule$Step.class','dev/unknownnova/fabric/AnchorMacroModule$Pending.class','dev/unknownnova/fabric/AnchorMacroModule$Look.class','dev/unknownnova/fabric/AnchorGuard.class','dev/unknownnova/fabric/AnchorGuard$Spot.class','dev/unknownnova/fabric/mixin/CombatKeyAccessor.class','dev/unknownnova/fabric/mixin/CombatInputAccessor.class','dev/unknownnova/fabric/mixin/CombatPredictionAccessor.class','dev/unknownnova/fabric/mixin/CombatActionsMixin.class','dev/unknownnova/fabric/mixin/CombatPacketMixin.class','dev/unknownnova/core/features/combined/AimAssistRules.class','dev/unknownnova/core/features/combined/AimAssistRules$Delta.class','dev/unknownnova/fabric/AimAssistModule.class','dev/unknownnova/fabric/FlyModule.class','dev/unknownnova/fabric/FlyModule$Session.class','dev/unknownnova/fabric/FlyModule$FlightFlags.class','dev/unknownnova/fabric/mixin/AimAssistFrameMixin.class','dev/unknownnova/fabric/mixin/FlyAbilitiesMixin.class','dev/unknownnova/fabric/mixin/FlyPlayerSaveMixin.class','dev/unknownnova/core/features/combined/FreecamMotion$Position.class','dev/unknownnova/core/features/combined/FreecamMotion$Rotation.class','dev/unknownnova/fabric/FreecamModule$1.class','dev/unknownnova/fabric/mixin/FreecamCameraMixin.class','dev/unknownnova/fabric/mixin/FreecamMouseMixin.class','dev/unknownnova/fabric/mixin/FreecamInputMixin.class','dev/unknownnova/fabric/mixin/FreecamHandMixin.class','dev/unknownnova/fabric/mixin/FreecamOverlayMixin.class','dev/unknownnova/fabric/mixin/FreecamBodyMixin.class','dev/unknownnova/fabric/FreecamModule.class','dev/unknownnova/core/features/combined/FreecamMotion.class','dev/unknownnova/core/features/combined/SurvivalHudRules.class','dev/unknownnova/fabric/SurvivalHudModules.class','dev/unknownnova/core/features/combined/ItemHudRules.class','dev/unknownnova/fabric/ItemHudModules.class','dev/unknownnova/core/features/combined/UtilitySessions.class','dev/unknownnova/fabric/UtilityToolsScreen.class','dev/unknownnova/core/features/combined/WaypointSetAnalysis.class','dev/unknownnova/fabric/WaypointSetScreen.class','dev/unknownnova/core/features/combined/WaypointGeometry.class','dev/unknownnova/fabric/WaypointGeometryScreen.class','dev/unknownnova/fabric/WaypointReferenceScreen.class','dev/unknownnova/core/features/combined/AdventureTools.class','dev/unknownnova/fabric/AdventureToolsScreen.class','dev/unknownnova/core/features/combined/FieldSessions.class','dev/unknownnova/core/features/combined/FieldHudRules.class','dev/unknownnova/fabric/FieldHudModules.class','dev/unknownnova/core/features/combined/AdventureHudRules.class','dev/unknownnova/fabric/AdventureHudModules.class','dev/unknownnova/core/features/combined/HudLayoutTools.class','dev/unknownnova/core/features/combined/UtilityHudPreview.class','dev/unknownnova/fabric/HudLayoutToolsScreen.class','dev/unknownnova/fabric/HudCardPickerScreen.class','dev/unknownnova/fabric/UtilityHudModules.class','dev/unknownnova/core/features/combined/UtilityHudRules.class','dev/unknownnova/fabric/NovaClient.class','dev/unknownnova/fabric/NovaScreen.class','dev/unknownnova/core/ModuleRegistry.class','LICENSE','LICENSE_donut','dev/unknownnova/core/features/timers/CountdownTimers.class','dev/unknownnova/fabric/TimerScreen.class','dev/unknownnova/fabric/TimerHud.class','dev/unknownnova/fabric/ProgressScreen.class','dev/unknownnova/fabric/ProfileScreen.class','dev/unknownnova/core/profiles/ProfileManager.class','dev/unknownnova/core/profiles/ProfileStore.class','dev/unknownnova/core/profiles/ProfileCodec.class','dev/unknownnova/core/features/timers/ProgressMilestones.class','dev/unknownnova/fabric/UtilityModules.class','dev/unknownnova/fabric/PlatformKeys.class','dev/unknownnova/fabric/mixin/PlayerOutlineMixin.class','LICENSE_meteor','LICENSE_liquidbounce','NOTICE_clients','dev/unknownnova/fabric/VisualModules.class','dev/unknownnova/fabric/InventoryModules.class','dev/unknownnova/core/features/combined/InventoryRules.class','dev/unknownnova/fabric/mixin/LightmapGammaMixin.class','dev/unknownnova/fabric/mixin/CameraZoomMixin.class','dev/unknownnova/fabric/ViewModules.class','dev/unknownnova/fabric/PlatformClocks.class','dev/unknownnova/fabric/ObservationModules.class','dev/unknownnova/fabric/ObservationScreen.class','dev/unknownnova/core/features/combined/ObservationRules.class','dev/unknownnova/fabric/TimeChangerModule.class','dev/unknownnova/core/features/combined/LightSurvey.class','dev/unknownnova/core/features/combined/VisualClock.class','dev/unknownnova/fabric/mixin/VisualEnvironmentAccessor.class','dev/unknownnova/fabric/mixin/VisualTimelineMixin.class','dev/unknownnova/fabric/mixin/VisualTimeProbeMixin.class','dev/unknownnova/fabric/SoundDetectorModule.class','dev/unknownnova/fabric/SoundHistoryScreen.class','dev/unknownnova/core/features/combined/SoundHistory.class','dev/unknownnova/core/features/combined/ViewRules.class']

def verify(path,target):
    if target not in ('26.2','26.3'): raise ValueError('Unsupported target')
    with zipfile.ZipFile(path) as jar:
        names=jar.namelist()
        if len(names)!=len(set(names)): raise ValueError('Duplicate entries')
        if len(names)>MAX_ENTRIES: raise ValueError(f'Excessive entries: {len(names)} > {MAX_ENTRIES}')
        if sum(i.file_size for i in jar.infolist())>16*1024*1024: raise ValueError('Oversized foundation')
        for name in names:
            if '..' in name or '\\' in name or name.startswith('/') or 'spectre' in name.lower(): raise ValueError('Legacy or unsafe entry')
            if not (name.startswith(('dev/','META-INF/')) or name in ('LICENSE','LICENSE_donut','LICENSE_meteor','LICENSE_liquidbounce','NOTICE_clients','fabric.mod.json','nova-client.mixins.json','assets/unknown-nova/lang/de_de.json','assets/unknown-nova/lang/en_us.json','assets/','assets/unknown-nova/','assets/unknown-nova/lang/')): raise ValueError('Unapproved asset/package: '+name)
            if name.endswith('.class') and not name.startswith('dev/unknownnova/'): raise ValueError('Foreign class')
            if name.startswith(('dev/unknownnova/fabric/FoundationSmoke','dev/unknownnova/fabric/WorldInventorySmoke','dev/unknownnova/fabric/LauncherDistributionProbe')):
                raise ValueError('Disposable test class in default distribution')
        metadata=json.loads(jar.read('fabric.mod.json'))
        if metadata.get('license') != ['AGPL-3.0-only', 'GPL-3.0-only', 'GPL-3.0-or-later', 'MIT']: raise ValueError('Bundled license notices inconsistent with project/donor licenses')
        if metadata.get('id')!='unknown-nova' or metadata.get('environment')!='client': raise ValueError('Wrong mod identity')
        if metadata.get('depends',{}).get('minecraft')!='='+target: raise ValueError('Wrong exact target')
        if metadata.get('entrypoints')!={'client':['dev.unknownnova.fabric.NovaClient']}: raise ValueError('Foreign entrypoint')
        if metadata.get('mixins') != ['nova-client.mixins.json'] or metadata.get('jars') or metadata.get('accessWidener'): raise ValueError('Unexpected injection/embedded dependency')
        mixins=json.loads(jar.read('nova-client.mixins.json'))
        if mixins != {'required':True,'package':'dev.unknownnova.fabric.mixin','compatibilityLevel':'JAVA_25','client':['PlayerOutlineMixin','LightmapGammaMixin','CameraZoomMixin','VisualEnvironmentAccessor','VisualTimelineMixin','VisualTimeProbeMixin','CameraComfortMixin','FreecamCameraMixin','FreecamMouseMixin','FreecamInputMixin','FreecamHandMixin','FreecamOverlayMixin','FreecamBodyMixin','AimAssistFrameMixin','FlyAbilitiesMixin','FlyPlayerSaveMixin','CombatKeyAccessor','CombatInputAccessor','CombatPredictionAccessor','CombatActionsMixin','CombatPacketMixin','FullbrightLuminanceMixin','FullbrightEntityMixin','FullbrightEffectAccessor','ZoomHudMixin','RespawnScreenMixin','ToolMiningMixin','SprintMovementMixin','SprintJumpMixin','SprintAttackMixin','SprintActionMixin','ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin','ComfortActivationMixin'],'injectors':{'defaultRequire':1}}: raise ValueError('Unexpected mixin contents')
        if metadata.get('custom')!={'novaFoundation':1,'novaTarget':target,'portedModules':54}: raise ValueError('Unverified port claim')
        for name in REQUIRED_FILES:
            if name not in names: raise ValueError('Incomplete foundation: '+name)
    return metadata


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--target',choices=['26.2','26.3'],required=True);args=parser.parse_args()
    path=ROOT/'fabric/build'/args.target/'libs'/f"unknown-nova-{json.loads((ROOT.parent/'beta-release.json').read_text())['version']}+mc{args.target}.jar"
    with zipfile.ZipFile(path) as built:
        print('::notice::Combat archive inventory: '+', '.join(n for n in built.namelist() if any(x in n for x in ('Combat','Triggerbot','Anchor','Totem','Fullbright','NightVision'))),flush=True)
    try:
        verify(path,args.target)
    except (ValueError, KeyError, OSError) as error:
        message=str(error).replace('%','%25').replace('\r','%0D').replace('\n','%0A')
        print('::error::JAR boundary verification failed: '+message,flush=True)
        raise
    with zipfile.ZipFile(path) as built: print(f'::notice::JAR entry budget: {len(built.namelist())}/{MAX_ENTRIES}',flush=True)
    print(f'PASS independent {args.target} JAR boundary; fifty-four canonical modules; not a game/world acceptance.')
