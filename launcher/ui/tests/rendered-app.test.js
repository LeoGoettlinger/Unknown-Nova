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
  for(const name of ['window','document','customElements','Node','Element','HTMLElement','HTMLInputElement','HTMLTextAreaElement','HTMLMediaElement','HTMLFormElement','HTMLSelectElement','HTMLOptionElement','SVGElement','ShadowRoot','Document','Text','Comment','Event','MouseEvent','MutationObserver','getComputedStyle','requestAnimationFrame','cancelAnimationFrame']) {
    Object.defineProperty(globalThis,name,{configurable:true,writable:true,value:typeof dom.window[name]==='function' && ['getComputedStyle','requestAnimationFrame','cancelAnimationFrame'].includes(name) ? dom.window[name].bind(dom.window) : dom.window[name]});
  }
  globalThis.ResizeObserver=class {observe(){} unobserve(){} disconnect(){}}; // jsdom has no layout engine.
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
async function environment(t,{target='26.2',holds={},failures={},account=null,packSources=null,packChoice=null,dependencyResult=null,contextResult=null,instanceCatalog={selected:null,entries:[],issues:[],archived:[],archive_issues:[],selection_error:null},modCatalog={directory:'/fixture/custom-mods/26.2',pack:{name:'Empty',mods:[]},files:[],library:[]}}={}) {
  const calls=[],library=new Map([[ID,saved()]]);
  runtime.mockIPC(async(command,args)=>{
    calls.push([command,structuredClone(args)]);
    if(holds[command]) await holds[command].promise;
    if(failures[command]) throw failures[command];
    if(command==='nova_status') return {minecraft:target,fabric_loader:target==='26.3'?'0.20.1':'0.19.3',modpacks_supported:target==='26.2',settings:{memory_mb:4096,java_path:'',auto_update:false,offline_mode:true},account,installed:null,self_update_configured:false};
    if(command==='nova_pack_instances') return structuredClone(instanceCatalog);
    if(command==='nova_restore_account' || command==='nova_play') return;
    if(command==='nova_modpack_status') return structuredClone(modCatalog);
    if(command==='nova_pack_instance_sources') {assert.ok(packSources);return structuredClone(packSources);}
    if(command==='nova_pack_instance_options_preview') {assert.ok(packChoice);return structuredClone(packChoice);}
    if(command==='nova_pack_instance_options_install') {assert.ok(packChoice);assert.equal(args.confirmed,true);assert.deepEqual(args.optionalFiles,packChoice.optional_files);return {id:packChoice.plan_sha256,name:'Data pack'};}
    if(command==='nova_instance_dependencies') {if(args.expectedInstanceId!==instanceCatalog.selected) throw 'Fixture: changed instance';assert.ok(contextResult);return structuredClone(contextResult);}
    if(command==='nova_modpack_dependencies') {assert.ok(dependencyResult,'dependency fixture required');return structuredClone(dependencyResult);}
    if(command==='nova_modpack_library_remove') {assert.equal(args.confirmed,true);assert.ok(modCatalog.library.some(entry=>entry.id===args.id));modCatalog.library=modCatalog.library.filter(entry=>entry.id!==args.id);return structuredClone(modCatalog);}
    if(command==='nova_pack_instance_archive' || command==='nova_pack_instance_restore') {
      assert.equal(args.confirmed,true);assert.notEqual(instanceCatalog.selected,args.id);
      const from=command.endsWith('_archive') ? 'entries' : 'archived',to=from==='entries' ? 'archived' : 'entries';
      const entry=instanceCatalog[from].find(entry=>entry.id===args.id);assert.ok(entry);assert.ok(!instanceCatalog[to].some(entry=>entry.id===args.id));
      instanceCatalog[from]=instanceCatalog[from].filter(entry=>entry.id!==args.id);instanceCatalog[to].push(entry);return;
    }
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
  const ready=async()=>{await settle(()=>query('.shell')?.dataset.ready==='true' && query('.shell')?.dataset.busy==='false','startup');await click('[data-page="mods"]');await settle(()=>query('[data-collection-list]') && query('.shell')?.dataset.busy==='false','mods initialized');};
  return {calls,library,ready,instanceCatalog,modCatalog};
}
async function confirmSaved(kind='load') {await click(`[data-collection-${kind}="${ID}"]`);assert.equal(query('[data-collection-apply]').disabled,true);await click('[data-collection-confirm]');await click('[data-collection-apply]');}
async function exportPins() {await click('[data-collection-list]');await click(`[data-collection-export="${ID}"]`);assert.deepEqual(JSON.parse(query('[data-collection-text]').value),saved());}

test('client-compiled startup blocks early actions and remembered offline mode makes no network IPC',async t=>{
  const hold=deferred(),env=await environment(t,{holds:{nova_restore_account:hold}});
  await settle(()=>env.calls.some(([command])=>command==='nova_restore_account'),'restore reached');
  assert.equal(query('.shell').dataset.ready,'false');
  assert.equal(query('[data-page="mods"]'),null); // LoadingScreen owns startup; no early mutation surface.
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
  assert.match(document.body.textContent,/Design-Vorschau im Browser/);assert.equal([...document.querySelectorAll('button')].find(b=>b.textContent==='Nova spielen').disabled,true);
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
    const tab=new dom.window.KeyboardEvent('keydown',{key:'Tab',bubbles:true,cancelable:true});heading.dispatchEvent(tab);assert.equal(tab.defaultPrevented,true,'outer settings modal contains keyboard focus');heading.focus();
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
  const navigation=[...document.querySelectorAll('button')].find(b=>b.textContent==='Allgemein');navigation.focus();navigation.click();await runtime.tick();await Promise.resolve();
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


const ARCHIVE_ID='d'.repeat(64);
const instanceFixture=()=>({selected:null,entries:[{id:ARCHIVE_ID,name:'World pack'}],archived:[],issues:[],archive_issues:[],selection_error:null});
const modFixture=()=>({directory:'/fixture/custom-mods/26.2',pack:{name:'Keep active',mods:[{file:'Keep.jar',size:7,sha256:'b'.repeat(64)}]},files:[{artifact:{file:'Keep.jar',size:7,sha256:'b'.repeat(64)},enabled:true,present:true,changed:false}],library:[{id:ARCHIVE_ID,name:'Old selection',mod_count:1,error:null}]});

test('instance archive and restore explain their scope first, cancel by Escape and never auto-select',async t=>{
  const env=await environment(t,{instanceCatalog:instanceFixture()});await env.ready();
  for(const kind of ['archive','restore']) {
    const selector=`[data-instance-${kind}="${ARCHIVE_ID}"]`,trigger=query(selector);trigger.focus();await click(selector);
    assert.equal(document.activeElement,query('#instance-archive-heading'));assert.equal(query('[data-instance-confirm]').checked,false);assert.equal(query('[data-instance-apply]').disabled,true);
    assert.match(query('[data-instance-pending]').textContent,/Welten bleiben erhalten/);
    query('#instance-archive-heading').dispatchEvent(new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));await runtime.tick();await Promise.resolve();
    assert.equal(query('[data-instance-pending]'),null);assert.equal(document.activeElement,trigger);
    const command=`nova_pack_instance_${kind}`;assert.equal(env.calls.filter(([cmd])=>cmd===command).length,0);
    await click(selector);await click('[data-instance-confirm]');await click('[data-instance-apply]');
    assert.equal(env.calls.filter(([cmd])=>cmd===command).length,1);assert.equal(env.instanceCatalog.selected,null);assert.equal(query('[data-instance-pending]'),null);
    assert.equal(document.activeElement,query('#main-content'));
  }
  assert.equal(env.instanceCatalog.entries.length,1);assert.equal(env.instanceCatalog.archived.length,0);
});

test('selected or unresolved instances keep archive controls disabled',async t=>{
  const catalog=instanceFixture();catalog.selected=ARCHIVE_ID;
  const env=await environment(t,{instanceCatalog:catalog});await env.ready();
  assert.equal(query(`[data-instance-archive="${ARCHIVE_ID}"]`).disabled,true);query(`[data-instance-archive="${ARCHIVE_ID}"]`).click();await runtime.tick();assert.equal(query('[data-instance-pending]'),null);
  catalog.selected=null;catalog.selection_error='Fixture: corrupt pointer';await click('[data-mods-refresh]');
  assert.equal(query(`[data-instance-archive="${ARCHIVE_ID}"]`).disabled,true);assert.equal(env.calls.some(([cmd])=>cmd==='nova_pack_instance_archive'),false);
});

test('failed archive retains catalog and worlds scope, clears approval and releases the UI gate',async t=>{
  const catalog=instanceFixture(),before=structuredClone(catalog);
  const env=await environment(t,{instanceCatalog:catalog,failures:{nova_pack_instance_archive:'Fixture: locked instance'}});await env.ready();
  await click(`[data-instance-archive="${ARCHIVE_ID}"]`);await click('[data-instance-confirm]');await click('[data-instance-apply]');
  assert.match(query('[role="alert"]').textContent,/Fixture: locked instance/);assert.deepEqual(catalog,before);assert.equal(query('[data-instance-pending]'),null);
  await click(`[data-instance-archive="${ARCHIVE_ID}"]`);assert.equal(query('[data-instance-confirm]').checked,false);assert.equal(query('[data-instance-apply]').disabled,true);
});

test('library metadata removal focuses its explanation, Escape cancels, explicit removal retains active files and pack',async t=>{
  const modCatalog=modFixture(),active=structuredClone(modCatalog.pack),files=structuredClone(modCatalog.files);
  const env=await environment(t,{modCatalog});await env.ready();
  const trigger=query(`[data-library-remove="${ARCHIVE_ID}"]`);trigger.focus();await click(`[data-library-remove="${ARCHIVE_ID}"]`);
  assert.equal(document.activeElement,query('#library-removal-heading'));assert.match(query('[data-library-pending]').textContent,/Aktive Auswahl, Mods, Einstellungen und Welten bleiben erhalten/);
  query('#library-removal-heading').dispatchEvent(new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));await runtime.tick();await Promise.resolve();
  assert.equal(query('[data-library-pending]'),null);assert.equal(document.activeElement,trigger);assert.equal(env.calls.some(([cmd])=>cmd==='nova_modpack_library_remove'),false);
  await click(`[data-library-remove="${ARCHIVE_ID}"]`);await click('[data-library-remove-apply]');
  assert.equal(modCatalog.library.length,0);assert.deepEqual(modCatalog.pack,active);assert.deepEqual(modCatalog.files,files);assert.equal(document.activeElement,query('#main-content'));
});

test('busy library removal ignores Escape until its explicit operation finishes',async t=>{
  const holds={},modCatalog=modFixture(),env=await environment(t,{holds,modCatalog});await env.ready();await click(`[data-library-remove="${ARCHIVE_ID}"]`);
  const hold=deferred();holds.nova_modpack_library_remove=hold;query('[data-library-remove-apply]').click();await runtime.tick();
  const escape=new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true});query('#library-removal-heading').dispatchEvent(escape);await runtime.tick();
  assert.equal(escape.defaultPrevented,false);assert.ok(query('[data-library-pending]'));assert.equal(modCatalog.library.length,1);assert.equal(query('[data-library-remove-cancel]').disabled,true);
  hold.resolve();delete holds.nova_modpack_library_remove;await settle(()=>query('.shell').dataset.busy==='false');assert.equal(modCatalog.library.length,0);
  assert.equal(env.calls.filter(([cmd])=>cmd==='nova_modpack_library_remove').length,1);
});

test('failed library removal stays recoverable by Escape without losing active metadata or files',async t=>{
  const modCatalog=modFixture(),before=structuredClone(modCatalog);
  const env=await environment(t,{modCatalog,failures:{nova_modpack_library_remove:'Fixture: metadata is read-only'}});await env.ready();
  const trigger=query(`[data-library-remove="${ARCHIVE_ID}"]`);trigger.focus();await click(`[data-library-remove="${ARCHIVE_ID}"]`);await click('[data-library-remove-apply]');
  assert.match(query('[role="alert"]').textContent,/Fixture: metadata is read-only/);assert.deepEqual(modCatalog,before);assert.equal(query('[data-library-remove-cancel]').disabled,false);
  query('#library-removal-heading').dispatchEvent(new dom.window.KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));await runtime.tick();await Promise.resolve();
  assert.equal(query('[data-library-pending]'),null);assert.equal(document.activeElement,trigger);assert.equal(env.calls.filter(([cmd])=>cmd==='nova_modpack_library_remove').length,1);
});


const dependencyFixture=()=>({scope:'saved_standard_selection',selection_sha256:'e'.repeat(64),pack_name:'Saved diagnostic pack',mods:[{file:'Keep.jar',id:'keep_mod',version:'1.0',aliases:[],nested_jars:1}],relations:[{file:'Keep.jar',kind:'depends',target:'absent_mod',requirements:['^1.0'],presence:'not_listed',provider_file:null,provider_version:null,version_match:'unknown',assessment:'unresolved'}],version_mismatches:0,declared_breaks:0,conflict_hints:0,unresolved:1});

test('offline dependency report is explicit, names the saved standard selection and never claims missing providers are compatible',async t=>{
  const modCatalog=modFixture(),before=structuredClone(modCatalog),env=await environment(t,{modCatalog,dependencyResult:dependencyFixture()});await env.ready();
  assert.equal(env.calls.some(([cmd])=>cmd==='nova_modpack_dependencies'),false);assert.equal(query('[data-dependency-report]'),null);
  // An unchecked draft must not be sent as a replacement selection.
  document.querySelector('.mod-row input').click();await runtime.tick();
  await click('[data-dependency-inspect]');assert.ok(query('[data-dependency-report]'));assert.match(query('[data-dependency-report]').textContent,/Saved diagnostic pack/);
  assert.match(query('[data-dependency-report]').textContent,/Keine Gesamtfreigabe/);assert.match(query('[data-dependency-assessment="unresolved"]').textContent,/Ungeklärt/);
  assert.match(query('[data-dependency-assessment="unresolved"]').textContent,/Nicht in oberster Zusatzmodauswahl aufgeführt/);assert.match(query('[data-dependency-summary]').textContent,/1 ungeklärte/);
  assert.deepEqual(modCatalog,before);assert.deepEqual(env.calls.filter(([cmd])=>cmd==='nova_modpack_dependencies'),[['nova_modpack_dependencies',{}]]);
  assert.ok(!env.calls.some(([cmd])=>/download|nova_modpack_apply|nova_play|nova_modrinth_versions/.test(cmd)));
});

test('dependency report is discarded by subsequent refresh rather than becoming lasting compatibility permission',async t=>{
  const env=await environment(t,{dependencyResult:dependencyFixture()});await env.ready();await click('[data-dependency-inspect]');assert.ok(query('[data-dependency-report]'));
  await click('[data-collection-list]');assert.equal(query('[data-dependency-report]'),null);
});

test('failed dependency diagnosis removes the old report, shows an error and releases the compiled UI gate',async t=>{
  const failures={},env=await environment(t,{failures,dependencyResult:dependencyFixture()});await env.ready();await click('[data-dependency-inspect]');
  failures.nova_modpack_dependencies='Fixture: changed JAR';await click('[data-dependency-inspect]');
  assert.equal(query('[data-dependency-report]'),null);assert.match(query('[role="alert"]').textContent,/Fixture: changed JAR/);assert.equal(query('[data-dependency-inspect]').disabled,false);
});

test('pending dependency diagnosis holds the action gate and never duplicates a request',async t=>{
  const holds={},env=await environment(t,{holds,dependencyResult:dependencyFixture()});await env.ready();
  const hold=deferred();holds.nova_modpack_dependencies=hold;query('[data-dependency-inspect]').click();await runtime.tick();
  assert.equal(query('[data-dependency-inspect]').disabled,true);query('[data-dependency-inspect]').click();assert.equal(query('[data-dependency-report]'),null);
  hold.resolve();delete holds.nova_modpack_dependencies;await settle(()=>!!query('[data-dependency-report]'));
  assert.equal(env.calls.filter(([cmd])=>cmd==='nova_modpack_dependencies').length,1);
});


const contextFixture=id=>({instance_id:id,context_sha256:'f'.repeat(64),report:{...dependencyFixture(),scope:'selected_game_selection',pack_name:'Isolated copied mods'}});

test('selected instance and saved standard diagnostics are separate explicit actions with visible pinned context',async t=>{
  const instanceCatalog=instanceFixture();instanceCatalog.selected=ARCHIVE_ID;
  const env=await environment(t,{instanceCatalog,dependencyResult:dependencyFixture(),contextResult:contextFixture(ARCHIVE_ID)});await env.ready();
  assert.equal(env.calls.some(([cmd])=>cmd==='nova_instance_dependencies'),false);await click('[data-instance-dependency-inspect]');
  assert.match(query('[data-dependency-scope]').textContent,new RegExp(ARCHIVE_ID));assert.match(query('[data-dependency-report]').textContent,/Isolated copied mods/);assert.equal(query('[data-dependency-context]').dataset.dependencyContext,'f'.repeat(64));
  assert.deepEqual(env.calls.filter(([cmd])=>cmd==='nova_instance_dependencies'),[['nova_instance_dependencies',{expectedInstanceId:ARCHIVE_ID}]]);
  await click('[data-dependency-inspect]');assert.match(query('[data-dependency-scope]').textContent,/unabhängig von Startauswahl/);assert.match(query('[data-dependency-report]').textContent,/Saved diagnostic pack/);assert.equal(query('[data-dependency-context]'),null);
  assert.equal(instanceCatalog.selected,ARCHIVE_ID);
});

test('invalid current selection disables selected diagnosis but explicit standard diagnosis remains available',async t=>{
  const instanceCatalog=instanceFixture();instanceCatalog.selection_error='Fixture: corrupt selected pointer';
  const env=await environment(t,{instanceCatalog,dependencyResult:dependencyFixture()});await env.ready();
  assert.equal(query('[data-instance-dependency-inspect]').disabled,true);query('[data-instance-dependency-inspect]').click();await runtime.tick();assert.equal(env.calls.some(([cmd])=>cmd==='nova_instance_dependencies'),false);
  await click('[data-dependency-inspect]');assert.ok(query('[data-dependency-report]'));assert.match(query('[data-dependency-scope]').textContent,/unabhängig von Startauswahl/);
});

test('selection changed during pending diagnosis produces an error and never falls back to standard',async t=>{
  const holds={},instanceCatalog=instanceFixture();instanceCatalog.selected=ARCHIVE_ID;
  const env=await environment(t,{holds,instanceCatalog,contextResult:contextFixture(ARCHIVE_ID)});await env.ready();
  const hold=deferred();holds.nova_instance_dependencies=hold;query('[data-instance-dependency-inspect]').click();await runtime.tick();
  instanceCatalog.selected=null;hold.resolve();delete holds.nova_instance_dependencies;await settle(()=>query('.shell').dataset.busy==='false');
  assert.equal(query('[data-dependency-report]'),null);assert.match(query('[role="alert"]').textContent,/changed instance/);assert.equal(env.calls.some(([cmd])=>cmd==='nova_modpack_dependencies'),false);
});

test('a returned report for another instance cannot replace the explicitly requested context',async t=>{
  const instanceCatalog=instanceFixture();instanceCatalog.selected=ARCHIVE_ID;
  const env=await environment(t,{instanceCatalog,contextResult:contextFixture('a'.repeat(64))});await env.ready();await click('[data-instance-dependency-inspect]');
  assert.equal(query('[data-dependency-report]'),null);assert.match(query('[role="alert"]').textContent,/nicht sicher zur angezeigten Spielinstanz/);assert.equal(instanceCatalog.selected,ARCHIVE_ID);
});


test('a valid native result is discarded if the final catalog refresh observes a changed selection',async t=>{
  const holds={},instanceCatalog=instanceFixture();instanceCatalog.selected=ARCHIVE_ID;
  const env=await environment(t,{holds,instanceCatalog,contextResult:contextFixture(ARCHIVE_ID)});await env.ready();
  const hold=deferred();holds.nova_status=hold;query('[data-instance-dependency-inspect]').click();
  await settle(()=>env.calls.some(([cmd])=>cmd==='nova_instance_dependencies'));
  instanceCatalog.selected=null;hold.resolve();delete holds.nova_status;await settle(()=>query('.shell').dataset.busy==='false');
  assert.equal(query('[data-dependency-report]'),null);assert.match(query('[role="alert"]').textContent,/nicht sicher zur angezeigten Spielinstanz/);
});


test('stable Fabric range help names zero-major caret and tilde semantics without claiming npm or full support',async t=>{
  const env=await environment(t);await env.ready();
  const panel=query('[data-dependency-inspect]').closest('section');
  assert.match(panel.textContent,/gleiche Majorversion, auch bei 0/);assert.match(panel.textContent,/~1 bedeutet ~1.0/);
  assert.match(panel.textContent,/a.x \/ a.b.x/);assert.match(panel.textContent,/1.2.3.x/);assert.match(panel.textContent,/nicht npm-SemVer/);
  assert.equal(env.calls.some(([cmd])=>cmd.includes('dependencies')),false);
});

test('supported range syntax does not turn an advisory mismatch into a hard launch block',async t=>{
  const report=dependencyFixture();report.relations=[{file:'Keep.jar',kind:'recommends',target:'java',requirements:['~25.1'],presence:'target_runtime',provider_file:null,provider_version:'25',version_match:'does_not_match',assessment:'advisory'}];report.unresolved=0;
  const env=await environment(t,{dependencyResult:report});await env.ready();await click('[data-dependency-inspect]');
  assert.match(query('[data-dependency-assessment="advisory"]').textContent,/Optionaler Hinweis/);assert.match(query('[data-dependency-assessment="advisory"]').textContent,/~25.1/);
  assert.match(query('[data-dependency-summary]').textContent,/0 Versionsabweichungen/);assert.equal(env.calls.some(([cmd])=>cmd==='nova_play' || cmd.includes('download')),false);
});


test('prerelease report keeps the full original version and stable mismatch visible without launch actions',async t=>{
  const report=dependencyFixture();report.mods[0].version='1.0-rc.2+build.7';report.unresolved=0;report.version_mismatches=1;
  report.relations=[{file:'Keep.jar',kind:'depends',target:'keep_mod',requirements:['>=1.0'],presence:'selected',provider_file:'Keep.jar',provider_version:'1.0-rc.2+build.7',version_match:'does_not_match',assessment:'version_mismatch'}];
  const env=await environment(t,{dependencyResult:report});await env.ready();await click('[data-dependency-inspect]');
  assert.match(query('[data-dependency-report]').textContent,/1.0-rc.2\+build.7/);assert.match(query('[data-dependency-assessment="version_mismatch"]').textContent,/Versionsabweichung/);
  assert.match(query('[data-dependency-summary]').textContent,/1 Versionsabweichungen/);assert.equal(env.calls.some(([cmd])=>cmd==='nova_play' || cmd.includes('download') || cmd==='nova_modpack_apply'),false);
});

test('suffix help explains ignored build precedence and explicit unknown identifier boundaries',async t=>{
  const env=await environment(t);await env.ready();const panel=query('[data-dependency-inspect]').closest('section');
  assert.match(panel.textContent,/Buildkennungen beeinflussen die Reihenfolge nicht/);assert.match(panel.textContent,/16 Kennungsteile à 32 Zeichen/);assert.match(panel.textContent,/führenden Nullen/);assert.match(panel.textContent,/Wildcard-Suffixkombinationen/);
  assert.equal(env.calls.some(([cmd])=>cmd.includes('dependencies')),false);
});


test('failed game IPC preserves static advice and original exit status, escapes markup and never repairs automatically',async t=>{
  const diagnostic='Startfehler-Hinweise (Ausgabeindikatoren, keine gesicherte Ursache; nichts automatisch verändert): [graphics_initialization] Grafikinitialisierung prüfen: Grafiktreiber prüfen. Process exited unsuccessfully: signal: 6 (SIGABRT). <img src=x onerror=alert(1)>';
  const failures={nova_play:diagnostic};
  const env=await environment(t,{account:{name:'Local_Nova',microsoft:false},failures});await env.ready();await click('[aria-label="Einstellungen schließen"]');
  await click('.launch');await settle(()=>query('[role="alert"]')?.textContent.includes('SIGABRT'),'failure visible');
  assert.equal(query('[role="alert"]').textContent,diagnostic);assert.equal(query('[role="alert"] img'),null);
  await settle(()=>!!document.querySelector('[aria-label="Startprotokoll"]'),'native failure log view');assert.match(document.body.textContent,/SIGABRT/);
  assert.equal(query('.shell').dataset.busy,'false');
  assert.ok(!env.calls.some(([command])=>/repair|download|modpack_apply|settings_save|nova_install/.test(command)));
  delete failures.nova_play;await click('.log .button-hide');assert.equal([...document.querySelectorAll('button')].find(b=>b.textContent==='Nova spielen').disabled,false);await click('.launch');
  await settle(()=>query('.shell').dataset.busy==='false','explicit retry finished');assert.equal(query('[role="alert"]'),null);
  assert.equal(env.calls.filter(([command])=>command==='nova_play').length,2);
});

test('unknown failed game is shown verbatim without inventing a known cause',async t=>{
  const env=await environment(t,{account:{name:'Local_Nova',microsoft:false},failures:{nova_play:'Process exited unsuccessfully: exit code: 7.'}});await env.ready();await click('[aria-label="Einstellungen schließen"]');await click('.launch');
  await settle(()=>query('[role="alert"]')?.textContent.includes('exit code: 7'),'unknown failure visible');
  assert.equal(query('[role="alert"]').textContent,'Process exited unsuccessfully: exit code: 7.');
  assert.ok(!query('[role="alert"]').textContent.includes('graphics_initialization'));assert.equal(env.calls.filter(([cmd])=>cmd==='nova_play').length,1);
});

for (const [label,diagnostic] of [
  ['settings','Einstellungen nicht lesbar: Lokale Datei ist keine reguläre Datei'],
  ['installed pointer','Installationszeiger nicht lesbar: Lokale Datei überschreitet die erlaubte Größe'],
]) test(`startup ${label} error stays visible without account restore, network or automatic replacement`,async t=>{
  const env=await environment(t,{failures:{nova_status:diagnostic}});
  await settle(()=>query('.shell')?.dataset.ready==='true','startup error handled');
  assert.equal(query('[role="alert"]').textContent,diagnostic);
  assert.equal([...document.querySelectorAll('button')].find(b=>b.textContent==='Nova spielen').disabled,true);
  assert.deepEqual(env.calls.map(([command])=>command),['nova_status']);
});

test('corrupt profile restore does not invent an account or silently overwrite stored preferences',async t=>{
  const diagnostic='Lokale Datei ist keine reguläre Datei';
  const env=await environment(t,{failures:{nova_restore_account:diagnostic}});await settle(()=>query('.shell')?.dataset.ready==='true' && query('.shell')?.dataset.busy==='false','profile failure handled');
  assert.equal(query('[role="alert"]').textContent,diagnostic);assert.equal([...document.querySelectorAll('button')].find(b=>b.textContent==='Nova spielen').disabled,true);
  assert.equal(env.calls.filter(([command])=>command==='nova_restore_account').length,1);
  assert.ok(!env.calls.some(([command])=>/nova_login|nova_offline|nova_logout|nova_settings|nova_play|nova_latest|nova_install/.test(command)));
});


test('rendered index ZIP optional choice stays separate from plan confirmation and never auto-downloads or selects',async t=>{
  const packSources={overrides:{source_sha256:'a'.repeat(64),files:[],name:'Data pack'},mods:{files:[],data_files:[{file:'resourcepacks/Pack.zip',required:true,artifact:{file:'resourcepacks/Pack.zip'},download_size:22},{file:'shaderpacks/Shader.zip',required:false,artifact:{file:'shaderpacks/Shader.zip'},download_size:22}]}};
  const packChoice={optional_files:['shaderpacks/Shader.zip'],plan_sha256:'b'.repeat(64),plan:{overrides:packSources.overrides,pack:{name:'Data pack',mods:[]},data_files:[{},{}]}};
  const env=await environment(t,{packSources,packChoice});await env.ready();
  const path=query('input[placeholder="Vollständigen lokalen Archivpfad eingeben"]');path.value='/fixture/data.mrpack';path.dispatchEvent(new dom.window.Event('input',{bubbles:true}));await runtime.tick();
  await click('[data-instance-inspect]');assert.equal(query('[data-instance-option="shaderpacks/Shader.zip"]').checked,false);
  assert.ok(query('[data-instance-data="resourcepacks/Pack.zip"]').textContent.includes('Erforderlich'));
  await click('[data-instance-option="shaderpacks/Shader.zip"]');await click('[data-instance-plan]');assert.equal(query('[data-instance-install]').disabled,true);
  const preview=env.calls.find(([cmd])=>cmd==='nova_pack_instance_options_preview');assert.deepEqual(preview[1].optionalFiles,['shaderpacks/Shader.zip']);
  await click('[data-instance-confirm]');await click('[data-instance-install]');
  assert.equal(env.calls.filter(([cmd])=>cmd==='nova_pack_instance_options_install').length,1);
  assert.ok(!env.calls.some(([cmd])=>/download|nova_play|nova_pack_instance_select/.test(cmd)));
});

test('rendered offline ZIP sources can be inspected but cannot obtain network consent or download',async t=>{
  const packSources={overrides:{source_sha256:'a'.repeat(64),files:[],name:'Missing ZIP'},mods:{files:[],data_files:[{file:'resourcepacks/Pack.zip',required:true,artifact:null,downloadable:true,download_size:22,download_origin:'https://cdn.modrinth.com'}]}};
  const env=await environment(t,{packSources});await env.ready();const path=query('input[placeholder="Vollständigen lokalen Archivpfad eingeben"]');path.value='/fixture/data.mrpack';path.dispatchEvent(new dom.window.Event('input',{bubbles:true}));await runtime.tick();await click('[data-instance-inspect]');
  await click('[data-instance-download="resourcepacks/Pack.zip"]');assert.equal(query('[data-instance-network]').disabled,true);assert.equal(query('[data-instance-fetch]').disabled,true);
  assert.ok(!env.calls.some(([cmd])=>/download|options_install|nova_play/.test(cmd)));
});


test('client-compiled 26.3 workspace shows exact target and never requests 26.2 pack catalog',async t=>{
  const env=await environment(t,{target:'26.3',account:{name:'Fixture',microsoft:false}});
  await settle(()=>query('.shell')?.dataset.ready==='true' && query('.shell')?.dataset.busy==='false');
  assert.match(query('[data-target-scope]').textContent,/26.3/);
  assert.equal(query('[data-page="mods"]').disabled,true);
  assert.ok(!env.calls.some(([command])=>command==='nova_pack_instances' || command==='nova_modpack_status'));
  await click('[aria-label="Konten und Einstellungen"]');
  [...document.querySelectorAll('button')].find(b=>b.textContent==='Minecraft').click();await runtime.tick();
  assert.match(query('[data-target-workspace]').textContent,/--minecraft-target=26.3/);
  assert.match(query('[data-target-workspace]').textContent,/Keine Weltmigration/);
});


test('actual upstream settings tabs work without the discarded Nova sidebar or Inject IPC',async t=>{
  const env=await environment(t,{account:{name:'Fixture',microsoft:false}});await env.ready();
  assert.equal(document.querySelector('aside'),null);
  for(const title of ['Allgemein','Minecraft','Nova-Client','Konto','Instanzen','Mods & Modpacks']) {
    const tab=[...document.querySelectorAll('button')].find(b=>b.textContent===title);assert.ok(tab,title);if(!tab.disabled){tab.click();await runtime.tick();await settle(()=>query('.shell')?.dataset.busy==='false');}
  }
  assert.equal(query('[data-page="inject"]'),null);assert.ok(!env.calls.some(([name])=>name==='nova_minecraft_processes'));
});
