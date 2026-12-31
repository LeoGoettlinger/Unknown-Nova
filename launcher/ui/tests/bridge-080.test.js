// IPC doubles only. These do not establish native Tauri or Minecraft acceptance.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createNovaBridge} from '../src/nova/bridge.js';
const deferred=()=>{let resolve,reject;const promise=new Promise((yes,no)=>{resolve=yes;reject=no;});return {promise,resolve,reject};};
function environment({offline=true,account=null,fail={},holds={},catalog={entries:[],selected:null}}={}) {
    const calls=[],events=new Map();
    const status={minecraft:'26.2',fabric_loader:'0.19.3',launcher_version:'test',modpacks_supported:true,installed:null,account,
        settings:{memory_mb:4096,java_path:'',offline_mode:offline,auto_update:false}};
    const bridge=createNovaBridge({native:true,language:'de',subscribe:async(name,handler)=>{events.set(name,handler);return ()=>events.delete(name);},command:async(name,args)=>{
        calls.push([name,args]);if(holds[name])await holds[name].promise;if(fail[name])throw fail[name];
        if(name==='nova_status')return structuredClone(status);
        if(name==='nova_restore_account'||name==='nova_settings'||name==='nova_cancel_login'||name==='nova_stop')return null;
        if(name==='nova_offline_profile'){status.account={name:args.name,microsoft:false};return status.account;}
        if(name==='nova_login'){status.account={name:'MicrosoftUser',microsoft:true};return status.account;}
        if(name==='nova_pack_instances')return catalog;
        if(name==='nova_play')return null;
        if(name==='nova_latest')return {version:'published',minecraft:'26.2'};
        throw new Error('Unexpected native command '+name);
    }});
    return {bridge,calls,events,status};
}
test('initialization restores through Nova keyring boundary, exposes no tokens and does not query releases offline',async()=>{
    const e=environment({account:{name:'Nova',microsoft:true}});const options=await e.bridge.invoke('get_options');
    assert.deepEqual(options.start.account,{name:'Nova',type:'Microsoft',id:null});
    assert.equal(e.calls.some(([name])=>name==='nova_latest'),false);
    assert.equal(JSON.stringify(options).includes('accessToken'),false);
    assert.equal(e.events.size,4);e.bridge.dispose();assert.equal(e.events.size,0);
});
test('browser preview never invokes native commands or fabricates an account/build',async()=>{
    const bridge=createNovaBridge({native:false,command:()=>assert.fail('native IPC in browser preview')});
    assert.equal((await bridge.invoke('get_options')).start.account,null);
    assert.equal(await bridge.invoke('request_build'),null);
    await assert.rejects(bridge.invoke('login_offline',{username:'Nova'}),/preview/);
    await assert.rejects(bridge.invoke('run_client'),/preview/);
});
test('restore/status errors remain rejected instead of silently selecting a profile',async()=>{
    for(const name of ['nova_status','nova_restore_account']){
        const e=environment({fail:{[name]:new Error('read failed')}});
        await assert.rejects(e.bridge.invoke('get_options'),/read failed/);e.bridge.dispose();
    }
});
test('offline no-install build is null without network or a fabricated version/date',async()=>{
    const e=environment();await e.bridge.invoke('get_options');assert.equal(await e.bridge.invoke('request_build'),null);
    assert.equal(e.calls.some(([name])=>name==='nova_latest'),false);
});
test('online published metadata is mapped, but no fabricated release date',async()=>{
    const e=environment({offline:false});await e.bridge.invoke('get_options');const build=await e.bridge.invoke('request_build');
    assert.equal(build.mcVersion,'26.2');assert.equal(build.lbVersion,'published');assert.equal(build.date,null);
});
test('unknown, marketplace and insecure donor commands fail closed, never fall through to old IPC',async()=>{
    const e=environment();await e.bridge.invoke('get_options');e.calls.length=0;
    for(const name of ['install_marketplace_item','modrinth_install','install_custom_mod','clear_data','get_translation','client_account_authenticate','run_arbitrary'])
        await assert.rejects(e.bridge.invoke(name),/not connected/);
    assert.deepEqual(e.calls,[]);
});
test('persistent settings go to Nova with no frontend account serialization',async()=>{
    const e=environment();const options=await e.bridge.invoke('get_options');options.start.memory=6144;
    await e.bridge.invoke('store_options',{options});
    const [,args]=e.calls.find(([name])=>name==='nova_settings');assert.deepEqual(args,{value:{memory_mb:6144,java_path:'',offline_mode:true,auto_update:false}});
    assert.equal(JSON.stringify(args).includes('account'),false);
});
test('unsupported path, world-link, loader and mod toggles cannot report successful save',async()=>{
    const e=environment();const original=await e.bridge.invoke('get_options');
    for(const mutate of [o=>o.start.customDataPath='/foreign',o=>o.start.installation.useVanillaSaves=true,o=>o.start.windowSize={width:1,height:1},
        o=>o.start.jvmArgs=['-Xmx1G'],o=>o.version.options.nextgen.customModStates['foreign.jar']=false,
        o=>o.version.options.nextgen.fabricLoaderVersions={'26.2':'foreign'}]){
        const options=structuredClone(original);mutate(options);const writes=e.calls.filter(([n])=>n==='nova_settings').length;
        await assert.rejects(e.bridge.invoke('store_options',{options}),/not connected/);
        assert.equal(e.calls.filter(([n])=>n==='nova_settings').length,writes);
    }
});
test('native cancellation is available while a login mutation is held; duplicate login is blocked',async()=>{
    const hold=deferred(),e=environment({holds:{nova_login:hold}});await e.bridge.invoke('get_options');
    const login=e.bridge.invoke('login_microsoft_device_code');await Promise.resolve();
    await assert.rejects(e.bridge.invoke('login_offline',{username:'Other'}),/already running/);
    await e.bridge.invoke('cancel_login');assert.ok(e.calls.some(([name])=>name==='nova_cancel_login'));
    hold.resolve();await login;
});
test('corrupt, missing and stale selected instance never launch the default world',async()=>{
    for(const catalog of [null,{entries:[],selection_error:'broken'},{entries:[],selected:'missing'}]){
        const e=environment({account:{name:'Nova',microsoft:false},catalog});await e.bridge.invoke('get_options');
        await assert.rejects(e.bridge.invoke('run_client'),/selection requires review/);
        assert.equal(e.calls.some(([name])=>name==='nova_play'),false);
    }
});
test('new unsupported pack target does not query the 26.2 catalog',async()=>{
    const e=environment({account:{name:'Nova',microsoft:false}});e.status.minecraft='26.3';e.status.modpacks_supported=false;
    await e.bridge.invoke('get_options');assert.deepEqual(await e.bridge.invoke('get_custom_mods'),[]);
    assert.equal(e.calls.some(([name])=>name==='nova_modpack_status'),false);
});
test('launch returns only after actual running event; stop remains available and failures are surfaced',async()=>{
    const hold=deferred(),e=environment({account:{name:'Nova',microsoft:false},holds:{nova_play:hold}});await e.bridge.invoke('get_options');
    const running=deferred();await e.bridge.listen('client-running',()=>running.resolve());
    const launch=e.bridge.invoke('run_client');
    while(!e.calls.some(([n])=>n==='nova_play'))await new Promise(resolve=>setTimeout(resolve,0));
    e.events.get('nova-running')({payload:42});await running.promise;
    assert.equal(await launch,1);assert.equal((await e.bridge.invoke('list_instances'))[0].pid,42);
    await e.bridge.invoke('terminate',{id:1});assert.ok(e.calls.some(([n])=>n==='nova_stop'));
    hold.resolve();await new Promise(resolve=>setTimeout(resolve,0));assert.deepEqual(await e.bridge.invoke('list_instances'),[]);
});
test('failed or early-exiting native launch cannot fabricate a running process',async()=>{
    for(const fail of [{nova_play:new Error('game failed')},{}]){
        const e=environment({account:{name:'Nova',microsoft:false},fail});await e.bridge.invoke('get_options');
        await assert.rejects(e.bridge.invoke('run_client'),/game failed|before a running process/);
        assert.deepEqual(await e.bridge.invoke('list_instances'),[]);
    }
});

test('failed mandatory Microsoft persistence keeps previous UI profile and has no offline/session fallback',async()=>{
    const e=environment({account:{name:'Original',microsoft:true},fail:{nova_login:new Error('OS vault unavailable')}});
    const options=await e.bridge.invoke('get_options');
    await assert.rejects(e.bridge.invoke('login_microsoft_device_code'),/OS vault unavailable/);
    assert.equal(options.start.account.name,'Original');
    assert.equal(e.status.account.name,'Original');
    assert.equal(e.calls.find(([n])=>n==='nova_login')[1].remember,true);
    assert.equal(e.calls.some(([n])=>n==='nova_offline_profile'||n==='nova_logout'),false);
    e.bridge.dispose();
});
