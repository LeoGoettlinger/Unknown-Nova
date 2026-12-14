// IPC doubles only. Real native/API evidence is the separate opt-in CI step.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
const source = await readFile(new URL('../../crates/launcher/src/nova/collection-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', 'pin', `return (${source})(phase,pin);`);
const pin = {archive_path: '/isolated/modrinth-packs/selection-test.mrpack', pins: [
  {metadata: {project_id: 'AANobbMI', id: 'VersionS'}, source_sha256: 'a'.repeat(64)},
  {metadata: {project_id: 'YL57xq9U', id: 'VersionI'}, source_sha256: 'b'.repeat(64)},
]};
function environment(phase, issue = '') {
  let offline = phase === 'collection-restore', preparations = 0;
  const calls = [], reports = [];
  let saved=phase==='collection-restore' ? {schema:1,name:'Native saved pins',selections:pin.pins.map(p=>({project_id:p.metadata.project_id,version_id:p.metadata.id,source_sha256:p.source_sha256}))} : null;
  const preview = () => ({blocked: true, has_overrides: false, source_sha256: 'c'.repeat(64),
    files: pin.pins.map(p => ({file: `mr-${p.metadata.project_id}-${p.metadata.id}.jar`, downloadable: true, artifact: issue === 'jar' ? {} : null}))});
  const window = {__TAURI_INTERNALS__: {invoke: async (name, args) => {
    calls.push([name, args]);
    if (name === 'nova_status') return {data_path: '/isolated', account: null, installed: null, settings: {offline_mode: offline}};
    if (name === 'nova_modpack_status') return {pack: {mods: issue === 'active' && preparations ? [{}] : []}, files: []};
    if (name === 'nova_mrpack_preview') return preview();
    if (name === 'plugin:event|emit') { reports.push(args.payload); return; }
    if (name === 'nova_settings') { offline = args.value.offline_mode; return; }
    if(name==='nova_modrinth_collection_import_preview' || name==='nova_modrinth_collection_import') {
      if(args.text.length>16384) throw 'Too large';
      const snapshot=JSON.parse(args.text);
      if(snapshot.schema!==1 || !Array.isArray(snapshot.selections) || typeof snapshot.name!=='string' || Object.keys(snapshot).some(k=>!['schema','name','selections'].includes(k))) throw 'Invalid portable schema';
      if(name==='nova_modrinth_collection_import') {
        if(!args.confirmed || snapshot.name!=='Native saved pins' || args.expectedId!=='d'.repeat(64)) throw 'Stale/unconfirmed import';
        saved=structuredClone(snapshot);return 'd'.repeat(64);
      }
      return {id:'d'.repeat(64),snapshot};
    }
    if(name==='nova_modrinth_collection_list') return [{id:'0'.repeat(64),name:null,issue:'Damaged'},...(saved ? [{id:'d'.repeat(64),name:saved.name,count:2,issue:null}] : [])];
    if(name==='nova_modrinth_collection_save') {
      if(!args.confirmed || args.selections.length!==2 || new Set(args.selections.map(s=>s.project_id)).size!==2 || args.selections.some(s=>s.source_sha256.length!==64)) throw 'Invalid pins';
      saved={schema:1,name:args.name,selections:structuredClone(args.selections).sort((a,b)=>a.project_id.localeCompare(b.project_id))};return 'd'.repeat(64);
    }
    if(name==='nova_modrinth_collection_load') {if(args.id!=='d'.repeat(64) || !saved) throw 'Invalid snapshot';return structuredClone(saved);}
    if(name==='nova_modrinth_collection_remove') {if(!args.confirmed || args.id!=='d'.repeat(64) || !saved) throw 'Confirmation required';saved=null;return;}
    if (offline) { if (issue === 'offline') return; throw 'Offline-Modus aktiv'; }
    if (name === 'nova_modrinth_versions') {
      const p = pin.pins.find(p => args.projectId ? p.metadata.project_id===args.projectId : p.metadata.id === args.versionId);
      return {project_id: p.metadata.project_id, title: 'Fixture', license: 'LGPL', versions: [{version: p.metadata, source_sha256: issue === 'metadata' ? 'd'.repeat(64) : p.source_sha256}]};
    }
    if (name === 'nova_modrinth_prepare_set') {
      if (!args.consent) { if (issue === 'consent') return; throw 'Zustimmung erforderlich'; }
      const choices = args.selections;
      if (new Set(choices.map(c => c.project_id)).size !== choices.length) { if (issue === 'duplicate') return; throw 'Projekt doppelt'; }
      if (choices.some(c => c.source_sha256 !== pin.pins.find(p => p.metadata.project_id === c.project_id).source_sha256)) { if (issue === 'stale') return; throw 'Versionsmetadaten seit Auswahl verändert'; }
      if (choices.length === 1) { if (issue === 'missing') return; throw 'Erforderliche Abhängigkeit fehlt'; }
      preparations++;
      return {archive_path: pin.archive_path, managed_dependencies: [], preview: {...preview(), source_sha256: issue === 'repeat' && preparations > 1 ? 'e'.repeat(64) : 'c'.repeat(64)}};
    }
    throw `Unexpected command: ${name}`;
  }}};
  let visible=false,consented=false,shown=null,uiBusy=false;
  let listed=null,sessionRows=[],pending=null,confirmed=false,name='Meine Modrinth-Sammlung',portableText='',portablePreview=null,portableConfirmed=false;
  const textInput={get value(){return portableText;},set value(value){portableText=value;},dispatchEvent(){portablePreview=null;portableConfirmed=false;}};
  const run=async operation=>{uiBusy=true;try{await operation();}finally{uiBusy=false;}};
  const invoke=window.__TAURI_INTERNALS__.invoke;
  const uiButton=(click,disabled=false)=>({disabled,click(){if(!this.disabled) click();}});
  const healthyId='d'.repeat(64),badId='0'.repeat(64);
  const savedRow=id=>listed?.find(e=>e.id===id);

  const buttons=pin.pins.map(p=>({
    dataset:{projectSuggestion:p.metadata.project_id},
    get disabled(){return offline || !consented;},
    click(){
      if(this.disabled) return;
      uiBusy=true;
      window.__TAURI_INTERNALS__.invoke('nova_modrinth_versions',{projectId:p.metadata.project_id,versionId:null,consent:true}).then(value=>{shown=value;uiBusy=false;});
    },
  }));
  const consent={get checked(){return consented;},get disabled(){return offline;},click(){if(!this.disabled) consented=!consented;}};
  const document = {
    querySelector(selector){
      if(selector==='.shell') return {dataset:{ready:issue==='initializing' ? 'false' : 'true',busy:uiBusy ? 'true' : 'false'}};
      if(selector==='button[data-page="mods"]') return {click(){visible=true;}};
      if(selector==='input[data-modrinth-consent]') return visible ? consent : null;
      if(selector==='[data-modrinth-project]') return shown ? {dataset:{modrinthProject:shown.project_id,versionSelection:issue==='suggestion-selection' ? 'VersionS' : ''}} : null;
      if(selector==='[data-modrinth-license]') return shown ? {textContent:'License: LGPL'} : null;
      if(selector==='[data-collection-text]') return textInput;
      if(selector==='[data-collection-import-id]') return portablePreview ? {dataset:{collectionImportId:portablePreview.id}} : null;
      if(selector==='[data-collection-import-preview]') return uiButton(()=>run(async()=>{portableConfirmed=false;portablePreview=await invoke('nova_modrinth_collection_import_preview',{text:portableText});}),!portableText.trim());
      if(selector==='[data-collection-import-confirm]') return portablePreview ? {checked:portableConfirmed,disabled:false,click(){portableConfirmed=!portableConfirmed;}} : null;
      if(selector==='[data-collection-import-cancel]') return portablePreview ? uiButton(()=>{portablePreview=null;portableConfirmed=false;}) : null;
      if(selector==='[data-collection-import]') return portablePreview ? uiButton(()=>run(async()=>{
        const expectedId=portablePreview.id;portablePreview=null;portableConfirmed=false;
        await invoke('nova_modrinth_collection_import',{text:portableText,expectedId,confirmed:true});listed=await invoke('nova_modrinth_collection_list');
      }),!portableConfirmed) : null;
      const ex=selector.match(/^\[data-collection-export="(.*?)"\]$/);
      if(ex) return savedRow(ex[1]) ? uiButton(()=>run(async()=>{portablePreview=null;portableConfirmed=false;portableText=JSON.stringify(await invoke('nova_modrinth_collection_load',{id:ex[1]}),null,2);}),!!savedRow(ex[1]).issue) : null;
      if(selector==='[data-collection-save]') return uiButton(()=>run(async()=>{
        await invoke('nova_modrinth_collection_save',{name,selections:sessionRows,confirmed:true});listed=await invoke('nova_modrinth_collection_list');
      }),!sessionRows.length);
      if(selector==='[data-collection-list]') return uiButton(()=>run(async()=>{listed=await invoke('nova_modrinth_collection_list');}));
      if(selector==='[data-collection-prepare]') return {disabled:offline || !consented || !sessionRows.length};
      if(selector==='[data-collection-name]') return {value:name};
      if(selector==='[data-collection-pending]') return pending ? {dataset:{collectionPending:pending.kind}} : null;
      if(selector==='[data-collection-confirm]') return pending ? {checked:confirmed,disabled:false,click(){confirmed=!confirmed;}} : null;
      if(selector==='[data-collection-cancel]') return pending ? uiButton(()=>{pending=null;confirmed=false;}) : null;
      if(selector==='[data-collection-apply]') return pending ? uiButton(()=>run(async()=>{
        const {kind,id}=pending;pending=null;confirmed=false;
        if(kind==='load') {const snapshot=await invoke('nova_modrinth_collection_load',{id});sessionRows=structuredClone(snapshot.selections);name=snapshot.name;shown=null;if(issue==='saved-consent') consented=true;}
        else await invoke('nova_modrinth_collection_remove',{id,confirmed:true});
        listed=await invoke('nova_modrinth_collection_list');
      }),!confirmed) : null;
      let m=selector.match(/^\[data-saved-collection="(.*?)"\]$/);
      if(m) return savedRow(m[1]) ? {dataset:{savedIssue:String(!!savedRow(m[1]).issue)}} : null;
      m=selector.match(/^\[data-collection-(load|remove)="(.*?)"\]$/);
      if(m) {const [,kind,id]=m;return savedRow(id) ? uiButton(()=>{pending={kind,id};confirmed=issue==='saved-autoconfirm';},kind==='load' && !!savedRow(id).issue) : null;}
      m=selector.match(/^\[data-session-remove="(.*?)"\]$/);
      if(m) return uiButton(()=>{sessionRows=sessionRows.filter(s=>s.project_id!==m[1]);});
      const match=selector.match(/^\[data-project-suggestion="(.*?)"\]$/);if(match) return buttons.find(b=>b.dataset.projectSuggestion===match[1]);
      return null;
    },
    querySelectorAll(selector){
      if(selector==='[data-session-project]') return sessionRows.map(s=>({dataset:{sessionProject:s.project_id,sessionVersion:s.version_id,metadataPending:issue==='saved-metadata' ? 'false' : 'true'},textContent:'Nur gespeicherte Pins geladen; aktuelle Lizenz/Abhängigkeiten nicht geprüft.'}));
      if(selector==='[data-project-suggestion]') return visible ? buttons : [];
      if(selector==='input[data-modrinth-version]') return shown?.versions.map(v=>({dataset:{modrinthVersion:v.version.id},checked:issue==='suggestion-selection'})) || [];
      return [];
    },
    body: {innerText: issue === 'browser' ? 'Design-Vorschau im Browser' : 'Native'},
  };
  return {window, document, calls, reports};
}
test('native collection script prepares two explicit pins, navigates exact IDs and never installs/downloads/activates', async () => {
  const env = environment('collection-fetch'); await exercise(env.window, env.document, 'collection-fetch', pin);
  assert.equal(env.reports[0].error, undefined); assert.equal(env.reports[0].metadata_only, true);
  assert.ok(Object.values(env.reports[0].checks).every(value => value === true));
  assert.equal(env.calls.filter(([name]) => name === 'nova_modrinth_versions').length, 4);
  assert.ok(env.calls.filter(([name]) => name === 'nova_modrinth_versions').slice(2).every(([, args]) => args.projectId === null && args.versionId));
  assert.ok(!env.calls.some(([name]) => ['nova_mrpack_download', 'nova_play', 'nova_modpack_apply', 'nova_install'].includes(name)));
  await exercise(env.window, env.document, 'collection-fetch', pin); assert.equal(env.reports.length, 1);
});
test('collection script refuses invented consent/stale/missing/duplicate/repeat/metadata or empty-mod proof', async () => {
  for (const issue of ['consent', 'stale', 'missing', 'duplicate', 'repeat', 'metadata', 'active', 'jar', 'suggestion-selection']) {
    const env = environment('collection-fetch', issue); await exercise(env.window, env.document, 'collection-fetch', pin);
    assert.ok(env.reports[0].error, issue); assert.equal(env.reports[0].metadata_only, undefined);
  }
});
test('offline collection process previews unchanged archive and checks twelve gates without fresh API proof', async () => {
  const env = environment('collection-restore'); await exercise(env.window, env.document, 'collection-restore', pin);
  assert.equal(env.reports[0].error, undefined); assert.equal(env.reports[0].offline_commands_blocked, 12);
  assert.equal(env.reports[0].checks, null); assert.equal(env.reports[0].managed_dependencies, null);
});
test('collection offline test fails when a native network gate is unblocked', async () => {
  const env = environment('collection-restore', 'offline'); await exercise(env.window, env.document, 'collection-restore', pin);
  assert.match(env.reports[0].error, /offline gate failed/);
});
test('collection script never starts in browser preview or before initialization', async () => {
  for (const issue of ['browser', 'initializing']) {
    const env = environment('collection-fetch', issue); await exercise(env.window, env.document, 'collection-fetch', pin); assert.equal(env.calls.length, 0);
  }
});

test('suggestion UI script exercises production navigation and consent before project-specific queries, without auto-selection',async()=>{
  const env=environment('collection-fetch');await exercise(env.window,env.document,'collection-fetch',pin);
  assert.equal(env.reports[0].suggestions_ui.disabled_without_consent,true);
  assert.deepEqual(env.reports[0].suggestions_ui.results.map(r=>r.project_id),pin.pins.map(p=>p.metadata.project_id));
  assert.ok(env.reports[0].suggestions_ui.results.every(r=>r.selected_version===''));
});


test('saved collection DOM script requires cancel, explicit replacement and metadata-only removal in both processes',async()=>{
  for(const phase of ['collection-fetch','collection-restore']) {
    const env=environment(phase);await exercise(env.window,env.document,phase,pin);
    assert.equal(env.reports[0].error,undefined);
    const proof=env.reports[0].saved_collection_ui;
    assert.equal(proof.offline,phase==='collection-restore');
    assert.deepEqual(proof.session,pin.pins.map(p=>[p.metadata.project_id,p.metadata.id]));
    for(const [key,value] of Object.entries(proof)) if(!['session','offline'].includes(key)) assert.equal(value,true,key);
    assert.equal(env.calls.filter(([cmd])=>cmd==='nova_modrinth_collection_remove').length,3,'only denied native guard and two confirmed DOM removals');
  }
});


test('saved collection UI smoke rejects preselected confirmations, cached metadata claims and restored consent',async()=>{
  for(const issue of ['saved-autoconfirm','saved-metadata','saved-consent']) {
    const env=environment('collection-fetch',issue);await exercise(env.window,env.document,'collection-fetch',pin);
    assert.match(env.reports[0].error,/Confirmation preselected|invented fresh metadata|network permission/,issue);
    assert.equal(env.reports[0].saved_collection_ui,undefined);
  }
});


test('portable metadata DOM script exports, cancels, invalidates edits and confirms import without changing session',async()=>{
  for(const phase of ['collection-fetch','collection-restore']) {
    const env=environment(phase);await exercise(env.window,env.document,phase,pin);
    assert.equal(env.reports[0].error,undefined);
    const proof=env.reports[0].portable_collection_ui;
    assert.deepEqual(proof.session_before,[['YL57xq9U','VersionI']]);assert.deepEqual(proof.session_after,proof.session_before);
    assert.equal(proof.id,'d'.repeat(64));assert.equal(proof.offline,phase==='collection-restore');
    assert.deepEqual(proof.exported.selections,pin.pins.map(p=>({project_id:p.metadata.project_id,version_id:p.metadata.id,source_sha256:p.source_sha256})));
    for(const key of ['guards_checked','preview_only','cancelled','edit_invalidated','confirmation_required','metadata_only']) assert.equal(proof[key],true,key);
  }
});
