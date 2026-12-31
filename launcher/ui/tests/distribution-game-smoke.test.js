// IPC doubles only, NOT native GUI/JVM/game evidence.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
const source=await readFile(new URL('../../crates/launcher/src/nova/distribution-game-smoke.js',import.meta.url),'utf8');
const exercise=new Function('window','document','phase',`return (${source})(phase)`);
function env(target,first,{allowOffline=false,extras=0,badUpdate=false,javaPath=''}={}) {
  const calls=[],reports=[];
  let installed=first?null:{manifest:{minecraft:target,sequence:8}};
  let account=first?null:{name:'Nova_World',microsoft:false};
  let settings={java_path:javaPath,auto_update:false,offline_mode:!first};
  const invoke=async(command,args)=>{
    calls.push([command,args]);
    if(command==='nova_status')return structuredClone({minecraft:target,installed,account,settings});
    if(command==='plugin:event|emit'){reports.push(args.payload);return;}
    if(command==='nova_settings'){settings=args.value;return;}
    if(command==='nova_offline_profile'){account={name:args.name,microsoft:false};return account;}
    if(command==='nova_verify_files')return {managed_files:4,additional_mods:extras};
    if(command==='nova_play')return;
    if(!first && !allowOffline)throw 'Offline-Modus aktiv';
    if(command==='nova_install'){installed={manifest:{minecraft:target,sequence:installed?installed.manifest.sequence+(badUpdate?0:1):7}};return installed;}
  };
  return {window:{__TAURI_INTERNALS__:{invoke}},document:{querySelector:()=>({dataset:{ready:'true',busy:'false'}})},calls,reports};
}
for(const target of ['26.2','26.3']) {
  test(`distribution ${target} double installs/plays/updates then persists explicit offline mode`,async()=>{
    const e=env(target,true);await exercise(e.window,e.document,'distribution-create');
    assert.equal(e.reports[0].launched,true);
    assert.equal(e.reports[0].played.manifest.sequence,7);
    assert.equal(e.reports[0].status.installed.manifest.sequence,8);
    assert.equal(e.reports[0].status.settings.offline_mode,true);
    assert.deepEqual(e.calls.filter(([c])=>c==='nova_play')[0][1],{offline:false});
    assert.equal(e.calls.filter(([c])=>c==='nova_install').length,2);
    await exercise(e.window,e.document,'distribution-create');assert.equal(e.reports.length,1);
  });
  test(`distribution ${target} double offline restart verifies gates and never changes profile/settings`,async()=>{
    const e=env(target,false);await exercise(e.window,e.document,'distribution-restart');assert.equal(e.reports[0].launched,true);
    assert.deepEqual(e.calls.find(([c])=>c==='nova_play')[1],{offline:true});
    assert.ok(!e.calls.some(([c])=>c==='nova_settings'||c==='nova_offline_profile'));
  });
}
for(const [options,message] of [[{allowOffline:true},/Offline gate failed/],[{extras:1},/normal managed\/pack verification/],[{badUpdate:true},/update not activated/],[{javaPath:'/runner/java'},/managed Java/]]) {
  test(`distribution driver fails closed: ${message}`,async()=>{
    const first=!options.allowOffline;const e=env('26.3',first,options);await exercise(e.window,e.document,first?'distribution-create':'distribution-restart');
    assert.match(e.reports[0].error,message);assert.notEqual(e.reports[0].launched,true);
  });
}

for (const ready of [false,true]) {
  test(`current donor readiness ${ready}: retired data-ready/data-busy not required`, async()=>{
    const e=env('26.2',true);
    e.document.querySelector=selector=>selector.startsWith('.window[')?{}:ready&&selector==='.modal'?{}:null;
    await exercise(e.window,e.document,'distribution-create');
    assert.equal(e.reports.length,ready?1:0);
  });
}
test('no real Tauri IPC: rendered preview cannot start distribution probe',async()=>{
  const e=env('26.3',true);delete e.window.__TAURI_INTERNALS__;
  await exercise(e.window,e.document,'distribution-create');assert.equal(e.calls.length,0);
});
