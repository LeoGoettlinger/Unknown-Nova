#!/usr/bin/env python3
"""Reproducible declaration inventory of the pinned trees, NOT a parity certificate.
Nested modes/settings are retained in their source files, not counted as modules.
Name matches only propose consolidation; they never assert feature equivalence.
"""
import hashlib
import json
from pathlib import Path
import re
import zipfile
ROOT=Path(__file__).resolve().parents[2]
OUT=ROOT/'provenance/source-module-catalogue.json'
ALIASES={'progressbar':'progress-timers','namehider':'hud-privacy','hotbar':'inventory-summary',
         'amethyst':'amethyst-scanner','lightdebug':'world-info','sounddetector':'sound-detector',
         'timechanger':'time-changer','esp':'player-esp','entityesp':'player-esp','autototem':'auto-totem',
         'autoeat':'auto-eat','autotool':'auto-tool','autorespawn':'auto-respawn','sprint':'sprint',
         'zoom':'zoom','fullbright':'fullbright','freecam':'freecam','fly':'fly','flight':'fly',
         'aimbot':'aim-assist','aimassist':'aim-assist','trigger':'triggerbot'}
def normalized(name):return re.sub('[^a-z0-9]','',name.lower())
def build():
    ids=json.loads((ROOT/'provenance/module-worklist.json').read_text())['implemented_canonical_ids']
    canonical={normalized(i):i for i in ids}
    rows=[]
    def add(donor,name,category,path,content,archive=None):
        proposed=ALIASES.get(normalized(name),canonical.get(normalized(name)))
        if proposed not in ids:proposed=None
        row=dict(donor=donor,name=name,category=category,source=path,sha256=hashlib.sha256(content).hexdigest(),
                 proposed_nova_id=proposed,status='existing-id-feature-audit-required' if proposed else 'unported-or-unmapped',all_features_migrated=False)
        if archive:row['archive']=archive
        rows.append(row)
    meteor=ROOT/'upstream/meteor-client-master/src/main/java/meteordevelopment/meteorclient/systems/modules'
    liquid=ROOT/'upstream/LiquidBounce-7be2a92c2c79b4ce33b9d1dc87e9049940bdf335/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules'
    for path in sorted(meteor.rglob('*.java')):
        content=path.read_bytes();text=content.decode()
        for match in re.finditer(r'super\s*\(\s*Categories\.([A-Za-z]+)\s*,\s*"([^"\n]+)"',text):
            add('meteor',match[2],match[1],str(path.relative_to(ROOT)),content)
    for path in sorted(liquid.rglob('*.kt')):
        content=path.read_bytes();text=content.decode()
        # Every top-level concrete ClientModule declaration, including named arguments.
        for match in re.finditer(r'\bobject\s+\w+\s*:\s*ClientModule\(\s*(?:name\s*=\s*)?"([^"\n]+)"\s*,\s*(?:category\s*=\s*)?ModuleCategories\.([A-Z_]+)',text):
            add('liquidbounce',match[1],match[2],str(path.relative_to(ROOT)),content)
    with zipfile.ZipFile(ROOT/'donut-client-main.zip') as archive:
        path='donut-client-main/src/client/java/dev/donut/client/input/ModuleKeybinds.java'
        content=archive.read(path);text=content.decode()
        params=text.split('public static void initialize(',1)[1].split(') {',1)[0]
        for name in re.findall(r'KeyMapping\s+(\w+)',params):
            add('donut',name,'keybind-registry',path,content,'donut-client-main.zip')
    rows.sort(key=lambda r:(r['donor'],r['name'].casefold(),r['source']))
    counts={donor:sum(r['donor']==donor for r in rows) for donor in ['donut','meteor','liquidbounce']}
    return dict(schema=1,scope='Pinned concrete module declarations plus Donut keybind registry; excludes nested modes, settings, HUD elements and infrastructure. Proposed IDs require semantic review. No feature-union completeness claim.',
                counts=counts,total=len(rows),existing_id_candidates=sum(r['proposed_nova_id'] is not None for r in rows),modules=rows)
if __name__=='__main__':
    result=build();OUT.write_text(json.dumps(result,indent=2)+'\n');print(json.dumps({k:v for k,v in result.items() if k!='modules'},indent=2))
