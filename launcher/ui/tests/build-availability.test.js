// Client-compiled real App + Nova bridge with explicit IPC fixtures in jsdom.
// DOM/state regressions only: not native desktop, signed package or game acceptance.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {mkdtemp,writeFile,rm} from 'node:fs/promises';
import {fileURLToPath,pathToFileURL} from 'node:url';
import {join} from 'node:path';
import {build} from 'vite';
import {svelte} from '@sveltejs/vite-plugin-svelte';
import {JSDOM} from 'jsdom';

function deferred() {
    let resolve,reject;
    const promise=new Promise((yes,no)=>{resolve=yes;reject=no;});
    return {promise,resolve,reject};
}

test('real App build availability: pending, empty, installed, failure and request ordering', async t=>{
    const dir=await mkdtemp(fileURLToPath(new URL('../node_modules/.nova-availability-',import.meta.url)));
    t.after(()=>rm(dir,{recursive:true,force:true}));
    const entry=join(dir,'entry.js');
    await writeFile(entry,`export {default as App} from ${JSON.stringify(fileURLToPath(new URL('../src/App.svelte',import.meta.url)))};
export {bridge} from ${JSON.stringify(fileURLToPath(new URL('../src/nova/core.js',import.meta.url)))};
export {mount,unmount,tick} from 'svelte';
export {mockIPC,clearMocks} from '@tauri-apps/api/mocks';`);
    const result=await build({configFile:false,logLevel:'silent',plugins:[svelte()],resolve:{conditions:['browser'],alias:{'@nova':fileURLToPath(new URL('../src/nova',import.meta.url))}},
        define:{'process.env.NODE_ENV':JSON.stringify('test')},build:{write:false,minify:false,target:'esnext',lib:{entry,formats:['es'],fileName:'app'},rolldownOptions:{output:{codeSplitting:false}}}});
    const code=(Array.isArray(result)?result[0]:result).output.find(f=>f.type==='chunk'&&f.isEntry).code;
    const bundle=join(dir,'app.mjs');await writeFile(bundle,code);
    let fixtureId=0;

    async function fixture(t,{target='26.2',language='en',installed=false,readBuild}={}) {
        const dom=new JSDOM('<!doctype html><html><body></body></html>',{url:'https://nova.test/',pretendToBeVisual:true});
        for(const name of ['window','document','customElements','Node','Element','HTMLElement','HTMLInputElement','HTMLTextAreaElement','HTMLMediaElement','HTMLFormElement','HTMLSelectElement','HTMLOptionElement','SVGElement','ShadowRoot','Document','Text','Comment','Event','CustomEvent','MouseEvent','MutationObserver','getComputedStyle','requestAnimationFrame','cancelAnimationFrame'])
            Object.defineProperty(globalThis,name,{configurable:true,writable:true,value:typeof dom.window[name]==='function'&&['getComputedStyle','requestAnimationFrame','cancelAnimationFrame'].includes(name)?dom.window[name].bind(dom.window):dom.window[name]});
        Object.defineProperty(dom.window.navigator,'language',{configurable:true,value:language});
        Object.defineProperty(globalThis,'navigator',{configurable:true,value:dom.window.navigator});
        globalThis.matchMedia=()=>({matches:true,addEventListener(){},removeEventListener(){}});
        globalThis.ResizeObserver=class {observe(){}unobserve(){}disconnect(){}};
        Element.prototype.scrollIntoView=function(){};
        Element.prototype.animate=function(){const animation={finished:Promise.resolve(),currentTime:1000,playState:'finished',cancel(){},pause(){},play(){},effect:{getComputedTiming:()=>({progress:1})}};queueMicrotask(()=>animation.onfinish?.());return animation;};
        globalThis.alert=()=>{};globalThis.isTauri=true;
        const runtime=await import(pathToFileURL(bundle).href+'?fixture='+ ++fixtureId);
        const manifest={version:'fixture-local-release',minecraft:target};
        const status={minecraft:target,fabric_loader:target==='26.2'?'0.19.3':'0.20.1',modpacks_supported:target==='26.2',launcher_version:'fixture',data_path:'/fixture',
            installed:installed?{manifest}:null,account:{name:'FixtureUser',microsoft:false},settings:{memory_mb:4096,java_path:'',offline_mode:true,auto_update:false}};
        const calls=[];let reads=0;
        runtime.mockIPC(async(command,args)=>{
            calls.push([command,args]);
            if(command==='nova_status') {
                reads++;
                // Startup reads status, restores account, reads it again. Subsequent
                // reads are actual bridge request_build checks or explicit settings.
                if(reads>2 && readBuild)return readBuild(structuredClone(status),reads-2);
                return structuredClone(status);
            }
            if(command==='nova_restore_account'||command==='nova_settings')return;
            if(command==='nova_system_memory')return 8192;
            if(command==='nova_modpack_status')return {files:[]};
            throw new Error('Unexpected IPC '+command);
        },{shouldMockEvents:true});
        let app;
        t.after(async()=>{if(app)await runtime.unmount(app);runtime.clearMocks();dom.window.close();});
        async function settle(predicate){for(let i=0;i<1000;i++){await runtime.tick();await new Promise(r=>setTimeout(r,2));if(predicate())return;}assert.fail(document.body.textContent);}
        app=runtime.mount(runtime.App,{target:document.body});
        const area=()=>document.querySelector('.launch-area');
        const launch=()=>document.querySelector('.launch-area > button');
        const retry=()=>document.querySelector('.empty-actions button');
        const empty=()=>area()?.getAttribute('aria-busy')==='false' && !!retry();
        const ready=()=>area()?.getAttribute('aria-busy')==='false' && launch()?.disabled===false;
        function noSideEffects(){
            assert.equal(calls.some(([name])=>['nova_latest','nova_settings','nova_install','nova_play','nova_login','nova_offline_profile'].includes(name)),false,'availability check must not fetch network, write settings, install, launch or alter accounts');
        }
        return {runtime,status,calls,manifest,settle,area,launch,retry,empty,ready,noSideEffects};
    }

    await t.test('26.2 English: loading resolves to explicit offline empty state without phantom metadata',async t=>{
        const hold=deferred();let snapshot;
        const f=await fixture(t,{readBuild:s=>{snapshot=s;return hold.promise;}});
        await f.settle(()=>snapshot && f.area());
        assert.equal(f.area().getAttribute('aria-busy'),'true');
        assert.equal(f.launch().disabled,true);assert.equal(f.retry(),null);
        assert.match(f.area().textContent,/Loading/);
        hold.resolve(snapshot);await f.settle(f.empty);
        assert.match(f.area().querySelector('.title').textContent,/No client available/);
        assert.match(f.area().querySelector('[role="status"]').textContent,/Offline play requires a client already installed/);
        assert.equal(f.area().querySelector('[role="status"]').getAttribute('aria-live'),'polite');
        assert.doesNotMatch(f.area().textContent,/Loading|undefined|null|fixture-local-release/);
        assert.equal(f.area().querySelector('.versions'),null);assert.equal(f.area().querySelector('.date'),null);
        assert.equal(f.launch().disabled,true);f.launch().click();await f.runtime.tick();f.noSideEffects();
        f.retry().click();await f.settle(f.empty);f.noSideEffects();
    });

    await t.test('26.3 German: translated settled empty state, no 26.2 fallback or settings write',async t=>{
        const f=await fixture(t,{target:'26.3',language:'de'});await f.settle(f.empty);
        assert.match(f.area().textContent,/Kein Client verfügbar/);
        assert.match(f.area().querySelector('[role="status"]').textContent,/Zum Offline-Spielen muss bereits ein Client/);
        assert.equal(f.retry().textContent,'Erneut versuchen');
        assert.doesNotMatch(f.area().textContent,/Wird geladen|Loading|26\.2|undefined/);
        assert.equal(f.launch().disabled,true);f.noSideEffects();
    });

    for(const target of ['26.2','26.3'])await t.test(target+': installed offline manifest remains launchable with actual version, no catalog network/date invention',async t=>{
        const f=await fixture(t,{target,installed:true});await f.settle(f.ready);
        assert.match(f.area().textContent,/fixture-local-release/);assert.ok(f.area().textContent.includes(target));
        assert.equal(f.retry(),null);assert.equal(f.area().querySelector('.date'),null);
        assert.doesNotMatch(f.area().textContent,/No client available|Loading/);f.noSideEffects();
    });

    await t.test('retry stays disabled while pending and discovers an installed target without relaunching UI',async t=>{
        let held;const hold=deferred();
        const f=await fixture(t,{target:'26.3',readBuild:(s,n)=>{if(n===1)return s;held=s;return hold.promise;}});
        await f.settle(f.empty);f.status.installed={manifest:f.manifest};f.retry().click();
        await f.settle(()=>held && f.area().getAttribute('aria-busy')==='true');
        assert.equal(f.launch().disabled,true);assert.equal(f.retry(),null);
        hold.resolve(held);await f.settle(f.ready);assert.match(f.area().textContent,/26\.3/);f.noSideEffects();
    });

    await t.test('status read failure is an error, never false no-client success or endless loading',async t=>{
        const f=await fixture(t,{readBuild:()=>{throw new Error('fixture unreadable installed pointer');}});
        await f.settle(()=>document.querySelector('.error-container'));
        assert.match(document.querySelector('.error-container').textContent,/fixture unreadable installed pointer/);
        assert.equal(f.area(),null);f.noSideEffects();
    });

    await t.test('changelog failure after build resolution is caught by the existing error screen',async t=>{
        const hold=deferred();let snapshot;
        const f=await fixture(t,{installed:true,readBuild:s=>{snapshot=s;return hold.promise;}});
        await f.settle(()=>snapshot && f.area());
        const invoke=f.runtime.bridge.invoke;
        f.runtime.bridge.invoke=(name,args)=>name==='fetch_changelog'?Promise.reject(new Error('fixture changelog failed')):invoke(name,args);
        hold.resolve(snapshot);await f.settle(()=>document.querySelector('.error-container'));
        assert.match(document.querySelector('.error-container').textContent,/fixture changelog failed/);
        assert.equal(f.area(),null);f.noSideEffects();
    });

    await t.test('obsolete retry failure cannot clear loading or overwrite the newer successful empty check',async t=>{
        const old=deferred(),current=deferred();let lastSnapshot,counter=0;
        const f=await fixture(t,{readBuild:(s,n)=>{counter=n;if(n===1)return s;if(n===2)return old.promise;lastSnapshot=s;return current.promise;}});
        await f.settle(f.empty);const button=f.retry();button.click();button.click();
        await f.settle(()=>counter===3);
        old.reject(new Error('obsolete fixture failure'));await f.runtime.tick();await new Promise(r=>setTimeout(r,15));
        assert.equal(f.area().getAttribute('aria-busy'),'true');assert.equal(document.querySelector('.error-container'),null);
        current.resolve(lastSnapshot);await f.settle(f.empty);assert.equal(f.launch().disabled,true);f.noSideEffects();
    });

    await t.test('obsolete installed response cannot revive a build after the latest empty check',async t=>{
        const old=deferred();let oldSnapshot,counter=0;
        const f=await fixture(t,{readBuild:(s,n)=>{counter=n;if(n===2){oldSnapshot=s;return old.promise;}return s;}});
        await f.settle(f.empty);const button=f.retry();button.click();button.click();
        await f.settle(()=>counter===3 && f.empty());
        oldSnapshot.installed={manifest:f.manifest};old.resolve(oldSnapshot);
        await f.runtime.tick();await new Promise(r=>setTimeout(r,20));
        assert.ok(f.empty());assert.equal(f.launch().disabled,true);assert.doesNotMatch(f.area().textContent,/fixture-local-release/);f.noSideEffects();
    });
});
