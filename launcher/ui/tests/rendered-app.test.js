// Actual client-compiled App.svelte in jsdom; IPC remains a double, never native evidence.
import {test, before, after} from 'node:test';
import assert from 'node:assert/strict';
import {mkdtemp, writeFile, rm} from 'node:fs/promises';
import {fileURLToPath, pathToFileURL} from 'node:url';
import {join} from 'node:path';
import {build} from 'vite';
import {svelte} from '@sveltejs/vite-plugin-svelte';
import {JSDOM} from 'jsdom';

let dom, runtime, temporary;
before(async()=>{
  dom=new JSDOM('<!doctype html><html><head></head><body></body></html>',{url:'https://nova.test/',pretendToBeVisual:true});
  for(const name of ['window','document','customElements','Node','Element','HTMLElement','HTMLInputElement','HTMLTextAreaElement','HTMLMediaElement','HTMLFormElement','SVGElement','ShadowRoot','Document','Text','Comment','Event','MouseEvent','MutationObserver','getComputedStyle','requestAnimationFrame','cancelAnimationFrame']) {
    Object.defineProperty(globalThis,name,{configurable:true,writable:true,value:typeof dom.window[name]==='function' && ['getComputedStyle','requestAnimationFrame','cancelAnimationFrame'].includes(name) ? dom.window[name].bind(dom.window) : dom.window[name]});
  }
  globalThis.isTauri=true;
  temporary=await mkdtemp(fileURLToPath(new URL('../node_modules/.nova-rendered-ui-',import.meta.url)));
  const entry=join(temporary,'entry.js');
  // Resolve entry imports inside the UI package, without changing production code.
  await writeFile(entry,`export {default as App} from ${JSON.stringify(fileURLToPath(new URL('../src/App.svelte',import.meta.url)))};\nexport {mount,unmount,tick,flushSync} from 'svelte';\nexport {mockIPC,clearMocks} from '@tauri-apps/api/mocks';`);
  const result=await build({configFile:false,logLevel:'silent',plugins:[svelte()],resolve:{conditions:['browser']},define:{'process.env.NODE_ENV':JSON.stringify('test')},build:{write:false,minify:false,target:'esnext',lib:{entry,formats:['es'],fileName:'app'},rolldownOptions:{output:{codeSplitting:false}}}});
  const code=(Array.isArray(result) ? result[0] : result).output.find(file=>file.type==='chunk' && file.isEntry).code;
  const bundle=join(temporary,'app.mjs');await writeFile(bundle,code);
  runtime=await import(pathToFileURL(bundle).href);
});
after(async()=>{dom?.window.close();if(temporary) await rm(temporary,{recursive:true,force:true});});

const ID='a'.repeat(64);
const saved=()=>({schema:1,name:'Portable pins',selections:[{project_id:'AANobbMI',version_id:'VersionS',source_sha256:'b'.repeat(64)},{project_id:'YL57xq9U',version_id:'VersionI',source_sha256:'c'.repeat(64)}]});
const deferred=()=>{let resolve,reject;const promise=new Promise((yes,no)=>{resolve=yes;reject=no;});return {promise,resolve,reject};};
const query=selector=>document.querySelector(selector);
async function settle(predicate,label='rendered UI') {
  const deadline=Date.now()+5000;
  while(Date.now()<deadline) {await runtime.tick();await new Promise(resolve=>setTimeout(resolve,1));if(predicate()) return;}
  assert.fail(`Timed out: ${label}; ${query('[role="alert"]')?.textContent || ''}`);
}
async function click(selector) {
  const element=query(selector);assert.ok(element,selector);assert.equal(element.disabled,false,selector);
  element.click();await runtime.tick();
  await settle(()=>query('.shell')?.dataset.busy==='false',selector+' completed');
}
function input(value) {const field=query('[data-collection-text]');field.value=value;field.dispatchEvent(new dom.window.Event('input',{bubbles:true}));}
const rows=()=>[...document.querySelectorAll('[data-session-project]')].map(row=>[row.dataset.sessionProject,row.dataset.sessionVersion]);
async function environment(t,{holds={},failures={}}={}) {
  const calls=[],library=new Map([[ID,saved()]]);
  runtime.mockIPC(async(command,args)=>{
    calls.push([command,structuredClone(args)]);
    if(holds[command]) await holds[command].promise;
    if(failures[command]) throw failures[command];
    if(command==='nova_status') return {settings:{memory_mb:4096,java_path:'',auto_update:false,offline_mode:true},account:null,installed:null,self_update_configured:false};
    if(command==='nova_pack_instances') return {selected:null,entries:[],issues:[],archived:[],archive_issues:[],selection_error:null};
    if(command==='nova_restore_account') return;
    if(command==='nova_modpack_status') return {directory:'/fixture/custom-mods/26.2',pack:{name:'Empty',mods:[]},files:[],library:[]};
    if(command==='nova_modrinth_collection_list') return [...library].map(([id,snapshot])=>({id,name:snapshot.name,count:snapshot.selections.length,issue:null}));
    if(command==='nova_modrinth_collection_load') {assert.ok(library.has(args.id));return structuredClone(library.get(args.id));}
    if(command==='nova_modrinth_collection_remove') {assert.equal(args.confirmed,true);library.delete(args.id);return;}
    if(command==='nova_modrinth_collection_import_preview') {const snapshot=JSON.parse(args.text);assert.deepEqual(snapshot,saved());return {id:ID,snapshot};}
    if(command==='nova_modrinth_collection_import') {assert.equal(args.confirmed,true);assert.equal(args.expectedId,ID);assert.deepEqual(JSON.parse(args.text),saved());library.set(ID,saved());return ID;}
    if(command==='nova_modrinth_collection_save') {assert.equal(args.confirmed,true);assert.equal(args.name,saved().name);assert.deepEqual(args.selections,saved().selections);library.set(ID,saved());return ID;}
    throw new Error(`Unexpected IPC: ${command}`);
  },{shouldMockEvents:true});
  let app;
  t.after(async()=>{if(app) await runtime.unmount(app);runtime.clearMocks();document.body.replaceChildren();});
  app=runtime.mount(runtime.App,{target:document.body});
  const ready=async()=>{await settle(()=>query('.shell')?.dataset.ready==='true' && query('.shell')?.dataset.busy==='false','startup');await click('[data-page="mods"]');};
  return {calls,library,ready};
}
async function confirmSaved(kind='load') {await click(`[data-collection-${kind}="${ID}"]`);assert.equal(query('[data-collection-apply]').disabled,true);await click('[data-collection-confirm]');await click('[data-collection-apply]');}
async function exportPins() {await click('[data-collection-list]');await click(`[data-collection-export="${ID}"]`);assert.deepEqual(JSON.parse(query('[data-collection-text]').value),saved());}

test('client-compiled startup blocks early actions and remembered offline mode makes no network IPC',async t=>{
  const hold=deferred(),env=await environment(t,{holds:{nova_restore_account:hold}});
  await settle(()=>env.calls.some(([command])=>command==='nova_restore_account'),'restore reached');
  assert.equal(query('.shell').dataset.ready,'false');
  assert.equal(query('.launch').disabled,true);
  assert.equal(query('[data-page="mods"]').disabled,false);
  query('[data-page="mods"]').click();await runtime.tick();
  assert.equal(query('[data-collection-list]').disabled,true);query('[data-collection-list]').click();
  assert.equal(env.calls.some(([command])=>command==='nova_modrinth_collection_list'),false);
  hold.resolve();await env.ready();
  assert.ok(env.calls.every(([command])=>['nova_status','nova_pack_instances','nova_restore_account','nova_modpack_status'].includes(command)));
  assert.equal(query('[data-modrinth-consent]').checked,false);
});

test('actual export waits for asynchronous IPC, holds the gate and renders the returned JSON',async t=>{
  const env=await environment(t);await env.ready();await click('[data-collection-list]');
  const hold=deferred(); // Delay this one command through the existing IPC double.
  const original=window.__TAURI_INTERNALS__.invoke;
  window.__TAURI_INTERNALS__.invoke=async(command,args,...rest)=>{if(command==='nova_modrinth_collection_load') await hold.promise;return original(command,args,...rest);};
  query(`[data-collection-export="${ID}"]`).click();await runtime.tick();
  assert.equal(query('[data-collection-text]').value,'');assert.equal(query('.shell').dataset.busy,'true');
  assert.equal(query('[data-collection-list]').disabled,true);query('[data-collection-list]').click();
  hold.resolve();await settle(()=>query('.shell').dataset.busy==='false' && !!query('[data-collection-text]').value,'export rendered');
  assert.deepEqual(JSON.parse(query('[data-collection-text]').value),saved());
  assert.equal(env.calls.filter(([command])=>command==='nova_modrinth_collection_load').length,1);
  assert.deepEqual(rows(),[]);
});

test('actual import supports cancel, edit invalidation and confirmed metadata-only save without replacing a different session',async t=>{
  const env=await environment(t);await env.ready();await exportPins();await confirmSaved();
  assert.deepEqual(rows(),saved().selections.map(pin=>[pin.project_id,pin.version_id]));
  await click('[data-session-remove="AANobbMI"]');const before=rows();
  await confirmSaved('remove');assert.equal(env.library.size,0);
  await click('[data-collection-import-preview]');assert.equal(env.library.size,0);
  assert.equal(query('[data-collection-import-confirm]').checked,false);assert.equal(query('[data-collection-import]').disabled,true);
  query('[data-collection-import]').click();await runtime.tick();assert.equal(env.library.size,0);
  await click('[data-collection-import-cancel]');assert.equal(query('[data-collection-import-id]'),null);assert.equal(env.library.size,0);
  await click('[data-collection-import-preview]');await click('[data-collection-import-confirm]');
  input(JSON.stringify(saved())+'\n');await runtime.tick();assert.equal(query('[data-collection-import-id]'),null);assert.equal(env.library.size,0);
  await click('[data-collection-import-preview]');assert.equal(query('[data-collection-import]').disabled,true);
  await click('[data-collection-import-confirm]');await click('[data-collection-import]');
  assert.deepEqual(env.library.get(ID),saved());assert.deepEqual(rows(),before);assert.equal(query('[data-collection-import-id]'),null);
  assert.equal(query('[data-modrinth-consent]').checked,false);assert.equal(query('[data-collection-prepare]').disabled,true);
  assert.ok([...document.querySelectorAll('[data-session-project]')].every(row=>row.dataset.metadataPending==='true'));
  assert.equal(env.calls.filter(([command])=>command==='nova_modrinth_collection_import').length,1);
  assert.ok(!env.calls.some(([command])=>/download|prepare_set|modpack_apply|nova_play|nova_latest/.test(command)));
});

test('failed rendered import clears approval, displays error and permits an explicit new preview',async t=>{
  const failures={nova_modrinth_collection_import:'Fixture: disk full'};
  const env=await environment(t,{failures});await env.ready();await exportPins();await confirmSaved('remove');
  await click('[data-collection-import-preview]');await click('[data-collection-import-confirm]');await click('[data-collection-import]');
  assert.match(query('[role="alert"]').textContent,/Fixture: disk full/);assert.equal(query('[data-collection-import-id]'),null);assert.equal(env.library.size,0);assert.deepEqual(rows(),[]);
  delete failures.nova_modrinth_collection_import;
  await click('[data-collection-import-preview]');assert.equal(query('[data-collection-import-confirm]').checked,false);
  await click('[data-collection-import-confirm]');await click('[data-collection-import]');assert.deepEqual(env.library.get(ID),saved());
});

test('malformed pasted JSON stays visible with an error but no import approval or write',async t=>{
  const env=await environment(t);await env.ready();input('{broken');await runtime.tick();
  await click('[data-collection-import-preview]');assert.ok(query('[role="alert"]'));assert.equal(query('[data-collection-import-id]'),null);assert.equal(query('[data-collection-text]').value,'{broken');
  assert.equal(env.calls.filter(([command])=>command==='nova_modrinth_collection_import').length,0);assert.equal(env.library.size,1);
});


test('compiled action gate remains held through asynchronous refresh after a successful import',async t=>{
  const holds={},env=await environment(t,{holds});await env.ready();await exportPins();await confirmSaved('remove');
  await click('[data-collection-import-preview]');await click('[data-collection-import-confirm]');
  const hold=deferred();holds.nova_pack_instances=hold;
  query('[data-collection-import]').click();await runtime.tick();
  await settle(()=>env.library.has(ID) && query('.shell').dataset.busy==='true','import committed, refresh pending');
  assert.equal(query('[data-collection-list]').disabled,true);query('[data-collection-list]').click();
  assert.equal(env.calls.filter(([cmd])=>cmd==='nova_modrinth_collection_import').length,1);
  hold.resolve();delete holds.nova_pack_instances;
  await settle(()=>query('.shell').dataset.busy==='false','refresh released');
  assert.equal(query('[data-collection-list]').disabled,false);assert.deepEqual(rows(),[]);
});

test('post-import refresh failure is visible without reusing approval or trapping the compiled UI gate',async t=>{
  const failures={},env=await environment(t,{failures});await env.ready();await exportPins();await confirmSaved('remove');
  await click('[data-collection-import-preview]');await click('[data-collection-import-confirm]');
  failures.nova_pack_instances='Fixture: refresh denied';
  await click('[data-collection-import]');
  assert.match(query('[role="alert"]').textContent,/Fixture: refresh denied/);assert.deepEqual(env.library.get(ID),saved());
  assert.equal(query('[data-collection-import-id]'),null);assert.equal(query('[data-collection-list]').disabled,false);
  delete failures.nova_pack_instances;await click('[data-collection-import-preview]');
  assert.equal(query('[data-collection-import-confirm]').checked,false);assert.equal(query('[data-collection-import]').disabled,true);
});

test('client-compiled browser preview never turns DOM clicks into simulated native success',async t=>{
  globalThis.isTauri=false;
  let app;const calls=[];
  t.after(async()=>{if(app) await runtime.unmount(app);runtime.clearMocks();document.body.replaceChildren();globalThis.isTauri=true;});
  runtime.mockIPC((command)=>{calls.push(command);throw new Error('Browser preview must not invoke IPC');},{shouldMockEvents:true});
  app=runtime.mount(runtime.App,{target:document.body});await runtime.tick();
  assert.match(document.body.textContent,/Design-Vorschau im Browser/);assert.equal(query('.launch').disabled,true);
  query('[data-page="mods"]').click();await runtime.tick();
  for(const selector of ['[data-collection-list]','[data-collection-save]','[data-collection-import-preview]']) {
    assert.equal(query(selector).disabled,true);query(selector).click();
  }
  await runtime.tick();assert.deepEqual(calls,[]);assert.equal(query('[data-collection-import-id]'),null);
});


test('saved collection confirmations focus context, Escape cancels without IPC and returns focus to the exact trigger',async t=>{
  const env=await environment(t);await env.ready();await click('[data-collection-list]');
  for(const kind of ['load','remove']) {
    const trigger=query(`[data-collection-${kind}="${ID}"]`);trigger.focus();await click(`[data-collection-${kind}="${ID}"]`);
    const group=query('[data-collection-pending]'),heading=group.querySelector('[data-confirmation-heading]');
    assert.equal(group.getAttribute('role'),'group');assert.equal(group.getAttribute('aria-labelledby'),heading.id);assert.equal(document.activeElement,heading);
    assert.equal(query('[data-collection-confirm]').checked,false);assert.equal(query('[data-collection-apply]').disabled,true);
    const tab=new dom.window.KeyboardEvent('keydown',{key:'Tab',bubbles:true,cancelable:true});heading.dispatchEvent(tab);assert.equal(tab.defaultPrevented,false,'non-modal group must not trap Tab');
    const escape=new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true});heading.dispatchEvent(escape);await runtime.tick();await Promise.resolve();
    assert.equal(escape.defaultPrevented,true);assert.equal(query('[data-collection-pending]'),null);assert.equal(document.activeElement,trigger);
  }
  assert.equal(env.calls.some(([cmd])=>['nova_modrinth_collection_load','nova_modrinth_collection_remove'].includes(cmd)),false);assert.deepEqual(rows(),[]);assert.equal(env.library.size,1);
});

test('import context receives focus, Escape cancels and editing outside the group does not steal focus',async t=>{
  const env=await environment(t);await env.ready();await exportPins();
  const trigger=query('[data-collection-import-preview]');trigger.focus();await click('[data-collection-import-preview]');
  assert.equal(document.activeElement,query('#collection-import-heading'));
  document.activeElement.dispatchEvent(new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));await runtime.tick();await Promise.resolve();
  assert.equal(query('[data-collection-import-id]'),null);assert.equal(document.activeElement,trigger);
  await click('[data-collection-import-preview]');
  const textarea=query('[data-collection-text]');textarea.focus();input(JSON.stringify(saved())+' ');await runtime.tick();await Promise.resolve();
  assert.equal(query('[data-collection-import-id]'),null);assert.equal(document.activeElement,textarea);
  assert.equal(env.calls.some(([cmd])=>cmd==='nova_modrinth_collection_import'),false);
});

test('Escape cannot dismiss an import prompt while its native action refresh is busy',async t=>{
  const holds={},env=await environment(t,{holds});await env.ready();await exportPins();
  const hold=deferred();holds.nova_pack_instances=hold;
  query('[data-collection-import-preview]').focus();query('[data-collection-import-preview]').click();
  await settle(()=>!!query('#collection-import-heading') && query('.shell').dataset.busy==='true','busy preview');
  const escape=new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true});query('#collection-import-heading').dispatchEvent(escape);await runtime.tick();
  assert.equal(escape.defaultPrevented,false);assert.ok(query('[data-collection-import-id]'));
  hold.resolve();delete holds.nova_pack_instances;await settle(()=>query('.shell').dataset.busy==='false');
  query('#collection-import-heading').dispatchEvent(new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));await runtime.tick();
  assert.equal(query('[data-collection-import-id]'),null);assert.equal(env.calls.some(([cmd])=>cmd==='nova_modrinth_collection_import'),false);
});

test('leaving a non-modal confirmation by navigation preserves the new keyboard focus',async t=>{
  const env=await environment(t);await env.ready();await click('[data-collection-list]');await click(`[data-collection-load="${ID}"]`);
  const navigation=query('[data-page="settings"]');navigation.focus();navigation.click();await runtime.tick();await Promise.resolve();
  assert.equal(query('[data-collection-pending]'),null);assert.equal(document.activeElement,navigation);
  assert.equal(env.calls.some(([cmd])=>cmd==='nova_modrinth_collection_load'),false);
});

test('failed confirmation falls back to main content instead of leaving focus on removed or disabled controls',async t=>{
  const env=await environment(t,{failures:{nova_modrinth_collection_load:'Fixture: pin missing'}});await env.ready();await click('[data-collection-list]');
  query(`[data-collection-load="${ID}"]`).focus();await confirmSaved();
  assert.match(query('[role="alert"]').textContent,/Fixture: pin missing/);assert.equal(query('[data-collection-pending]'),null);
  assert.equal(document.activeElement,query('#main-content'));assert.equal(query('.shell').dataset.busy,'false');assert.deepEqual(rows(),[]);
});


test('switching the open collection action resets approval and updates the keyboard return target',async t=>{
  const env=await environment(t);await env.ready();await click('[data-collection-list]');
  const load=query(`[data-collection-load="${ID}"]`);load.focus();await click(`[data-collection-load="${ID}"]`);await click('[data-collection-confirm]');
  const remove=query(`[data-collection-remove="${ID}"]`);remove.focus();await click(`[data-collection-remove="${ID}"]`);
  assert.equal(query('[data-collection-confirm]').checked,false);assert.equal(query('[data-collection-apply]').disabled,true);assert.equal(document.activeElement,query('#collection-action-heading'));
  assert.match(document.activeElement.textContent,/Nur gespeicherte Metadaten entfernen/);
  document.activeElement.dispatchEvent(new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));await runtime.tick();await Promise.resolve();
  assert.equal(document.activeElement,remove);assert.equal(env.library.size,1);assert.deepEqual(rows(),[]);
});
