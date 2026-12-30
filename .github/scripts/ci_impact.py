#!/usr/bin/env python3
"""Conservative, dependency-aware CI selection. No network, third-party action or shell evaluation.
Skipped jobs are NOT evidence. Manual/reusable runs and unreadable change ranges select full CI.
"""
import json
import os
from pathlib import Path
import subprocess

CONTRACTS = ['CoreContracts', 'TimerContracts', 'CombinedContracts', 'VisualContracts',
             'InventoryContracts', 'ViewContracts', 'MilestoneContracts', 'ProfileContracts',
             'SoundContracts', 'EnvironmentContracts']
FLAGS = ['source', 'core', 'fabric', 'runtime', 'runtime_world', 'distribution', 'world', 'ui', 'native', 'availability', 'policy']
FEATURE_CONTRACTS = {
    'CountdownDuration.java': 'TimerContracts', 'ProgressTimerModule.java': 'TimerContracts',
    'CountdownTimers.java': 'TimerContracts', 'ProgressMilestones.java': 'MilestoneContracts', 'ProgressStyle.java': 'MilestoneContracts',
    'SprintRules.java': 'CombinedContracts', 'ToolInventoryRules.java': 'CombinedContracts', 'ToolRules.java': 'CombinedContracts', 'ToolTiming.java': 'CombinedContracts', 'FeatureRules.java': 'CombinedContracts', 'UtilityHudRules.java': 'CombinedContracts', 'UtilitySessions.java': 'CombinedContracts', 'ItemHudRules.java': 'CombinedContracts', 'SurvivalHudRules.java': 'CombinedContracts', 'FreecamMotion.java': 'CombinedContracts', 'AimAssistRules.java': 'CombinedContracts', 'CombatRules.java': 'CombinedContracts', 'AdventureHudRules.java': 'CombinedContracts', 'AdventureTools.java': 'CombinedContracts', 'FieldHudRules.java': 'CombinedContracts', 'FieldSessions.java': 'CombinedContracts', 'RespawnHistory.java': 'CombinedContracts', 'RespawnHistoryView.java': 'CombinedContracts', 'InventoryRules.java': 'InventoryContracts',
    'VisualRules.java': 'VisualContracts', 'ZoomDynamics.java': 'ViewContracts', 'ZoomTransition.java': 'ViewContracts', 'ViewRules.java': 'ViewContracts', 'HudRules.java': 'ViewContracts', 'HudLayoutTools.java': 'ViewContracts', 'UtilityHudPreview.java': 'ViewContracts', 'HudPlacement.java': 'ViewContracts', 'HudAlignment.java': 'ViewContracts',
    'SoundRoutes.java': 'SoundContracts', 'SessionExchange.java': 'SoundContracts', 'SoundHistory.java': 'SoundContracts', 'SoundHistoryView.java': 'SoundContracts', 'LightSurvey.java': 'EnvironmentContracts',
    'VisualClock.java': 'EnvironmentContracts', 'AmethystMarkers.java': 'EnvironmentContracts', 'ObservationRules.java': 'EnvironmentContracts', 'WaypointBook.java': 'ViewContracts', 'WaypointExchange.java': 'ViewContracts', 'WaypointDerivations.java': 'ViewContracts', 'WaypointGeometry.java': 'ViewContracts', 'WaypointSetAnalysis.java': 'ViewContracts',
}
POLICY_FILES = {'.github/workflows/beta-build-diagnostic.yml','.github/workflows/preview-release.yml', '.github/scripts/beta_release.py', '.github/scripts/tests/test_beta_release.py','.github/workflows/build.yml', '.github/workflows/launcher.yml',
                '.github/scripts/ci_impact.py', '.github/scripts/.gitignore', '.github/scripts/tests/test_ci_impact.py',
                '.github/scripts/tests/test_ci_workflows.py'}

def select(paths, full=False, reason='changed paths'):
    paths = sorted(set(paths))
    plan = {key: bool(full) for key in FLAGS}
    contracts = set(CONTRACTS if full else [])
    targets = set()
    if full:
        targets.update(['26.2', '26.3'])
    for path in paths if not full else []:
        # Only documentation outside executable resource trees is ignored.
        if path in POLICY_FILES:
            plan['policy'] = True
        elif path == '.github/scripts/run_python_tests.py':
            plan.update(source=True, native=True)  # same Python tests/exit status, clearer failure diagnostics
        elif path in ('README.md', 'Plan.md') or path.startswith('provenance/') or (
            path.endswith('.md') and not path.startswith(('unknown-nova/fabric/src/', 'launcher/ui/src/'))
        ):
            # Provenance is an executable integrity contract, not plain prose.
            if path.startswith('provenance/') and not path.endswith('.md'):
                plan['source'] = True
        elif path == 'raven-bS-master.zip':
            plan['source'] = True  # retired reference archive, never a runtime/build dependency
        elif path.startswith('unknown-nova/core/src/test/java/'):
            name = Path(path).stem
            contracts.update([name] if name in CONTRACTS else CONTRACTS)
            plan['core'] = True
        elif path.startswith('unknown-nova/core/src/main/java/'):
            name = Path(path).name
            if name == 'WorkspaceLayout.java':
                contracts.add('CoreContracts')  # pure ClickGUI geometry, no feature behavior/schema changes
            elif '/profiles/' in path:
                contracts.add('ProfileContracts')
            elif '/features/' in path and name in FEATURE_CONTRACTS:
                contracts.add(FEATURE_CONTRACTS[name])
                if name == 'ToolInventoryRules.java':
                    contracts.add('InventoryContracts')  # tool borrowing shares Totem/Replenish budget/context
                if name == 'SessionExchange.java':
                    contracts.add('EnvironmentContracts')  # same strict codec also transfers explicit watch definitions
                if name in ('HudPlacement.java','HudAlignment.java','HudRules.java','HudLayoutTools.java'):
                    contracts.update(['ViewContracts','MilestoneContracts','ProfileContracts'])  # progress Drag shares placement/layout
                if name in ('ObservationRules.java', 'HudRules.java', 'ViewRules.java', 'HudPlacement.java'):
                    contracts.add('ProfileContracts')  # new canonical settings/favorite keys
                if name in ('CountdownTimers.java', 'ProgressTimerModule.java', 'ProgressMilestones.java', 'ProgressStyle.java'):
                    contracts.update(['TimerContracts', 'MilestoneContracts', 'ProfileContracts'])
            else:
                contracts.update(CONTRACTS)  # registry/settings/lifecycle or an unmapped new feature
            for key in ['source', 'core', 'fabric', 'runtime']:
                plan[key] = True
            targets.update(['26.2', '26.3'])
            if path != 'unknown-nova/core/src/main/java/dev/unknownnova/core/features/timers/ProgressMilestones.java':
                plan['runtime_world'] = True
        elif path.startswith('unknown-nova/fabric/src/launcherProbe/'):
            plan.update(fabric=True, world=True)
            targets.update(['26.2', '26.3'])
        elif path.startswith('unknown-nova/fabric/src/'):
            plan.update(source=True, fabric=True, runtime=True)
            if Path(path).name in ('InventoryModules.java','ToolInventoryController.java'):
                plan['core'] = True
                contracts.update(['CombinedContracts','InventoryContracts'])
            if path not in ('unknown-nova/fabric/src/main/java/dev/unknownnova/fabric/ProgressScreen.java',
                            'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java'):
                plan['runtime_world'] = True
            if '/src/mc26.2/' in path:
                targets.add('26.2')
            elif '/src/mc26.3/' in path:
                targets.add('26.3')
            else:
                targets.update(['26.2', '26.3'])
            if '/src/worldSmoke/' in path:
                plan['world'] = True  # shared by standalone and native companion worlds
        elif path == 'unknown-nova/tools/run-core-contracts.py':
            plan.update(core=True, policy=True)
            contracts.update(['CoreContracts', 'EnvironmentContracts'])  # exercise two task mappings, no client change
        elif path.startswith('unknown-nova/tools/'):
            plan['source'] = True
            if path.endswith('verify-foundation.py'):
                plan.update(fabric=True, distribution=True)
                targets.update(['26.2', '26.3'])
            elif path.endswith('ci-command.py'):
                plan.update(core=True, fabric=True, runtime=True, runtime_world=True, world=True)
                contracts.update(CONTRACTS)
                targets.update(['26.2', '26.3'])
        elif path == 'unknown-nova/NOTICE_clients':
            plan.update(source=True, fabric=True, distribution=True)
            targets.update(['26.2', '26.3'])
        elif path.startswith('unknown-nova/'):
            # Gradle settings/build/dependency/license changes can alter every client artifact.
            plan.update(source=True, core=True, fabric=True, runtime=True, runtime_world=True, distribution=True, world=True)
            contracts.update(CONTRACTS)
            targets.update(['26.2', '26.3'])
        elif path == 'launcher/tools/tests/test_release.py':
            plan.update(source=True, distribution=True)  # Python boundary fixture, not native launcher code
        elif path in ('launcher/ui/package.json','launcher/ui/package-lock.json','launcher/ui/yarn.lock'):
            plan['native'] = True  # dependency/toolchain changes affect native packaging and its security gates
        elif path.startswith('launcher/ui/'):
            plan['ui'] = True
        elif path == 'launcher/tools/check-targets.py':
            plan['availability'] = True
        elif path.startswith('launcher/'):
            # Native/runtime/installer and package scripts still form a coupled three-OS suite.
            plan['native'] = True
            if path.startswith(('launcher/crates/nova-core/', 'launcher/crates/minecraft/')) or path in (
                'launcher/Cargo.toml', 'launcher/Cargo.lock', 'launcher/tools/build-release.py', 'launcher/tools/temurin_catalog.py'
            ):
                plan.update(fabric=True, distribution=True, world=True)
                targets.update(['26.2', '26.3'])
            elif path.startswith('launcher/crates/launcher/src/nova') or path in (
                'launcher/tools/distribution-game-smoke.py', 'launcher/tools/offline-distribution-game-smoke.sh'
            ):
                plan.update(fabric=True, world=True)
                targets.update(['26.2', '26.3'])
        else:
            # Unknown executable/config/source changes must never silently turn coverage off.
            return select([], full=True, reason='unmapped path: ' + path)
    plan['contracts'] = [name for name in CONTRACTS if name in contracts]
    plan['targets'] = sorted(targets or {'26.2', '26.3'})
    plan['reason'] = reason
    return plan

def changed_paths(event, event_name, run=subprocess.check_output):
    if event_name == 'push':
        base, head = event.get('before'), event.get('after')
    elif event_name == 'pull_request':
        pr = event['pull_request']
        base, head = pr['base']['sha'], pr['head']['sha']
        # Compare the PR against its merge base, not unrelated advances on its target branch.
        # Merge-base is resolved only after validating both SHA arguments below.
    else:
        return None
    if not base or not head or len(base) != 40 or len(head) != 40 or set(base) == {'0'}:
        return None
    if any(c not in '0123456789abcdef' for c in base + head):
        return None
    if event_name == 'pull_request':
        base = run(['git', 'merge-base', base, head], text=True).strip()
        if len(base) != 40 or any(c not in '0123456789abcdef' for c in base):
            return None
    # Treat renames as delete+add, including their OLD dependency path.
    result = run(['git', 'diff', '--name-only', '-z', '--no-renames', base, head, '--'])
    return result.decode('utf-8', errors='strict').rstrip('\0').split('\0') if result else []

def main():
    try:
        event = json.loads(Path(os.environ['GITHUB_EVENT_PATH']).read_text())
        paths = None if os.environ.get('NOVA_CI_FULL') == 'true' else changed_paths(event, os.environ.get('GITHUB_EVENT_NAME', ''))
        plan = select(paths or [], full=paths is None,
                      reason='manual/reusable/missing base: full suite' if paths is None else 'changed paths and dependencies')
    except (KeyError, TypeError, ValueError, OSError, subprocess.SubprocessError) as error:
        plan = select([], full=True, reason='change detection unavailable: ' + type(error).__name__)
    print(json.dumps(plan, indent=2))
    if os.environ.get('GITHUB_OUTPUT'):
        with open(os.environ['GITHUB_OUTPUT'], 'a') as stream:
            for key, value in plan.items():
                if key != 'reason':
                    stream.write(f'{key}={json.dumps(value, separators=(",", ":"))}\n')
    if os.environ.get('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a') as stream:
            stream.write('## Selected CI scope\n\n```json\n' + json.dumps(plan, indent=2) + '\n```\n'
                         '\nSkipped jobs are not new test evidence. Manual dispatch runs the full suite.\n')
if __name__ == '__main__':
    main()
