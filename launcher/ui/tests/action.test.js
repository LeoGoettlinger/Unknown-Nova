// Production Nova adapter used by the actual LiquidLauncher Window/MainScreen. IPC doubles, not native proof.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {get} from 'svelte/store';
import {createNovaLauncher} from '../src/lib/nova-launcher.js';
const deferred=()=>{let resolve,reject;const promise=new Promise((a,b)=>{resolve=a;reject=b;});return {promise,resolve,reject};};
const status=()=>({minecraft:'26.2',modpacks_supported:true,settings:{offline_mode:true,auto_update:false,memory_mb:4096,java_path:''},account:{name:'Fixture',microsoft:false},installed:null});
async function fixture({value=status(),catalog={selected:null,entries:[],selection_error:null},overrides={}}={}) {
 const calls=[],events={},unlistened=[];
 const launcher=createNovaLauncher({native:true,command:async(name,args)=>{calls.push([name,args]);if(overrides[name])return overrides[name](args);if(name==='nova_status')return structuredClone(value);if(name==='nova_pack_instances')return structuredClone(catalog);if(name==='nova_restore_account')return;throw new Error('Unexpected IPC: '+name);},subscribe:async(name,handler)=>{events[name]=handler;return ()=>unlistened.push(name);}});
 await launcher.start();return {launcher,calls,events,unlistened,value};
}
test('remembered offline startup restores account but makes no release/update/login request',async()=>{
 const {launcher,calls}=await fixture();assert.equal(get(launcher.state).ready,true);assert.ok(calls.every(([name])=>['nova_status','nova_pack_instances','nova_restore_account'].includes(name)));launcher.dispose();
});
test('UI gate includes the post-command native refresh',async()=>{
 const {launcher}=await fixture();const wait=deferred();let writes=0;
 const first=launcher.action(async()=>{writes++;await wait.promise;});
 assert.equal(get(launcher.state).busy,true);assert.equal(await launcher.action(async()=>writes++),false);assert.equal(writes,1);wait.resolve();assert.equal(await first,true);assert.equal(get(launcher.state).busy,false);launcher.dispose();
});
test('original action error survives refresh failure and gate is released',async()=>{
 const env=await fixture();env.launcher.dispose();
 let fail=false;const {launcher}=await fixture({overrides:{nova_status:()=>{if(fail)throw 'refresh error';return status();}}});fail=true;
 assert.equal(await launcher.action(async()=>{throw 'original error';}),false);assert.equal(get(launcher.state).error,'original error');assert.equal(get(launcher.state).busy,false);launcher.dispose();
});
test('corrupt/missing instance selection blocks game launch without default fallback',async()=>{
 for(const catalog of [{selected:'missing',entries:[]},{selected:null,entries:[],selection_error:'broken pointer'}]){
  const {launcher,calls}=await fixture({catalog});assert.equal(await launcher.play(),false);assert.ok(!calls.some(([name])=>name==='nova_play'));assert.match(get(launcher.state).error,/kein Standard-Fallback/);launcher.dispose();
 }
});
test('actual play command stays busy for process lifetime, event sets PID, stop is a separate command',async()=>{
 const wait=deferred();const {launcher,calls,events}=await fixture({overrides:{nova_play:()=>wait.promise,nova_stop:()=>{}}});const playing=launcher.play();
 await Promise.resolve();events['nova-running']({payload:1234});assert.equal(get(launcher.state).running,true);assert.equal(get(launcher.state).pid,1234);assert.equal(get(launcher.state).busy,true);
 await launcher.stop();assert.ok(calls.some(([name])=>name==='nova_stop'));wait.resolve();await playing;assert.equal(get(launcher.state).running,false);assert.equal(get(launcher.state).busy,false);assert.deepEqual(calls.find(([name])=>name==='nova_play')[1],{offline:true});launcher.dispose();
});
test('only matching target releases queried online; 26.3 does not read 26.2 instance catalog',async()=>{
 const value=status();value.minecraft='26.3';value.modpacks_supported=false;value.settings.offline_mode=false;
 const {launcher,calls}=await fixture({value,overrides:{nova_latest:()=>({version:'fixture',minecraft:'26.3'})}});
 assert.ok(calls.some(([name])=>name==='nova_latest'));assert.ok(!calls.some(([name])=>name==='nova_pack_instances'));assert.equal(get(launcher.state).latest.minecraft,'26.3');launcher.dispose();
});
test('browser preview actions never invoke native commands',async()=>{
 let calls=0;const launcher=createNovaLauncher({native:false,command:()=>{calls++;throw 'not native';}});
 await launcher.start();for(const fn of [launcher.check,launcher.install,launcher.repair,launcher.verify,launcher.play,launcher.cancel,launcher.stop,launcher.cancelLogin,launcher.openMicrosoft])await fn();assert.equal(calls,0);launcher.dispose();
});
test('registration teardown covers each listener and does not leak a late listener on unmount',async()=>{
 const {launcher,unlistened}=await fixture();launcher.dispose();assert.equal(unlistened.length,4);
 const wait=deferred();let removed=0,calls=0;const late=createNovaLauncher({native:true,subscribe:()=>wait.promise,command:()=>calls++});const start=late.start();late.dispose();wait.resolve(()=>removed++);await start;assert.equal(removed,1);assert.equal(calls,0);
});
test('logs are bounded and rendered as text; progress accepts inherited byte-counter events',async()=>{
 const {launcher,events}=await fixture();for(let i=0;i<600;i++)events['nova-log']({payload:`<script>${i}</script>`});assert.equal(get(launcher.state).logs.length,500);
 events['nova-progress']({payload:{type:'max',value:2048}});events['nova-progress']({payload:{type:'progress',value:1024}});events['nova-progress']({payload:{type:'speed',value:300}});
 assert.equal(get(launcher.state).progress.max,2048);assert.equal(get(launcher.state).progress.value,1024);assert.equal(get(launcher.state).progress.speed,300);launcher.dispose();
});
