#!/usr/bin/env python3
"""Preserve production build failures; retry only Tauri's private macOS DMG EBUSY."""
from collections import deque
import os
from pathlib import Path
import plistlib
import re
import subprocess
import sys
import time

LAUNCHER = Path(__file__).resolve().parents[1]


def run_once(args):
    lines = deque(maxlen=150)
    with subprocess.Popen(args, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                          text=True, errors='replace', bufsize=1) as process:
        for line in process.stdout:
            print(line, end='', flush=True)
            lines.append(re.sub(r'\x1b\[[0-?]*[ -/]*[@-~]', '', line)[-3000:])
        return process.wait(), ''.join(lines)[-24000:]


def bundle_retry(args, text):
    """Only a locked production Tauri DMG build may retry, never compilation."""
    if sys.platform != 'darwin' or os.environ.get('GITHUB_ACTIONS') != 'true':
        return None
    if not all(marker in text for marker in ('bundle_dmg.sh', "hdiutil: couldn't eject", 'Resource busy')):
        return None
    if len(args) < 4 or not args[1].endswith('/tauri.js') or args[2] != 'build':
        return None
    if args[-2:] != ['--', '--locked'] or '--no-sign' not in args or '--ci' not in args:
        return None
    if '--bundles' not in args or args[args.index('--bundles')+1] != 'dmg' or '--debug' in args:
        return None
    # `tauri bundle` reuses the just-compiled release executable. Do not retry a
    # compiler or rerun dependency resolution without --locked.
    return [*args[:2], 'bundle', *args[3:-2]]


def release_dir(args):
    if '--target' in args:
        target = args[args.index('--target')+1]
        if target not in ('aarch64-apple-darwin', 'x86_64-apple-darwin'):
            raise ValueError('Unsupported macOS packaging target')
        return LAUNCHER/'target'/target/'release'
    return LAUNCHER/'target/release'


def detach_private_tauri_images(args):
    """Never eject arbitrary/system disks or volumes selected only by a name."""
    parent = (release_dir(args)/'bundle/macos').resolve()
    result = subprocess.run(['hdiutil', 'info', '-plist'], check=True, capture_output=True, timeout=30)
    data = plistlib.loads(result.stdout)
    if not isinstance(data, dict) or not isinstance(data.get('images'), list):
        raise ValueError('Invalid hdiutil disk inventory')
    for image in data['images']:
        path = Path(image.get('image-path', ''))
        if path.is_symlink() or not path.is_file():
            continue
        if path.resolve().parent != parent or not re.fullmatch(r'rw\.[0-9]+\.Unknown Nova Launcher_.+\.dmg', path.name):
            continue
        devices = [entity.get('dev-entry', '') for entity in image.get('system-entities', [])]
        disks = [device for device in devices if re.fullmatch(r'/dev/disk[0-9]+', device)]
        if len(disks) != 1:
            raise ValueError('Cannot identify the private Tauri temporary image device')
        print('::warning::Detaching only private failed Tauri packaging image: '+str(path), flush=True)
        subprocess.run(['hdiutil', 'detach', '-force', disks[0]], check=True, timeout=120)


def annotation(level, text):
    for i in range(0, len(text), 3000):
        print('::'+level+'::'+text[i:i+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'), flush=True)


def run(args):
    code, tail = run_once(args)
    retry = bundle_retry(args, tail) if code else None
    if retry is not None:
        for attempt in range(2):
            annotation('warning', 'Tauri temporary DMG is busy; bounded bundle-only retry '+str(attempt+1)+'/2. Compilation will not be retried.')
            detach_private_tauri_images(args)
            time.sleep(5)
            code, tail = run_once(retry)
            if not code or bundle_retry(args, tail) is None:
                break
    if code:
        annotation('error', tail)
    return code


if __name__ == '__main__':
    if len(sys.argv) < 2:
        raise SystemExit('Command required')
    try:
        raise SystemExit(run(sys.argv[1:]))
    except Exception as error:
        annotation('error', 'Production packaging cleanup/build failed: '+str(error))
        raise SystemExit(1)
