// These are script contract tests with a simulated IPC transport, NOT native GUI acceptance.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { createHash } from 'node:crypto';
const source = await readFile(new URL('../../crates/launcher/src/nova/native-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', `return (${source})(phase);`);

function environment(settings, options = {}) {
  const calls = [], reports = [];
  const artifact = file => ({file, sha256: 'a'.repeat(64), size: 100});
  const extra = artifact('Smoke-Extra.jar'), protectedMod = artifact('Protected.jar');
  let pack = {schema: 1, name: 'Meine Nova-Mods', minecraft: '26.2', loader: 'fabric', mods: settings.memory_mb === 4096 ? [] : [extra]};
  const profile = options.profile || {selection: {kind: 'none'}};
  pack = profile.pack || pack;
  if (settings.memory_mb !== 4096 && profile.instanceInstalled === undefined) { profile.instanceInstalled = true; profile.instanceSelected = 'e'.repeat(64); profile.optionalInstalled = settings.memory_mb!==6144; profile.optionalArchived = settings.memory_mb===6144; profile.plainInstalled = true; }
  if (settings.memory_mb === 4096) profile.instanceCorrupt = true;
  if (settings.memory_mb === 6144) profile.instanceSelected = '0'.repeat(64);
  const library = profile.library ||= new Map();
  const catalog = () => ({pack, library: [...library].map(([id, value]) => ({id, name: value.name, mod_count: value.mods.length, active: JSON.stringify(pack) === JSON.stringify(value), error: null})), files: [extra, protectedMod].map(artifact => ({artifact, present: true, changed: false, enabled: pack.mods.some(m => m.file === artifact.file)}))});
  let account = profile.selection.kind === 'offline' ? {name: profile.selection.name, microsoft: false} : null;
  const window = {__TAURI_INTERNALS__: {invoke: async (command, args) => {
    calls.push(command);
    if (command === 'nova_modrinth_local') return [];
    if (command.startsWith('nova_modrinth_')) throw 'Offline-Modus aktiv';
    if (command === 'nova_status') return {data_path: '/isolated-test', account, installed: null,
      settings: {...settings, offline_mode: options.cli || settings.offline_mode}};
    if (command === 'nova_modpack_status') return catalog();
    if(command==='nova_modpack_dependencies') {const nonempty=pack.mods.length>0;return {scope:'saved_standard_selection',mods:nonempty ? [{}] : [],relations:nonempty ? Array(12).fill({}) : [],version_mismatches:nonempty ? 1 : 0,declared_breaks:nonempty ? 1 : 0,conflict_hints:nonempty ? 1 : 0,unresolved:nonempty ? 2 : 0};}
    if(command==='nova_instance_dependencies') {
      if(args.expectedInstanceId!==(profile.instanceSelected ?? null) || profile.instanceCorrupt || args.expectedInstanceId==='0'.repeat(64)) throw 'Changed/invalid selection';
      const optional=profile.instanceSelected==='f'.repeat(64),nonempty=optional || pack.mods.length>0;
      return {instance_id:profile.instanceSelected ?? null,context_sha256:(optional ? 'b' : 'c').repeat(64),report:{scope:'selected_game_selection',pack_name:optional ? 'Native Optional Pack' : pack.name,mods:Array(optional ? 2 : nonempty ? 1 : 0).fill({})}};
    }
    const overridePreview = {source_sha256: 'd'.repeat(64), client_replacements: 1, server_files: 1, files: [{source: 'client-overrides/config/test.json'}]};
    if (command === 'nova_mrpack_overrides_preview') {
      if (!args.archivePath.endsWith('/import-overrides.mrpack')) throw 'Invalid override archive';
      return options.overrideIssue === 'precedence' ? {...overridePreview, client_replacements: 0} : overridePreview;
    }
    if (command === 'nova_mrpack_overrides_prepare') {
      if (args.archivePath.endsWith('import-plain.mrpack')) throw 'No client data';
      if (!args.confirmed && options.overrideIssue !== 'confirmation') throw 'Confirmation required';
      if (args.sourceSha256 !== 'd'.repeat(64) && options.overrideIssue !== 'stale') throw 'Changed payload';
      return {directory: '/isolated-test/pack-preparations/'+(options.overrideIssue === 'repeat' ? String(calls.length) : 'd'.repeat(64)), preview: overridePreview};
    }
    const instancePlan = {schema: 1, overrides: overridePreview, pack: {name: 'Native Smoke Pack', mods: [extra]}};
    const entry = {id: 'e'.repeat(64), name: 'Native Smoke Pack', directory: '/isolated-test/pack-instances/'+'e'.repeat(64)+'/game'};
    if (command === 'nova_pack_instance_sources' && args.archivePath.endsWith('import-plain.mrpack')) return {overrides:{...overridePreview,files:[]},mods:{has_overrides:false,source_sha256:'c'.repeat(64)}};
    if (command === 'nova_pack_instance_sources') return {overrides: overridePreview, mods: {has_overrides: true, files: [{file: extra.file}, {file: 'Optional.jar'}]}};
    if (command === 'nova_pack_instance_preview') return options.instanceIssue === 'required' ? {...instancePlan, pack: {...instancePlan.pack, mods: []}} : instancePlan;
    if (command === 'nova_pack_instances') return {archive_issues:[],archived:profile.optionalArchived ? [{id:'f'.repeat(64),name:'Native Optional Pack',directory:'/isolated-test/archived-pack-instances/'+'f'.repeat(64)+'/game'}] : [],selection_error: options.recoveryIssue==='silent' ? null : profile.instanceCorrupt ? 'Invalid pointer' : profile.instanceSelected==='0'.repeat(64) ? 'Missing pack' : null, issues:options.recoveryIssue==='hidden' ? [] : [{id:'0'.repeat(64),message:'Incomplete instance'}], selected: profile.instanceCorrupt ? null : profile.instanceSelected ?? null, entries: [...(profile.instanceInstalled ? [entry] : []), ...(profile.optionalInstalled ? [{id:'f'.repeat(64),name:'Native Optional Pack'}] : []),...(profile.plainInstalled ? [{id:'8'.repeat(64),name:'Native Plain Pack'}] : [])]};
    if (command === 'nova_pack_instance_archive') {
      if (!args.confirmed || args.id!=='f'.repeat(64) || !profile.optionalInstalled || profile.instanceSelected===args.id) throw 'Cannot archive';
      profile.optionalInstalled=false;profile.optionalArchived=true;
      return {id:args.id,name:'Native Optional Pack',directory:'/isolated-test/archived-pack-instances/'+args.id+'/game'};
    }
    if (command === 'nova_pack_instance_restore') {
      if (!args.confirmed || args.id!=='f'.repeat(64) || !profile.optionalArchived || profile.optionalInstalled) throw 'Cannot restore';
      profile.optionalArchived=false;profile.optionalInstalled=true;return;
    }
    if (command === 'nova_pack_instance_select') {
      if (args.id !== null && args.id !== entry.id && !(args.id === 'f'.repeat(64) && profile.optionalInstalled) && args.id !== '8'.repeat(64) && options.instanceIssue !== 'selection') throw 'Invalid ID';
      if (options.recoveryIssue!=='reset') profile.instanceCorrupt=false;
      profile.instanceSelected = args.id; return;
    }
    if (command === 'nova_pack_instance_install') {
      if ((!args.confirmed && options.instanceIssue !== 'consent') || (args.sourceSha256 !== overridePreview.source_sha256 && options.instanceIssue !== 'stale') || (profile.instanceInstalled && options.instanceIssue !== 'overwrite')) throw 'Install rejected';
      profile.instanceInstalled = true; if (options.instanceIssue === 'implicit') profile.instanceSelected = entry.id; return entry;
    }
    if (command === 'nova_pack_instance_options_preview' && args.archivePath.endsWith('import-plain.mrpack')) return {plan_sha256:'8'.repeat(64),optional_files:[],plan:{schema:1,overrides:{...overridePreview,files:[]},pack:{name:'Native Plain Pack',mods:[extra]}}};
    if (command === 'nova_pack_instance_options_install' && args.archivePath.endsWith('import-plain.mrpack')) {
      if (!args.confirmed || args.sourceSha256!==overridePreview.source_sha256 || args.planSha256!=='8'.repeat(64) || profile.plainInstalled) throw 'Plain install rejected';
      profile.plainInstalled=true;return {id:'8'.repeat(64),name:'Native Plain Pack'};
    }
    if (command === 'nova_pack_instance_options_preview') {
      if (new Set(args.optionalFiles).size!==args.optionalFiles.length || args.optionalFiles.some(n => !['Optional-Local.jar','Protected.jar','shaderpacks/Native-Shaders.zip'].includes(n))) throw 'Invalid/missing optional selection';
      const chosen=args.optionalFiles.length > 0;
      return {optional_files:args.optionalFiles,plan_sha256:(chosen ? 'f' : 'a').repeat(64),plan:{schema:1,overrides:overridePreview,data_files:Array(args.optionalFiles.includes('shaderpacks/Native-Shaders.zip') ? 2 : 1).fill({}),pack:{name:'Native Optional Pack',mods:chosen || options.optionalIssue === 'default' ? [extra,artifact(args.optionalFiles[0] || 'Optional-Local.jar')] : [extra]}}};
    }
    if (command === 'nova_pack_instance_options_install') {
      if (args.optionalFiles.includes('Protected.jar')) throw 'Protected Fabric identity';
      if ((!args.confirmed && options.optionalIssue !== 'confirmation') || args.sourceSha256 !== overridePreview.source_sha256 || (args.planSha256 !== 'f'.repeat(64) && options.optionalIssue !== 'pin') || (args.optionalFiles.length !== 2 && options.optionalIssue !== 'selection') || (profile.optionalInstalled && options.optionalIssue !== 'overwrite')) throw 'Install rejected';
      profile.optionalInstalled=true;
      if (options.optionalIssue === 'implicit') profile.instanceSelected='f'.repeat(64);
      return {id:'f'.repeat(64),name:'Native Optional Pack'};
    }
    if (command === 'nova_mrpack_preview') {
      if (args.archivePath.endsWith('/import-overrides.mrpack')) return {blocked: options.mrpackIssue !== 'overrides'};
      if (!args.archivePath.endsWith('/import-valid.mrpack')) throw 'Invalid archive';
      const result = {name: 'Native Smoke Pack', source_sha256: 'c'.repeat(64), blocked: false, server_only: 1,
        files: [{file: extra.file, required: true, artifact: extra}, {file: 'Optional.jar', required: false, artifact: null}]};
      if (options.mrpackIssue === 'implicit') pack = profile.pack = {...pack, name: result.name, mods: [extra]};
      if (options.mrpackIssue === 'hash') result.files[0].artifact = {...extra, sha256: '0'.repeat(64)};
      return result;
    }

    if (command === 'nova_mrpack_download') {
      if (options.cli || settings.offline_mode) {
        if (options.allowNetworkCommand) return null;
        throw 'Offline-Modus aktiv';
      }
      if (!args.consent) throw 'Zustimmung erforderlich';
      if (args.sourceSha256 !== 'c'.repeat(64)) throw 'Archiv verändert';
      if (args.files[0] === 'Smoke-Extra.jar') throw 'Datei bereits vorhanden';
      if (args.files[0].startsWith('../')) throw 'Moddateiname ungültig';
      throw 'No test download transport';
    }
    if (command === 'nova_modpack_library_save') {
      if (options.libraryIssue === 'duplicate') library.set(String(library.size), structuredClone(pack));
      else library.set(createHash('sha256').update(JSON.stringify(pack)).digest('hex'), structuredClone(pack));
      return catalog();
    }
    if (command === 'nova_modpack_library_remove') {
      if (!args.confirmed && options.libraryIssue !== 'confirmation') throw 'Confirmation required';
      if (!library.has(args.id)) throw 'Invalid ID';
      library.delete(args.id);
      if (options.libraryIssue === 'delete-active') pack = {...pack, mods: []};
      return catalog();
    }
    if (command === 'nova_modpack_library_load' || command === 'nova_modpack_library_export') {
      if (!library.has(args.id)) throw 'Invalid ID';
      if (command === 'nova_modpack_library_export') return JSON.stringify(library.get(args.id));
      pack = profile.pack = structuredClone(library.get(args.id)); return catalog();
    }
    if (command === 'nova_modpack_apply') {
      const value = JSON.parse(args.manifest);
      if (value.mods.some(m => m.file !== extra.file || m.sha256 !== extra.sha256)) throw 'Invalid modpack';
      pack = profile.pack = value; return catalog();
    }
    if (command === 'nova_settings') {
      const value = args.value;
      if (value.memory_mb < 2048 || /[\n\r\0]/.test(value.java_path)) throw 'Invalid settings';
      Object.assign(settings, value); return;
    }
    if (command === 'nova_offline_profile') {
      if (!/^[A-Za-z0-9_]{3,16}$/.test(args.name)) throw 'Invalid name';
      account = {name: args.name, microsoft: false};
      profile.selection = args.remember ? {kind: 'offline', name: args.name} : {kind: 'none'};
      return account;
    }
    if (command === 'nova_logout') { profile.selection = {kind: 'none'}; account = null; return; }
    if (command === 'nova_minecraft_processes') {
      if (options.processScan === 'available') return [];
      throw options.processScan === 'offline' ? 'Offline-Modus aktiv' : 'Command nova_minecraft_processes not found';
    }
    if (command === 'plugin:event|emit') { reports.push(args.payload); return; }
    if (!options.allowNetworkCommand && (options.cli || settings.offline_mode)) throw 'Offline-Modus aktiv';
    return null;
  }}};
  const document = {body: {innerText: options.preview ? 'Design-Vorschau im Browser' : 'DEIN CLIENT. DEINE INSTANZ.'},
    querySelector: selector => selector === '[data-page="inject"]' ? (options.injectNavigation ? {} : null) : ({dataset: {ready: options.ready === false ? 'false' : 'true'}})};
  return {window, document, calls, reports};
}

test('smoke script verifies fresh writes, restart restoration and non-persistent CLI override', async () => {
  const settings = {memory_mb: 4096, java_path: '', auto_update: true, offline_mode: false};
  const profile = {selection: {kind: 'none'}};
  for (const phase of ['fresh', 'restore', 'cli']) {
    const env = environment(settings, {cli: phase === 'cli', profile});
    await exercise(env.window, env.document, phase);
    assert.equal(env.reports.length, 1);
    assert.equal(env.reports[0].error, undefined);
    assert.equal(env.reports[0].offline_commands_blocked, 12);
    assert.equal(env.reports[0].removed_process_scan_checked, true);
    assert.equal(env.reports[0].library_checked, true);
    assert.equal(env.reports[0].mrpack_checked, true);
    assert.equal(env.reports[0].invalid_settings_rejected, phase === 'fresh' ? 2 : 0);
    assert.equal(settings.memory_mb, phase === 'fresh' ? 6144 : 7168);
    assert.equal(settings.offline_mode, phase === 'fresh');
    await exercise(env.window, env.document, phase);
    assert.equal(env.reports.length, 1, 'must not rerun mutation checks in same window');
  }
});

test('smoke reports failure when a native offline command is not blocked', async () => {
  const env = environment({memory_mb: 7168, java_path: '', offline_mode: false}, {cli: true, allowNetworkCommand: true});
  await exercise(env.window, env.document, 'cli');
  assert.match(env.reports[0].error, /Online command not rejected/);
  assert.equal(env.reports[0].status, undefined);
});

test('smoke refuses a browser preview or a still-initializing UI', async () => {
  for (const options of [{preview: true}, {ready: false}]) {
    const env = environment({}, options);
    await exercise(env.window, env.document, 'fresh');
    assert.equal(env.calls.length, 0);
  }
});

// Negative IPC doubles ensure the script cannot silently skip the library checks.
test('smoke catches duplicate snapshots and missing removal confirmation', async () => {
  for (const libraryIssue of ['duplicate', 'confirmation']) {
    const env = environment({memory_mb: 4096, java_path: '', offline_mode: false}, {libraryIssue});
    await exercise(env.window, env.document, 'fresh');
    assert.match(env.reports[0].error, libraryIssue === 'duplicate' ? /more than once/ : /Unsafe library operation/);
    assert.equal(env.reports[0].library_checked, undefined);
  }
});
test('smoke catches library deletion affecting the active selection', async () => {
  const settings = {memory_mb: 4096, java_path: '', offline_mode: false};
  const profile = {selection: {kind: 'none'}};
  for (const phase of ['fresh', 'restore', 'cli']) {
    const env = environment(settings, {profile, cli: phase === 'cli', libraryIssue: phase === 'cli' ? 'delete-active' : ''});
    await exercise(env.window, env.document, phase);
    if (phase === 'cli') assert.match(env.reports[0].error, /removal changed active selection/);
    else assert.equal(env.reports[0].error, undefined);
  }
});

test('smoke refuses mrpack auto-activation, ignored overrides and bad hash translation', async () => {
  for (const mrpackIssue of ['implicit', 'overrides', 'hash']) {
    const env = environment({memory_mb: 4096, java_path: '', offline_mode: false}, {mrpackIssue});
    await exercise(env.window, env.document, 'fresh');
    assert.match(env.reports[0].error, /mrpack/);
    assert.equal(env.reports[0].mrpack_checked, undefined);
  }
});

test('native smoke refuses override precedence errors, missing confirmation, stale pins and mutable preparations', async () => {
  for (const overrideIssue of ['precedence', 'confirmation', 'stale', 'repeat']) {
    const env = environment({memory_mb: 4096, java_path: '', offline_mode: false}, {overrideIssue});
    await exercise(env.window, env.document, 'fresh');
    assert.ok(env.reports[0].error, overrideIssue);assert.equal(env.reports[0].overrides_checked, undefined);
  }
});

test('isolated instance smoke catches missing required mods, absent consent, stale pins, implicit selection, overwrite and unsafe IDs', async () => {
  for (const instanceIssue of ['required', 'consent', 'stale', 'implicit', 'overwrite', 'selection']) {
    const env = environment({memory_mb: 4096, java_path: '', offline_mode: false}, {instanceIssue});
    await exercise(env.window, env.document, 'fresh');
    assert.ok(env.reports[0].error, instanceIssue);
    assert.equal(env.reports[0].instances_checked, undefined);
  }
});

test('optional instance native script rejects implicit defaults, missing confirmation, stale plan, changed selection, implicit activation and overwrite', async () => {
  for (const optionalIssue of ['default','confirmation','pin','selection','implicit','overwrite']) {
    const env=environment({memory_mb:4096,java_path:'',offline_mode:false},{optionalIssue});
    await exercise(env.window,env.document,'fresh');
    assert.ok(env.reports[0].error,optionalIssue);assert.equal(env.reports[0].optional_checked,undefined);
  }
});

test('native catalog recovery refuses hidden damage, silent fallback and ineffective explicit reset', async()=>{
  for (const recoveryIssue of ['hidden','silent','reset']) {
    const env=environment({memory_mb:4096,java_path:'',offline_mode:false},{recoveryIssue});
    await exercise(env.window,env.document,'fresh');assert.ok(env.reports[0].error,recoveryIssue);assert.equal(env.reports[0].recovery_checked,undefined);
  }
});


test('native smoke rejects resurrected Inject navigation and scanner IPC, including an offline-only rejection', async () => {
  for (const options of [{processScan:'available'}, {processScan:'offline'}, {injectNavigation:true}]) {
    const env = environment({memory_mb:4096, java_path:'', offline_mode:false}, options);
    await exercise(env.window, env.document, 'fresh');
    assert.match(env.reports[0].error, /Removed (?:Inject navigation|process scanner IPC)/);
    assert.equal(env.reports[0].removed_process_scan_checked, undefined);
  }
});
