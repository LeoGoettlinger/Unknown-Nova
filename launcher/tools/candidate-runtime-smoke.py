#!/usr/bin/env python3
"""Run same-run installed production Linux candidate, never the old published binary.

This consumer is separate from the immutable published-release test. All three producer
artifacts and the independent transport report must agree with this exact checkout/source.
"""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import sys
import traceback

SPEC = importlib.util.spec_from_file_location('candidate_runtime_shared', Path(__file__).with_name('production-runtime-smoke.py'))
RUNTIME = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(RUNTIME)
INSTALL = RUNTIME.INSTALL
DOWNLOAD = INSTALL.DOWNLOAD
ROOT = RUNTIME.ROOT
require = RUNTIME.require
command = RUNTIME.command
SCOPE = 'hosted-linux-installed-same-run-production-candidate-empty-state-offline-restart-NOT-A-RELEASE'


def candidate_input(download, transport, report):
    source = os.environ['GITHUB_SHA']; version = INSTALL.PAYLOAD.CANDIDATE.versions()
    for path in [download, transport, report]: RUNTIME.no_links(path)
    rehash = DOWNLOAD.verify(download, source, version, report)
    require(DOWNLOAD.metadata(transport) == rehash, 'Independent transport report differs from current candidate bytes/source')
    folder = download/'launcher-current-linux-x86_64-UNSIGNED-NOT-A-RELEASE'
    proof = DOWNLOAD.metadata(folder/'INSTALLER-PAYLOADS.json')
    require(proof['source_commit'] == source and proof['version'] == version, 'Candidate payload source/version differs')
    packages = [p for p in proof['packages'] if p['format'] == 'deb']
    require(len(packages) == 1, 'Require exactly one source-bound DEB')
    package = packages[0]; path = folder/package['file']
    INSTALL.package_digest(path, package)
    return {'source_commit':source, 'version':version, 'package':package,
            'download':str(download.resolve()), 'transport':str(transport.resolve()),
            'transport_sha256':INSTALL.PAYLOAD.digest_file(transport)}, path


def verified_ui(ui, expected):
    require(ui.get('network_namespace_isolated') is True and type(ui.get('unprivileged_uid')) is int and ui['unprivileged_uid'] > 0, 'Candidate UI was not isolated/unprivileged')
    phases = ui.get('phases', [])
    require([(p.get('target'),p.get('phase')) for p in phases] == [('26.2','create'),('26.2','restart'),('26.3','create'),('26.3','restart')], 'Incomplete candidate UI target/restart sequence')
    require(len({p['pid'] for p in phases}) == 4, 'Candidate restart reused a process')
    for phase in phases:
        require(phase['exit_code'] == 0 and phase['installed_binary'] == expected['payload'], 'Candidate UI exited abnormally or used a different installed binary')
        require(all(phase.get(key) is True for key in ['production_gui_input','native_profile_settings_persisted','world_fixtures_preserved','empty_state_retry_blocked_launch_verified']), 'Incomplete real candidate empty-state/profile/settings proof')
        spec = RUNTIME.TARGETS[phase['target']]
        require(phase['offline_profile'] == spec['name'] and phase['memory_mb'] == spec['saved'], 'Candidate target state crossed or not persisted')
    return phases


def inside(work):
    RUNTIME.hosted(); RUNTIME.no_links(work)
    context = DOWNLOAD.metadata(work/'CANDIDATE-CONTEXT.json')
    require(context['source_commit'] == os.environ['GITHUB_SHA'], 'Candidate context source differs')
    download = Path(context['download']); transport = Path(context['transport'])
    require(download.parent == work.parent and transport.parent.parent == work.parent, 'Candidate input must remain in owned sibling CI temporary paths')
    checked, _ = candidate_input(download, transport, work/'SESSION-REHASH.json')
    require(checked == context, 'Candidate session context changed after verification')
    RUNTIME.inside(work, package_record=checked['package'], empty_checks=True)


def run(download, transport, work):
    RUNTIME.hosted()
    require(command(['git','rev-parse','HEAD']).stdout.decode().strip() == os.environ['GITHUB_SHA'], 'Candidate checkout differs from workflow source')
    temp = RUNTIME.no_links(Path(os.environ['RUNNER_TEMP']).resolve())
    work = INSTALL.new_child(work,temp)
    require(download.resolve().parent == temp and transport.resolve().parent.parent == temp, 'Candidate inputs must be separate sibling CI temporary paths')
    data = INSTALL.user_directory('linux-x86_64')
    require(not os.environ.get('XDG_DATA_HOME'), 'Require the default hosted Linux user-data directory')
    work.mkdir()
    context, package = candidate_input(download,transport,work/'RUNTIME-REHASH.json')
    files = INSTALL.deb_preflight(package, context['version'])
    (work/'CANDIDATE-CONTEXT.json').write_text(json.dumps(context,indent=2)+'\n')
    RUNTIME.create_data(data)
    state = {'uid':os.getuid(), 'workflow_source':os.environ['GITHUB_SHA'], 'data':str(data), 'host_network_namespace':os.readlink('/proc/self/ns/net')}
    (work/'STATE.json').write_text(json.dumps(state)+'\n')
    attempted = False
    try:
        attempted = True
        command(['sudo','-n','apt-get','install','--yes','--no-install-recommends','--no-remove',package],timeout=300)
        require(command(['dpkg-query','-W','-f=${Status}\n${Version}\n${Architecture}\n',INSTALL.PACKAGE]).stdout.decode().splitlines() == ['install ok installed',context['version'],'amd64'], 'Installed candidate package version/status differs')
        actual = INSTALL.installed_binary(RUNTIME.BINARY, context['package'], 'linux-x86_64')
        require(INSTALL.PAYLOAD.digest_file(Path('/')/INSTALL.GST_PATH) == INSTALL.GST_SHA256, 'Candidate asset plugin differs from pinned Tauri plugin')
        command(['sudo','-n','unshare','--net','--','bash',ROOT/'launcher/tools/offline-production-runtime.sh',str(os.getuid()),str(os.getgid()),Path.home(),sys.executable,ROOT,work,os.environ['GITHUB_SHA'],'candidate'],timeout=900)
    except Exception:
        RUNTIME.diagnostics(work,image=True)
        raise
    finally:
        if attempted: command(['sudo','-n','dpkg','--remove',INSTALL.PACKAGE],timeout=300)
    require(not any(p.exists() or p.is_symlink() for p in files), 'Candidate removal left installed package files')
    RUNTIME.verify_data(data,set(RUNTIME.TARGETS)); INSTALL.package_digest(package,context['package'])
    ui = DOWNLOAD.metadata(work/'UI-RUNTIME.json'); phases = verified_ui(ui,context['package'])
    result = {'schema':1, 'scope':SCOPE, 'source_commit':context['source_commit'], 'version':context['version'],
              'run_id':int(os.environ['GITHUB_RUN_ID']), 'installed_binary':actual, 'package_sha256':context['package']['sha256'],
              'transport_sha256':context['transport_sha256'], **ui, 'installed_and_removed':True, 'launcher_executed':True,
              'empty_state_verified':True, 'ocr_modes':['original','grayscale-threshold60-inverted','lower-left-normalized-threshold60-crop'], 'game_executed':False, 'real_microsoft_account_accepted':False,
              'hardware_accepted':False, 'signing_accepted':False, 'stable_accepted':False, 'publish_ready':False,
              'release_mutated':False}
    report = work/'CANDIDATE-RUNTIME.json'
    report.write_text(json.dumps(result,sort_keys=True,separators=(',',':'))+'\n')
    RUNTIME.clean_data(data,set(RUNTIME.TARGETS))
    RUNTIME.emit_proof(report)
    summary = {k:v for k,v in result.items() if k != 'phases'}
    summary['phases'] = [{k:v for k,v in p.items() if k not in ['screenshots','installed_binary']} for p in phases]
    summary['full_report_sha256'] = INSTALL.PAYLOAD.digest_file(report)
    print('::notice::NOVA_CANDIDATE_RUNTIME='+json.dumps(summary,separators=(',',':')),flush=True)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--download',type=Path); parser.add_argument('--transport',type=Path)
    parser.add_argument('--work',type=Path,required=True); parser.add_argument('--inside',action='store_true')
    args = parser.parse_args()
    if args.inside: inside(args.work)
    else:
        require(args.download is not None and args.transport is not None, 'Require same-run downloaded candidates and independent transport report')
        run(args.download,args.transport,args.work)


if __name__ == '__main__':
    try: main()
    except Exception:
        message = traceback.format_exc()[-3000:].replace('%','%25').replace('\r','%0D').replace('\n','%0A')
        print('::error::Candidate production runtime failed: '+message,flush=True)
        raise
