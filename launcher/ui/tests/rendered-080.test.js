// Real client-compiled LiquidLauncher 0.8 App in jsdom; no native/physical rendering claim.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {mkdtemp,writeFile,rm} from 'node:fs/promises';
import {fileURLToPath,pathToFileURL} from 'node:url';
import {join} from 'node:path';
import {build} from 'vite';
import {svelte} from '@sveltejs/vite-plugin-svelte';
import {JSDOM} from 'jsdom';

test('actual new donor App: native startup → offline login → original launch/news composition → original settings/client tabs',async t=>{
    const dom=new JSDOM('<!doctype html><html><body></body></html>',{url:'https://nova.test/',pretendToBeVisual:true});
    for(const name of ['window','document','customElements','Node','Element','HTMLElement','HTMLInputElement','HTMLTextAreaElement','HTMLMediaElement','HTMLFormElement','HTMLSelectElement','HTMLOptionElement','SVGElement','ShadowRoot','Document','Text','Comment','Event','CustomEvent','MouseEvent','MutationObserver','getComputedStyle','requestAnimationFrame','cancelAnimationFrame'])
        Object.defineProperty(globalThis,name,{configurable:true,writable:true,value:typeof dom.window[name]==='function'&&['getComputedStyle','requestAnimationFrame','cancelAnimationFrame'].includes(name)?dom.window[name].bind(dom.window):dom.window[name]});
    Object.defineProperty(globalThis,'navigator',{configurable:true,value:dom.window.navigator});
    globalThis.matchMedia=()=>({matches:true,addEventListener(){},removeEventListener(){}});
    globalThis.ResizeObserver=class {observe(){}unobserve(){}disconnect(){}};
    Element.prototype.scrollIntoView=function(){};
    // Animation timing is not the subject of jsdom's no-layout regression.
    Element.prototype.animate=function(){const animation={finished:Promise.resolve(),currentTime:1000,playState:'finished',cancel(){},pause(){},play(){},effect:{getComputedTiming:()=>({progress:1})}};queueMicrotask(()=>animation.onfinish?.());return animation;};
    globalThis.alert=()=>{};globalThis.isTauri=true;
    const dir=await mkdtemp(fileURLToPath(new URL('../node_modules/.nova-080-',import.meta.url)));
    let app,runtime;
    t.after(async()=>{if(app)await runtime.unmount(app);runtime?.clearMocks();dom.window.close();await rm(dir,{recursive:true,force:true});});
    const entry=join(dir,'entry.js');
    await writeFile(entry,`export {default as App} from ${JSON.stringify(fileURLToPath(new URL('../src/App.svelte',import.meta.url)))};\nexport {mount,unmount,tick} from 'svelte';\nexport {mockIPC,clearMocks} from '@tauri-apps/api/mocks';`);
    const result=await build({configFile:false,logLevel:'silent',plugins:[svelte()],resolve:{conditions:['browser'],alias:{'@nova':fileURLToPath(new URL('../src/nova',import.meta.url))}},
        define:{'process.env.NODE_ENV':JSON.stringify('test')},build:{write:false,minify:false,target:'esnext',lib:{entry,formats:['es'],fileName:'app'},rolldownOptions:{output:{codeSplitting:false}}}});
    const code=(Array.isArray(result)?result[0]:result).output.find(f=>f.type==='chunk'&&f.isEntry).code;
    const bundle=join(dir,'app.mjs');await writeFile(bundle,code);runtime=await import(pathToFileURL(bundle).href);
    let account=null;const calls=[];
    runtime.mockIPC(async(command,args)=>{
        calls.push([command,args]);
        if(command==='nova_status')return {minecraft:'26.2',fabric_loader:'0.19.3',modpacks_supported:true,launcher_version:'test',data_path:'/fixture',installed:null,account,settings:{memory_mb:4096,java_path:'',offline_mode:true,auto_update:false}};
        if(command==='nova_restore_account'||command==='nova_settings')return;
        if(command==='nova_offline_profile'){account={name:args.name,microsoft:false};return account;}
        if(command==='nova_system_memory')return 8192;
        if(command==='nova_modpack_status')return {files:[]};
        throw new Error('Unexpected IPC '+command);
    },{shouldMockEvents:true});
    app=runtime.mount(runtime.App,{target:document.body});
    async function settle(predicate){for(let i=0;i<1000;i++){await runtime.tick();await new Promise(r=>setTimeout(r,2));if(predicate())return;}assert.fail(document.body.textContent);}
    await settle(()=>document.querySelector('.modal .input'));
    assert.ok(document.querySelector('.main-section-wrapper'),'original donor login grid');
    assert.ok(document.querySelector('.window[data-launcher-base="LiquidLauncher-0.8.0"]'));
    const field=document.querySelector('.modal .input');field.value='NovaUser';field.dispatchEvent(new dom.window.Event('input',{bubbles:true}));
    const offline=[...document.querySelectorAll('.modal button')].find(b=>/offline/i.test(b.textContent));assert.ok(offline);offline.click();
    await settle(()=>document.querySelector('.launch-area'));
    assert.ok(document.querySelector('.news-area'));
    assert.equal(document.querySelectorAll('.news-area .news').length,0,'no invented release news');
    assert.equal(document.querySelector('.launch-area > button').disabled,true,'no nonexistent distribution launch');
    assert.equal(document.querySelector('[data-page="mods"]'),null,'no former custom Nova navigation');
    assert.equal(calls.some(([name])=>name==='nova_latest'),false,'offline has no catalog network');
    document.querySelector('.button-settings').click();await settle(()=>document.querySelector('.tabs'));
    assert.equal(document.querySelectorAll('.tab').length,4,'original four-tab donor composition');
    const client=[...document.querySelectorAll('.tab')].find(b=>/client/i.test(b.textContent));assert.ok(client);client.click();
    await settle(()=>document.querySelector('.settings').textContent.includes('LiquidBounce marketplace is not a Nova service.'));
    assert.ok(calls.every(([name])=>name.startsWith('nova_')||name.startsWith('plugin:event|')),'no LiquidBounce command fallthrough');
});
