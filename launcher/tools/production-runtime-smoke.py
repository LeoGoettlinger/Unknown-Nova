#!/usr/bin/env python3
"""Hosted Linux installed RELEASE UI/profile/settings restart, not game/provider acceptance.

Run the exact published DEB, with no source/binary/UI instrumentation or sandbox bypass.
X11 input and OCR of the real window drive the retained frontend. An isolated network
namespace drops privileges before the desktop/app; only CI-owned local profiles are used.
"""
import argparse
import base64
import hashlib
import csv
import io
import json
import os
from pathlib import Path
import signal
import subprocess
import sys
import time
import traceback

ROOT = Path(__file__).resolve().parents[2]
import importlib.util
SPEC = importlib.util.spec_from_file_location('runtime_install', Path(__file__).with_name('production-install-smoke.py'))
INSTALL = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(INSTALL)
PAYLOAD = INSTALL.PAYLOAD
BRANCH = 'refs/heads/arena/3456389a-unknown-nova'
SOURCE = '958aab16451d765a2c54c84146ce5c2d627241dd'
RELEASE = 506745459
ASSET = 985104438
PACKAGE_NAME = 'unknown-nova-launcher-0.3.0-beta.1-linux-x86_64.deb'
PACKAGE_SHA = '393804df12d47c4885d26b43b986054db5ec03d573332aabd0524fc053668966'
VERSION = '0.3.0-beta.1'
BINARY = Path('/usr/bin/unknown-nova-launcher')
TARGETS = {'26.2': {'name': 'NovaPilotA', 'initial': 4096, 'saved': 4352},
           '26.3': {'name': 'NovaPilotB', 'initial': 5120, 'saved': 5376}}


def require(ok, message):
    if not ok: raise ValueError(message)


def command(args, timeout=60, check=True):
    result = subprocess.run([str(a) for a in args], stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=timeout)
    require(len(result.stdout) <= 8*1024**2 and len(result.stderr) <= 8*1024**2, 'Command output exceeded bound')
    if check and result.returncode:
        raise ValueError('Command failed: '+str(args[0])+' stdout: '+result.stdout.decode(errors='replace')[-3000:]+' stderr: '+result.stderr.decode(errors='replace')[-2000:])
    return result


def no_links(path):
    for part in (path, *path.parents):
        require(not part.is_symlink(), 'Refuse symlinked runtime path')
    return path


def hosted():
    require(os.environ.get('GITHUB_ACTIONS') == 'true' and os.environ.get('RUNNER_ENVIRONMENT') == 'github-hosted'
            and os.environ.get('GITHUB_REF') == BRANCH and sys.platform == 'linux' and os.getuid() != 0,
            'Only the fixed branch on a nonroot GitHub-hosted Linux runner')


def record():
    evidence = json.loads((ROOT/'migration/LAUNCHER-PRODUCTION-INSTALL.json').read_text())['attempt11']
    require(evidence['source'] == SOURCE and evidence['run'] == 53169855877 and evidence['conclusion'] == 'success', 'Wrong installed-build evidence')
    package = next(p for p in evidence['payload_proofs']['linux-x86_64']['packages'] if p['format'] == 'deb')
    require(package['file'] == PACKAGE_NAME and package['sha256'] == PACKAGE_SHA, 'Wrong reviewed DEB')
    return package


def release_metadata():
    data = json.loads(command(['gh', 'api', f'repos/LeoGoettlinger/Unknown-Nova/releases/{RELEASE}']).stdout)
    require(data['id'] == RELEASE and data['tag_name'] == 'launcher-v'+VERSION and data['target_commitish'] == SOURCE
            and data['draft'] is False and data['prerelease'] is True, 'Published source/channel differs')
    assets = [a for a in data['assets'] if a['id'] == ASSET]
    require(len(assets) == 1 and assets[0]['name'] == PACKAGE_NAME and assets[0]['digest'] == 'sha256:'+PACKAGE_SHA
            and assets[0]['size'] == record()['size'], 'Published DEB identity/size/digest differs')


def target_root(data, target):
    require(target in TARGETS, 'Unknown runtime target')
    return data if target == '26.2' else data/'targets/26.3'


def initial_settings(target):
    return {'memory_mb': TARGETS[target]['initial'], 'java_path': '', 'auto_update': False, 'offline_mode': True}


def create_data(data):
    no_links(data)
    require(not data.exists(), 'Refuse existing launcher user data')
    for target in TARGETS:
        root = target_root(data, target); root.mkdir(parents=True, exist_ok=True)
        for name, value in [('settings.json', initial_settings(target)),
                            ('profile-selection.json', {'schema': 1, 'profile': {'kind': 'none'}})]:
            with (root/name).open('x') as stream: stream.write(json.dumps(value, indent=2)+'\n')
        sentinel = root/'instances/default/saves/foreign-world/sentinel.txt'
        sentinel.parent.mkdir(parents=True)
        with sentinel.open('xb') as stream: stream.write(('preserve CI world '+target).encode())


def verify_data(data, completed, active=None):
    """Reject changed world/foreign files; only explicit UI writes/empty operation locks allowed."""
    no_links(data); allowed = set()
    for target, spec in TARGETS.items():
        root = target_root(data, target)
        expected_settings = initial_settings(target)
        selected = target in completed or target == active
        if target in completed: expected_settings['memory_mb'] = spec['saved']
        actual = json.loads((root/'settings.json').read_text())
        if target == active:
            require(actual in [initial_settings(target), dict(initial_settings(target), memory_mb=spec['saved'])], 'Unexpected active settings write')
        else:
            require(actual == expected_settings, 'Settings lost or crossed target boundary')
        profile = json.loads((root/'profile-selection.json').read_text())
        allowed_profiles = [{'schema': 1, 'profile': {'kind': 'offline', 'name': spec['name']}}] if selected else [{'schema': 1, 'profile': {'kind': 'none'}}]
        if target == active: allowed_profiles.append({'schema': 1, 'profile': {'kind': 'none'}})
        require(profile in allowed_profiles, 'Profile lost or crossed target boundary')
        sentinel = root/'instances/default/saves/foreign-world/sentinel.txt'
        require(sentinel.read_bytes() == ('preserve CI world '+target).encode(), 'Existing world bytes changed')
        for name in ['settings.json', 'profile-selection.json', 'instances/default/saves/foreign-world/sentinel.txt']:
            path = root/name; no_links(path); allowed.add(path.relative_to(data).as_posix())
        lock = root/'operation.lock'
        if lock.exists():
            no_links(lock); require(lock.is_file() and lock.stat().st_size == 0, 'Unexpected operation lock contents')
            allowed.add(lock.relative_to(data).as_posix())
    actual = set()
    for path in data.rglob('*'):
        require(not path.is_symlink(), 'Runtime created redirected user data')
        if not path.is_dir():
            require(path.is_file(), 'Special user data entry')
            actual.add(path.relative_to(data).as_posix())
    require(actual == allowed, 'Runtime created unexpected user-data files: '+str(sorted(actual-allowed)))


def clean_data(data, completed):
    # Failure/unknown files are preserved, never recursively erased.
    verify_data(data, completed)
    for path in sorted(data.rglob('*'), key=lambda p: len(p.parts), reverse=True):
        if path.is_file(): path.unlink()
        else: path.rmdir()
    data.rmdir()


def network_guard(host_namespace):
    require(os.getuid() != 0 and os.readlink('/proc/self/ns/net') != host_namespace, 'UI must run unprivileged in a distinct network namespace')
    links = json.loads(command(['ip', '-json', 'link', 'show']).stdout)
    require([p['ifname'] for p in links] == ['lo'], 'External network interface in UI session')
    routes = json.loads(command(['ip', '-json', 'route', 'show']).stdout)
    require(routes == [], 'External route in UI session')


def app_environment(work):
    # No GH token, caller debug/smoke hooks, LD overrides or WebKit sandbox switches.
    env = {key: os.environ[key] for key in ['HOME', 'USER', 'LOGNAME', 'PATH', 'DISPLAY', 'XAUTHORITY', 'DBUS_SESSION_BUS_ADDRESS', 'XDG_RUNTIME_DIR'] if key in os.environ}
    env.update({'LANG': 'en_US.UTF-8', 'LC_ALL': 'en_US.UTF-8', 'GDK_BACKEND': 'x11', 'LIBGL_ALWAYS_SOFTWARE': '1',
                'WEBKIT_DISABLE_DMABUF_RENDERER': '1', 'XDG_CONFIG_HOME': str(work/'config'), 'XDG_CACHE_HOME': str(work/'cache')})
    # Preserve the standard hosted data-dir choice used by dirs::data_local_dir.
    if 'XDG_DATA_HOME' in os.environ: env['XDG_DATA_HOME'] = os.environ['XDG_DATA_HOME']
    return env


def words(tsv, width, height):
    result = []
    for row in csv.DictReader(io.StringIO(tsv), delimiter='\t'):
        text = row.get('text', '').strip()
        if not text or float(row['conf']) < 35: continue
        x,y,w,h = [int(row[key]) for key in ['left','top','width','height']]
        require(0 <= x < x+w <= width*2 and 0 <= y < y+h <= height*2, 'OCR coordinates outside captured window')
        result.append({'text': text, 'x': (x+w/2)/2, 'y': (y+h/2)/2, 'row': (row['block_num'],row['par_num'],row['line_num'])})
    return result


def find_phrase(rows, phrase, unique=True):
    expected = phrase.casefold().split()
    found = []
    for start in range(len(rows)-len(expected)+1):
        group = rows[start:start+len(expected)]
        if [r['text'].casefold().strip('.,:!') for r in group] == expected and len({r['row'] for r in group}) == 1:
            point = (sum(r['x'] for r in group)/len(group), sum(r['y'] for r in group)/len(group))
            # Two raster-only OCR passes may locate the same visible glyphs.
            # Spatially separate labels remain ambiguous and must still fail.
            inverted = group[0]['row'][0] if len(group[0]['row']) == 4 else 'original'
            if not any(inverted != other_pass and abs(point[0]-old[0]) <= 5 and abs(point[1]-old[1]) <= 5 for old,other_pass in found):
                found.append((point,inverted))
    require(not unique or len(found) <= 1, 'Ambiguous OCR action label: '+phrase)
    return found[0][0] if found else None


class Desktop:
    def __init__(self, process, directory, contrast=False):
        self.process = process; self.directory = directory; self.window = None; self.images = []; self.contrast = contrast

    def alive(self):
        require(self.process.poll() is None, 'Installed production launcher exited before checkpoint: '+str(self.process.returncode))

    def attach(self):
        deadline = time.monotonic()+60
        while time.monotonic() < deadline:
            self.alive()
            result = command(['xdotool','search','--onlyvisible','--pid',self.process.pid,'--name','^Unknown Nova Launcher$'], check=False)
            ids = result.stdout.decode().split()
            if ids:
                require(len(ids) == 1 and ids[0].isdigit(), 'Ambiguous production process window')
                self.window = ids[0]
                require(command(['xdotool','getwindowpid',self.window]).stdout.decode().strip() == str(self.process.pid), 'Foreign UI process')
                geometry = command(['xdotool','getwindowgeometry','--shell',self.window]).stdout.decode()
                values = dict(line.split('=',1) for line in geometry.splitlines() if '=' in line)
                require((values['WIDTH'],values['HEIGHT']) == ('1000','670'), 'Unexpected retained production window geometry')
                command(['xdotool','windowactivate','--sync',self.window])
                return
            time.sleep(1)
        raise ValueError('Installed production window not shown within deadline')

    def capture(self, label):
        self.alive()
        path = self.directory/(label+'.png'); scaled = self.directory/'ocr.png'
        command(['import','-window',self.window,'-depth','8',path])
        require(command(['identify','-format','%w %h',path]).stdout == b'1000 670', 'Wrong screenshot dimensions')
        command(['convert',path,'-resize','200%',scaled])
        output = command(['tesseract',scaled,'stdout','--psm','11','tsv'], timeout=30).stdout.decode()
        rows = words(output,1000,670)
        if self.contrast:
            # Tesseract sparse-text misses white glyphs over donor purple buttons.
            # Reprocess the exact same raster, never replace labels or lower confidence.
            inverted = self.directory/'ocr-inverted.png'
            command(['convert',path,'-colorspace','Gray','-threshold','60%','-negate','-resize','200%',inverted])
            output = command(['tesseract',inverted,'stdout','--psm','11','tsv'],timeout=30).stdout.decode()
            secondary = words(output,1000,670)
            for row in secondary: row['row'] = ('inverted',*row['row'])
            rows.extend(secondary)
            # Retained 1000x670 layout: disabled action at the lower-left. Normalize
            # only this bounded raster region, so its 0.6-opacity glyphs survive.
            cropped = self.directory/'ocr-launch-crop.png'
            command(['convert',path,'-crop','270x70+50+545','+repage','-colorspace','Gray','-normalize','-threshold','60%','-negate','-resize','200%',cropped])
            output = command(['tesseract',cropped,'stdout','--psm','6','tsv'],timeout=30).stdout.decode()
            secondary = words(output,270,70)
            for row in secondary:
                row['x'] += 50; row['y'] += 545; row['row'] = ('launch-crop',*row['row'])
            rows.extend(secondary)
        (self.directory/(label+'.words.json')).write_text(json.dumps(rows))
        (self.directory/(label+'.txt')).write_text(' '.join(r['text'] for r in rows)+'\n')
        return rows

    def wait(self, labels, label, seconds=50):
        deadline = time.monotonic()+seconds; rows = []
        while time.monotonic() < deadline:
            rows = self.capture(label)
            if all(find_phrase(rows, text, unique=False) for text in labels):
                self.images.append({'checkpoint': label, 'labels': labels, 'file': label+'.png',
                                    'sha256': PAYLOAD.digest_file(self.directory/(label+'.png')),
                                    **({'ocr_modes':['original','grayscale-threshold60-inverted','lower-left-normalized-threshold60-crop']} if self.contrast else {})})
                return rows
            time.sleep(1)
        raise ValueError('UI checkpoint '+label+' missing '+str(labels)+'; actual OCR: '+' '.join(r['text'] for r in rows)[:1600])

    def click(self, point):
        self.alive(); x,y = point
        require(0 <= x < 1000 and 0 <= y < 670, 'UI input outside owned window')
        command(['xdotool','mousemove','--sync','--window',self.window,int(x),int(y),'click','1'])

    def click_label(self, rows, phrase):
        point = find_phrase(rows, phrase); require(point is not None, 'No unique UI action label: '+phrase); self.click(point)

    def close(self):
        # Actual retained ButtonClose center: source padding32 +48px button.
        self.click((944,56))
        try: result = self.process.wait(timeout=20)
        except subprocess.TimeoutExpired: raise ValueError('Normal production GUI close did not exit')
        require(result == 0, 'Production launcher normal close failed: '+str(result))


def wait_file(predicate, message):
    deadline = time.monotonic()+20
    while time.monotonic() < deadline:
        if predicate(): return
        time.sleep(.2)
    raise ValueError(message)


def edit_memory(ui, target):
    spec = TARGETS[target]
    # Account's retained gear is just before the final close button.
    ui.click((877,57))
    ui.wait(['Settings','General'], 'settings-open')
    rows = []
    for index in range(4):
        rows = ui.capture('settings-memory')
        point = find_phrase(rows,str(spec['initial']))
        if point: break
        ui.click((550,415)); command(['xdotool','click','5']); time.sleep(.3)
    require(point is not None, 'Original RAM field not rendered in retained settings UI')
    ui.click(point)
    command(['xdotool','key','--clearmodifiers','ctrl+a'])
    command(['xdotool','type','--clearmodifiers',str(spec['saved'])])
    command(['xdotool','key','Return'])
    ui.wait([str(spec['saved'])], 'memory-edited')
    # Fixed modal width500/max-height570: use header's close at upper-right.
    ui.click((713,88))


def verify_empty_rows(rows):
    text = ' '.join(row['text'] for row in rows).casefold()
    require(find_phrase(rows,'No client available') and find_phrase(rows,'Try again'), 'Missing completed empty state or retry action')
    require('offline play requires' in text, 'Missing offline installation explanation')
    require(not any(word in text for word in ['loading', 'undefined', 'welcome to unknown nova']), 'Empty state still loading or a launch dialog opened')


def check_empty_state(ui):
    labels = ['No client available','Try again','Launch Unknown Nova']
    rows = ui.wait(labels,'empty-visible'); verify_empty_rows(rows)
    ui.click_label(rows,'Try again'); time.sleep(.4)
    rows = ui.wait(labels,'empty-after-retry'); verify_empty_rows(rows)
    ui.click_label(rows,'Launch Unknown Nova'); time.sleep(.4)
    rows = ui.wait(labels,'empty-after-blocked-launch'); verify_empty_rows(rows)


def launch_phase(work, data, target, restart, completed, *, package_record=None, empty_checks=False):
    expected = record() if package_record is None else package_record
    spec = TARGETS[target]; root = target_root(data,target)
    directory = work/(target+('-restart' if restart else '-create')); directory.mkdir()
    binary = INSTALL.installed_binary(BINARY,expected,'linux-x86_64')
    print('::notice::NOVA_PRODUCTION_RUNTIME_PHASE='+target+('/restart' if restart else '/create'),flush=True)
    with (directory/'launcher.log').open('wb') as log:
        process = subprocess.Popen([str(BINARY),'--offline','--minecraft-target='+target], env=app_environment(work), stdout=log, stderr=subprocess.STDOUT, start_new_session=True)
        try:
            require(Path(f'/proc/{process.pid}/exe').resolve() == BINARY.resolve(), 'Wrong production executable process')
            ui = Desktop(process,directory,contrast=empty_checks); ui.attach()
            if not restart:
                rows = ui.wait(['Log in','Offline login'], 'login-visible')
                # Retained input sits immediately above the OCR-identified offline
                # button (54px input, 15px gap, 59px button). Placeholder is dark.
                x,y = find_phrase(rows,'Offline login')
                ui.click((x,y-72))
                command(['xdotool','type','--clearmodifiers',spec['name']])
                rows = ui.wait([spec['name'],'Offline login'], 'profile-entered')
                ui.click_label(rows,'Offline login')
                wait_file(lambda: json.loads((root/'profile-selection.json').read_text()) == {'schema':1,'profile':{'kind':'offline','name':spec['name']}}, 'Offline UI profile was not saved by production IPC')
            ui.wait([spec['name'],'Welcome back'], 'main-visible')
            if empty_checks: check_empty_state(ui)
            if not restart:
                edit_memory(ui,target)
                wait_file(lambda: json.loads((root/'settings.json').read_text())['memory_mb'] == spec['saved'], 'UI RAM change was not saved by production IPC')
            else:
                ui.click((877,57)); ui.wait(['Settings','General'], 'settings-open')
                rows = []
                for _ in range(4):
                    rows = ui.capture('restored-memory')
                    if find_phrase(rows,str(spec['saved'])): break
                    ui.click((550,415)); command(['xdotool','click','5']); time.sleep(.3)
                require(find_phrase(rows,str(spec['saved'])) is not None, 'Production restart did not render persisted RAM')
                ui.images.append({'checkpoint':'restored-memory','labels':[str(spec['saved'])], 'file':'restored-memory.png','sha256':PAYLOAD.digest_file(directory/'restored-memory.png')})
                ui.click((713,88))
            ui.wait([spec['name'],'Welcome back'], 'before-close')
            ui.close()
            verify_data(data,completed|{target})
            INSTALL.installed_binary(BINARY,expected,'linux-x86_64')
            return {'target':target,'phase':'restart' if restart else 'create','pid':process.pid,'exit_code':0,
                    'installed_binary':binary,'offline_profile':spec['name'],'memory_mb':spec['saved'],
                    'production_gui_input':True,'native_profile_settings_persisted':True,'world_fixtures_preserved':True,
                    'screenshots':ui.images, **({'empty_state_retry_blocked_launch_verified':True} if empty_checks else {})}
        finally:
            if process.poll() is None:
                os.killpg(process.pid,signal.SIGTERM)
                try: process.wait(timeout=10)
                except subprocess.TimeoutExpired: os.killpg(process.pid,signal.SIGKILL); process.wait(timeout=10)


def inside(work, *, package_record=None, empty_checks=False):
    hosted(); no_links(work)
    state = json.loads((work/'STATE.json').read_text())
    require(state['workflow_source'] == os.environ['GITHUB_SHA'] and state['uid'] == os.getuid(), 'Runtime session ownership/source mismatch')
    network_guard(state['host_network_namespace'])
    data = Path(state['data']); require(data == Path.home()/'.local/share/UnknownNovaLauncher', 'Nonstandard runtime data root')
    verify_data(data,set())
    completed = set(); phases = []
    manager = subprocess.Popen(['openbox','--sm-disable'], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        time.sleep(1); require(manager.poll() is None, 'CI window manager failed')
        for target in TARGETS:
            phases.append(launch_phase(work,data,target,False,completed,package_record=package_record,empty_checks=empty_checks)); completed.add(target)
            phases.append(launch_phase(work,data,target,True,completed,package_record=package_record,empty_checks=empty_checks))
        require(len({p['pid'] for p in phases}) == 4, 'Restart reused a production launcher process')
        verify_data(data,completed)
        (work/'UI-RUNTIME.json').write_text(json.dumps({'network_namespace_isolated':True,'unprivileged_uid':os.getuid(),'phases':phases},indent=2)+'\n')
    finally:
        manager.terminate(); manager.wait(timeout=10)


def run(package, work):
    hosted(); require(command(['git','rev-parse','HEAD']).stdout.decode().strip() == os.environ['GITHUB_SHA'], 'Checkout differs from workflow source')
    temp = no_links(Path(os.environ['RUNNER_TEMP']).resolve())
    work = INSTALL.new_child(work,temp); require(not work.exists(), 'Existing runtime work directory')
    release_metadata(); INSTALL.package_digest(package,record())
    files = INSTALL.deb_preflight(package,VERSION)
    data = INSTALL.user_directory('linux-x86_64')
    require(not os.environ.get('XDG_DATA_HOME'), 'Require default hosted Linux data directory for this fixture')
    work.mkdir(); create_data(data)
    state = {'uid':os.getuid(),'workflow_source':os.environ['GITHUB_SHA'],'data':str(data),'host_network_namespace':os.readlink('/proc/self/ns/net')}
    (work/'STATE.json').write_text(json.dumps(state)+'\n')
    attempted = False
    try:
        attempted = True
        command(['sudo','-n','apt-get','install','--yes','--no-install-recommends','--no-remove',package.resolve()], timeout=300)
        require(command(['dpkg-query','-W','-f=${Status}\n${Version}\n${Architecture}\n',INSTALL.PACKAGE]).stdout.decode().splitlines() == ['install ok installed',VERSION,'amd64'], 'Installed production package status differs')
        actual = INSTALL.installed_binary(BINARY,record(),'linux-x86_64')
        require(PAYLOAD.digest_file(Path('/')/INSTALL.GST_PATH) == INSTALL.GST_SHA256, 'Installed private asset plugin differs')
        command(['sudo','-n','unshare','--net','--','bash',ROOT/'launcher/tools/offline-production-runtime.sh',str(os.getuid()),str(os.getgid()),Path.home(),sys.executable,ROOT,work,os.environ['GITHUB_SHA']],timeout=900)
    except Exception:
        diagnostics(work)
        raise
    finally:
        if attempted: command(['sudo','-n','dpkg','--remove',INSTALL.PACKAGE],timeout=300)
    require(not any(p.exists() or p.is_symlink() for p in files), 'Production removal left installed files')
    verify_data(data,set(TARGETS)); INSTALL.package_digest(package,record())
    ui = json.loads((work/'UI-RUNTIME.json').read_text())
    require(ui['network_namespace_isolated'] is True and len(ui['phases']) == 4, 'Incomplete installed UI runtime proof')
    result = {'schema':1,'scope':'hosted-linux-installed-published-production-ui-offline-profile-settings-restart',
              'workflow_source':os.environ['GITHUB_SHA'],'source_commit':SOURCE,'release':RELEASE,'asset':ASSET,
              'package_sha256':PACKAGE_SHA,'installed_binary':actual,**ui,'installed_and_removed':True,
              'launcher_executed':True,'game_executed':False,'real_microsoft_account_accepted':False,
              'hardware_accepted':False,'signing_accepted':False,'stable_accepted':False}
    (work/'PRODUCTION-RUNTIME.json').write_text(json.dumps(result,sort_keys=True,separators=(',',':'))+'\n')
    clean_data(data,set(TARGETS))
    summary = {key:value for key,value in result.items() if key != 'phases'}
    summary['phases'] = [{key:value for key,value in p.items() if key not in ('screenshots','installed_binary')} for p in ui['phases']]
    summary['full_report_sha256'] = PAYLOAD.digest_file(work/'PRODUCTION-RUNTIME.json')
    emit_proof(work/'PRODUCTION-RUNTIME.json')
    print('::notice::NOVA_PRODUCTION_RUNTIME='+json.dumps(summary,separators=(',',':')),flush=True)
    return result


def emit_proof(report):
    raw = report.read_bytes(); encoded = base64.b64encode(raw).decode('ascii')
    chunks = [encoded[i:i+1800] for i in range(0,len(encoded),1800)]
    require(0 < len(chunks) <= 8, 'Runtime proof exceeds bounded annotation budget')
    digest = hashlib.sha256(raw).hexdigest()
    for index,chunk in enumerate(chunks,1):
        print('::notice::NOVA_PRODUCTION_RUNTIME_CHUNK='+json.dumps({'index':index,'total':len(chunks),'sha256':digest,'base64':chunk},separators=(',',':')),flush=True)


def diagnostics(work, image=False):
    # CI-owned screen text/process logs only; never dump env or user/provider stores.
    for path in (sorted(work.glob('*/*.txt'))+sorted(work.glob('*/launcher.log')))[-(2 if image else 6):]:
        require(not path.is_symlink() and path.is_file(), 'Redirected diagnostic')
        text = path.read_text(errors='replace')[-1600:]
        safe = (path.parent.name+'/'+path.name+': '+text).replace('%','%25').replace('\r','%0D').replace('\n','%0A')
        print('::notice::NOVA_PRODUCTION_RUNTIME_DIAGNOSTIC='+safe,flush=True)
    if image:
        shots = sorted(work.glob('*/empty-visible.png'))
        if shots:
            source = shots[-1]; require(not source.is_symlink() and source.is_file(), 'Redirected diagnostic image')
            target = source.parent/'failure-controls.png'
            command(['convert',source,'-crop','270x140+50+490','+repage','-resize','75%','-strip','-define','png:color-type=2',target])
            raw = target.read_bytes()
            require(len(raw) <= 6000, 'Diagnostic control crop exceeds bound')
            encoded = base64.b64encode(raw).decode('ascii'); chunks = [encoded[i:i+2000] for i in range(0,len(encoded),2000)]
            require(len(chunks) <= 4, 'Diagnostic image exceeds annotation budget')
            for index,chunk in enumerate(chunks,1):
                print('::notice::NOVA_CANDIDATE_CONTROL_CROP='+json.dumps({'file':target.name,'index':index,'total':len(chunks),'sha256':hashlib.sha256(raw).hexdigest(),'base64':chunk},separators=(',',':')),flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--package',type=Path);parser.add_argument('--work',type=Path,required=True);parser.add_argument('--inside',action='store_true')
    args = parser.parse_args()
    if args.inside: inside(args.work)
    else:
        require(args.package is not None,'Require explicit reviewed DEB');run(args.package,args.work)


if __name__ == '__main__':
    try: main()
    except Exception:
        text=traceback.format_exc()[-3000:].replace('%','%25').replace('\r','%0D').replace('\n','%0A')
        print('::error::Production runtime failed: '+text,flush=True)
        raise
