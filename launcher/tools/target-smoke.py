#!/usr/bin/env python3
"""Real native DEBUG UI/IPC target isolation + restart, not actual game/release acceptance."""
import argparse,json,os,subprocess
from pathlib import Path

def run(binary,data):
    binary=binary.resolve(strict=True);data=data.resolve()
    if data.exists():raise ValueError('Use a new disposable data directory')
    data.mkdir(parents=True)
    legacy=data/'settings.json';legacy.write_bytes(b'legacy settings must not be read by target 26.3')
    sentinel=data/'instances/default/saves/keep.txt';sentinel.parent.mkdir(parents=True);sentinel.write_bytes(b'26.2 world retained')
    target=data/'targets/26.3'
    for phase in ['target-26.3-fresh','target-26.3-restore']:
        env={**os.environ,'NOVA_NATIVE_SMOKE_DIR':str(data),'NOVA_NATIVE_SMOKE_PHASE':phase}
        result=subprocess.run([str(binary),'--minecraft-target=26.3','--offline'],env=env,capture_output=True,text=True,errors='replace',timeout=90)
        if result.returncode:
            marker=target/f'target-smoke-{phase}.json'
            detail=(result.stdout+result.stderr)[-10000:]
            if marker.exists():detail+='\n'+marker.read_text()
            raise RuntimeError(f'{phase} exited {result.returncode}: '+detail)
        value=json.loads((target/f'target-smoke-{phase}.json').read_text())
        status=value['status']
        if value.get('blocked_packs')!=4 or value.get('offline_launch_rejected') is not True or status['minecraft']!='26.3' or status['fabric_loader']!='0.20.1' or status['modpacks_supported'] is not False or Path(status['data_path']).resolve()!=target.resolve() or status['account']!={'name':'Nova_26_3','microsoft':False}:raise ValueError('Native target evidence differs from expected scope')
        if json.loads((target/'settings.json').read_text())['memory_mb']!=6144:raise ValueError('26.3 settings not persisted')
        if legacy.read_bytes()!=b'legacy settings must not be read by target 26.3' or sentinel.read_bytes()!=b'26.2 world retained':raise ValueError('26.2 state changed')
        if (data/'installed.json').exists() or (target/'installed.json').exists():raise ValueError('No fixture client should be installed')
        print('PASS real native 26.3 UI/IPC workspace isolation, local profile/settings restart, pack guards and no-installed-game refusal: '+phase,flush=True)
if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--binary',type=Path,required=True);p.add_argument('--data',type=Path,required=True);a=p.parse_args();run(a.binary,a.data)
