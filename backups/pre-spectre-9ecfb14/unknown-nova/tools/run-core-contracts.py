#!/usr/bin/env python3
"""Execute affected Gradle contracts once; no selection means the ordinary complete core check."""
import json
import os
from pathlib import Path
import subprocess
import sys

TASKS = {
    'CoreContracts': 'contractTest', 'TimerContracts': 'timerContractTest',
    'CombinedContracts': 'combinedContractTest', 'VisualContracts': 'visualContractTest',
    'InventoryContracts': 'inventoryContractTest', 'ViewContracts': 'viewContractTest',
    'MilestoneContracts': 'milestoneContractTest', 'ProfileContracts': 'profileContractTest',
    'SoundContracts': 'soundContractTest', 'EnvironmentContracts': 'environmentContractTest',
}
def command(selection):
    if selection is None:
        requested = list(TASKS)
    else:
        requested = json.loads(selection)
        if not isinstance(requested, list) or not requested or any(not isinstance(n, str) or n not in TASKS for n in requested) or len(set(requested)) != len(requested):
            raise ValueError('Nonempty unique list of known contract classes required')
    tasks = [':core:check'] if set(requested) == set(TASKS) else [':core:' + TASKS[n] for n in requested]
    return [sys.executable, 'tools/ci-command.py', 'gradle', '--no-daemon', '-PcoreOnly=true', *tasks]
if __name__ == '__main__':
    args = command(os.environ.get('NOVA_CI_CONTRACTS'))
    print('Selected core tasks (not a full check unless :core:check): ' + ' '.join(args[5:]), flush=True)
    raise SystemExit(subprocess.call(args, cwd=Path(__file__).resolve().parents[1]))
