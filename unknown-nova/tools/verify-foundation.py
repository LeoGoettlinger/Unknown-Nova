#!/usr/bin/env python3
"""Verify the built foundation's package/metadata boundary, not runtime compatibility."""
import argparse
import json
from pathlib import Path
import zipfile

ROOT=Path(__file__).resolve().parents[1]


def verify(path,target):
    if target not in ('26.2','26.3'): raise ValueError('Unsupported target')
    with zipfile.ZipFile(path) as jar:
        names=jar.namelist()
        if len(names)!=len(set(names)) or len(names)>256: raise ValueError('Duplicate/excessive entries')
        if sum(i.file_size for i in jar.infolist())>16*1024*1024: raise ValueError('Oversized foundation')
        for name in names:
            if '..' in name or '\\' in name or name.startswith('/') or 'spectre' in name.lower(): raise ValueError('Legacy or unsafe entry')
            if not (name.startswith(('dev/','META-INF/')) or name in ('LICENSE','LICENSE_donut','fabric.mod.json')): raise ValueError('Unapproved asset/package')
            if name.endswith('.class') and not name.startswith('dev/unknownnova/'): raise ValueError('Foreign class')
        metadata=json.loads(jar.read('fabric.mod.json'))
        if metadata.get('id')!='unknown-nova' or metadata.get('environment')!='client': raise ValueError('Wrong mod identity')
        if metadata.get('depends',{}).get('minecraft')!='='+target: raise ValueError('Wrong exact target')
        if metadata.get('entrypoints')!={'client':['dev.unknownnova.fabric.NovaClient']}: raise ValueError('Foreign entrypoint')
        if metadata.get('mixins') or metadata.get('jars') or metadata.get('accessWidener'): raise ValueError('Unexpected injection/embedded dependency')
        if metadata.get('custom')!={'novaFoundation':1,'novaTarget':target,'portedModules':1}: raise ValueError('Unverified port claim')
        for name in ['dev/unknownnova/fabric/NovaClient.class','dev/unknownnova/fabric/NovaScreen.class','dev/unknownnova/core/ModuleRegistry.class','LICENSE','LICENSE_donut','dev/unknownnova/core/features/timers/CountdownTimers.class','dev/unknownnova/fabric/TimerScreen.class','dev/unknownnova/fabric/TimerHud.class']:
            if name not in names: raise ValueError('Incomplete foundation')
    return metadata


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--target',choices=['26.2','26.3'],required=True);args=parser.parse_args()
    path=ROOT/'fabric/build'/args.target/'libs'/f'unknown-nova-0.2.0-port.1+mc{args.target}.jar'
    verify(path,args.target)
    print(f'PASS independent {args.target} JAR boundary; one isolated feature port; not a game/world acceptance.')
