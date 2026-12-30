#!/usr/bin/env python3
"""Read-only offline source inventory. Never extract, build, import or execute the supplied client."""
import hashlib
import json
from pathlib import Path, PurePosixPath
import stat
import zipfile
ROOT=Path(__file__).resolve().parents[2]
MAPPED={'render/PlayerESP.java':'player-esp','render/MobESP.java':'player-esp','render/ItemESP.java':'player-esp','render/PotionHUD.java':'status-hud','render/TNTTimer.java':'tnt-timer','render/BreakProgress.java':'break-progress','movement/Sprint.java':'sprint','player/AutoTool.java':'auto-tool'}
def inventory(path):
    with zipfile.ZipFile(path) as archive:
        entries=archive.infolist()
        if len(entries)>4096 or sum(i.file_size for i in entries)>32*1024*1024:raise ValueError('Archive bounds')
        names=set()
        for info in entries:
            name=info.filename
            if name in names or len(name)>512 or '\\' in name or PurePosixPath(name).is_absolute() or '..' in PurePosixPath(name).parts or info.file_size>4*1024*1024 or stat.S_ISLNK(info.external_attr>>16):raise ValueError('Unsafe archive entry')
            names.add(name)
        licenses=sorted(n for n in names if PurePosixPath(n).name.lower().startswith(('license','copying','copyright')))
        modules=[]
        prefix='raven-bs/src/main/java/keystrokesmod/module/impl/'
        for name in sorted(names):
            if not name.startswith(prefix) or not name.endswith('.java'):continue
            relative=name[len(prefix):]
            modules.append({'path':name,'sha256':hashlib.sha256(archive.read(name)).hexdigest(),'nova_id':MAPPED.get(relative),'status':'limited independent behavior implementation; no source copied' if relative in MAPPED else 'pending; not ported'})
        return {'schema':1,'archive':path.name,'archive_sha256':hashlib.sha256(path.read_bytes()).hexdigest(),'entries':len(entries),'expanded_bytes':sum(i.file_size for i in entries),'declared_target':'Minecraft 1.8.9 / Forge / Java8 (README and build.gradle.kts)','license_files':licenses,'license_status':'No license grant established; reference only. No code/assets/dependencies/build scripts copied or run.','modules':modules,'limits':['Archive readme privacy statements are not security evidence. No upstream links or endpoints fetched.','No Raven Forge/event/mixin framework, Java scripting API, websocket/network services, shader/fonts/textures or dependencies embedded.','Mapped entries are explicitly limited original Nova implementations/comparisons, not proof of full donor parity. Raven Saturation is a color shader and is NOT represented by food saturation in Status HUD.']}
if __name__=='__main__':
    import argparse
    parser=argparse.ArgumentParser(description='Optional historical offline audit; original ZIP was removed at user request. Never downloads or extracts it.')
    parser.add_argument('archive',type=Path,help='Explicit externally supplied archive path; no automatic checkout/download')
    args=parser.parse_args()
    print(json.dumps(inventory(args.archive),indent=2,ensure_ascii=False))
