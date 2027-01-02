#!/usr/bin/env python3
"""Migration-aware affected-path selection. Historical core/fabric contracts are no longer active."""
import json
import os
from pathlib import Path
import subprocess

KEYS = ('source', 'mod', 'ui', 'native', 'policy')


def select(paths, full=False):
    plan = dict.fromkeys(KEYS, bool(full))
    for path in paths:
        if full:
            break
        if path.startswith(('backups/', 'migration/')):
            plan['source'] = True
        elif path in ('Spectre-main.zip',) or path.startswith('unknown-nova/'):
            if not path.endswith(('.md', '.txt', '.png', '.html', '.css')) or path.startswith('unknown-nova/Spectre-26.2/'):
                plan.update(source=True, mod=True)
        elif path == 'LiquidLauncher-main.zip':
            plan.update(source=True, ui=True, native=True)
        elif path in ('LiquidBounce-main.zip', 'meteor-client-master.zip', 'donut-client-main.zip'):
            plan['source'] = True
        elif path in ('launcher/ui/package.json', 'launcher/ui/package-lock.json', 'launcher/ui/yarn.lock'):
            plan.update(source=True, ui=True, native=True)
        elif path.startswith('launcher/ui/'):
            plan.update(source=True, ui=True)
        elif path in ('launcher/tools/verify-client.py', 'launcher/tools/build-release.py', 'launcher/tools/tests/test_verify_client.py', 'launcher/tools/tests/test_release.py'):
            plan.update(source=True, mod=True, ui=True, native=True)
        elif path.startswith('launcher/'):
            if not path.endswith('.md'):
                plan.update(source=True, ui=True, native=True)
        elif path.startswith(('.github/workflows/', '.github/scripts/')):
            plan = dict.fromkeys(KEYS, True)
        elif path.endswith(('.md', '.txt', '.zip')) or path.startswith(('provenance/', 'upstream/')):
            continue  # Historical/docs-only changes are not a fresh product build.
        else:
            plan = dict.fromkeys(KEYS, True)  # Unknown executable/config path fails conservative.
    return plan


def changed_paths(event, event_name, run=subprocess.check_output):
    if event_name == 'push':
        base, head = event.get('before'), event.get('after')
    elif event_name == 'pull_request':
        base, head = event['pull_request']['base']['sha'], event['pull_request']['head']['sha']
    else:
        return None
    for sha in (base, head):
        if not isinstance(sha, str) or len(sha) != 40 or set(sha) == {'0'} or any(c not in '0123456789abcdef' for c in sha):
            return None
    if event_name == 'pull_request':
        base = run(['git', 'merge-base', base, head], text=True).strip()
        if len(base) != 40 or any(c not in '0123456789abcdef' for c in base):
            return None
    result = run(['git', 'diff', '--name-only', '-z', '--no-renames', base, head, '--'])
    return result.decode('utf-8', errors='strict').rstrip('\0').split('\0') if result else []


def main():
    try:
        event = json.loads(Path(os.environ['GITHUB_EVENT_PATH']).read_text())
        paths = None if os.environ.get('NOVA_CI_FULL') == 'true' else changed_paths(event, os.environ.get('GITHUB_EVENT_NAME', ''))
        plan = select(paths or [], full=paths is None)
    except (KeyError, TypeError, ValueError, OSError, subprocess.SubprocessError):
        plan = select([], full=True)
    print(json.dumps(plan, indent=2))
    if os.environ.get('GITHUB_OUTPUT'):
        with open(os.environ['GITHUB_OUTPUT'], 'a') as stream:
            for key, value in plan.items():
                stream.write(f'{key}={str(value).lower()}\n')
    if os.environ.get('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a') as stream:
            stream.write('## Migration CI scope\n\n```json\n'+json.dumps(plan, indent=2)+'\n```\n\nSkipped jobs are not fresh acceptance. Requested newer target ports remain pending.\n')


if __name__ == '__main__':
    main()
