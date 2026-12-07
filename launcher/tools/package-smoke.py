#!/usr/bin/env python3
"""Install an unsigned DEBUG Windows NSIS/macOS DMG in disposable runner paths; never publish."""
import argparse
import importlib.util
import os
from pathlib import Path
import shutil
import subprocess
import sys

spec = importlib.util.spec_from_file_location('native_smoke', Path(__file__).with_name('native-smoke.py'))
native = importlib.util.module_from_spec(spec)
spec.loader.exec_module(native)


def disposable(path):
    root = Path(os.environ['RUNNER_TEMP']).resolve(strict=True)
    path = path.resolve()
    if path.parent != root or path.exists():
        raise ValueError('Only a new direct child of RUNNER_TEMP may be used for installer tests')
    return path


def command(args, *, input_text=None):
    result = subprocess.run([str(a) for a in args], capture_output=True, text=True, errors='replace', timeout=180, input=input_text)
    if result.returncode:
        raise RuntimeError(f'{Path(str(args[0])).name} command failed ({result.returncode}): {result.stdout[-6000:]}\n{result.stderr[-6000:]}')


def run(package, install, data):
    package = package.resolve(strict=True)
    install, data = disposable(install), disposable(data)
    if install == data: raise ValueError('Install and user data directories must be distinct')
    if sys.platform == 'win32':
        if any(c.isspace() for c in str(install)): raise ValueError('NSIS /D requires an unquoted path without spaces')
        uninstaller = install / 'uninstall.exe'
        temporary_uninstaller = disposable(Path(os.environ['RUNNER_TEMP'])/'nova-smoke-uninstall.exe')
        try:
            command([package, '/S', f'/D={install}'])
            native.run(install/'unknown-nova-launcher.exe', data)
        finally:
            if uninstaller.is_file():
                # _?= disables NSIS's asynchronous self-copy. Run an exact copy outside the
                # installation so Windows does not lock the installed uninstaller against deletion.
                shutil.copy2(uninstaller, temporary_uninstaller)
                try: command([temporary_uninstaller, '/S', f'_?={install}'])
                finally: temporary_uninstaller.unlink()
        if (install/'unknown-nova-launcher.exe').exists() or uninstaller.exists():
            raise ValueError('NSIS uninstaller left application executables behind')
    elif sys.platform == 'darwin':
        mount = disposable(Path(os.environ['RUNNER_TEMP'])/'nova-smoke-dmg-mount')
        mount.mkdir(); attached = False
        try:
            # The DMG embeds the retained GPL license; explicitly accept it for this CI installation.
            command(['hdiutil', 'attach', '-readonly', '-nobrowse', '-mountpoint', mount, package], input_text='Y\n'); attached = True
            apps = list(mount.glob('*.app'))
            if len(apps) != 1: raise ValueError('Expected exactly one app in DMG')
            install.mkdir()
            shutil.copytree(apps[0], install/apps[0].name, symlinks=True)
        finally:
            if attached: command(['hdiutil', 'detach', mount])
            if mount.exists(): mount.rmdir()
        try:
            apps = list(install.glob('*.app'))
            native.run(apps[0]/'Contents/MacOS/unknown-nova-launcher', data)
        finally:
            # macOS uninstall is removal of the app bundle, not its separate user data.
            shutil.rmtree(install)
    else:
        raise ValueError('This runner must be Windows or macOS')
    if (data/native.SENTINEL).read_text(encoding='utf-8') != 'retain-user-data':
        raise ValueError('Uninstall changed the test world')
    persisted = (data/'settings.json').read_text(encoding='utf-8')
    if '7168' not in persisted: raise ValueError('Uninstall changed persisted settings')
    print('PASS installed debug package: three native launches, settings, offline gates and data-preserving uninstall', flush=True)


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--package', type=Path, required=True)
    p.add_argument('--install', type=Path, required=True)
    p.add_argument('--data', type=Path, required=True)
    a = p.parse_args()
    try: run(a.package, a.install, a.data)
    except Exception as error:
        text = str(error)
        for i in range(0, len(text), 3000):
            print('::error::' + text[i:i+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
        raise SystemExit(1)
