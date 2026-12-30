// Mock IPC contracts only. The CI job, not this test, executes the real native game.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
const source = await readFile(new URL('../../crates/launcher/src/nova/launch-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', 'inputSource', `return (${source})(phase, inputSource);`);
function environment(phase, {fail = false, preview = false, ready = true, account = true, publicSource = false, modIssue = ''} = {}) {
  const calls = [], reports = [];
  const artifact = {file: 'unknown-nova-launcher-harness.jar', sha256: 'a'.repeat(64), size: 100};
  let pack = {schema: 1, name: 'Test', minecraft: '26.2', loader: 'fabric', mods: (publicSource && phase === 'game-restore') || modIssue === 'implicit' ? [artifact] : []};
  let selected = phase === 'game-restore';
  let installed = !publicSource || phase === 'game-restore';
  let instanceInstalled = !publicSource && phase === 'game-restore', instanceSelected = instanceInstalled ? 'b'.repeat(64) : null;
  let instanceArchived=false;
  const entry = {id: 'b'.repeat(64), name: 'Launcher World Harness'};
  const window = {__TAURI_INTERNALS__: {invoke: async (name, args) => {
    calls.push([name, args]);
    if (name.startsWith('nova_modrinth_')) throw 'Offline-Modus aktiv';
    if (name === 'nova_modpack_status') return {pack, files: [{artifact, present: modIssue !== 'missing', changed: modIssue === 'changed', enabled: pack.mods.length === 1}]};
    if (name === 'nova_pack_instance_options_preview') return {plan_sha256: 'b'.repeat(64), optional_files: args.optionalFiles, plan: {pack: {...pack, mods: modIssue === 'mrpack' || args.optionalFiles.length === 0 ? [] : [artifact]}, overrides: {source_sha256: 'a'.repeat(64), files: [],server_files:0,client_replacements:0}}};
    if (name === 'nova_pack_instances') return {selected: instanceSelected, entries: instanceInstalled ? [entry] : [],archived:instanceArchived ? [entry] : []};
    if (name === 'nova_pack_instance_options_install') { instanceInstalled = true; return entry; }
    if (name === 'nova_pack_instance_archive') {
      if(instanceSelected===args.id || !args.confirmed || !instanceInstalled) throw 'Cannot archive';
      instanceInstalled=false;instanceArchived=true;return entry;
    }
    if (name === 'nova_pack_instance_restore') {
      if(!args.confirmed || !instanceArchived || instanceInstalled) throw 'Cannot restore';
      instanceInstalled=true;instanceArchived=false;return entry;
    }
    if (name === 'nova_pack_instance_select') { instanceSelected = args.id; return; }
    if (name === 'nova_mrpack_preview') return {name: 'Launcher World Harness', blocked: modIssue === 'mrpack', files: [{required: true, artifact}]};
    if (name === 'nova_modpack_apply') { pack = JSON.parse(args.manifest); return {pack}; }
    if (name === 'nova_verify_files') return {managed_files: 4, additional_mods: modIssue === 'verification' ? 0 : 1};
    if (name === 'nova_status') return {installed: installed ? {manifest: {version: 'test'}} : null, preview_channel: publicSource, account: account && selected ? {name: 'Local_Nova', microsoft: false} : null,
      settings: {auto_update: false, offline_mode: phase === 'game-restore', java_path: ''}};
    if (name === 'nova_offline_profile') { selected = true; if (!account) throw 'Local profile selection failed'; return {name: 'Local_Nova', microsoft: false}; }
    if (['nova_latest', 'nova_login', 'nova_install', 'nova_repair', 'nova_update_launcher', 'nova_pack_instance_download', 'nova_mrpack_download'].includes(name) && phase === 'game-restore') throw 'Offline-Modus aktiv';
    if (name === 'nova_install' && publicSource) { installed = true; return; }
    if (name === 'nova_play') { if (fail) throw 'Actual launch failed'; return; }
    if (name === 'plugin:event|emit') { reports.push(args.payload); return; }
    throw new Error(`Unexpected command ${name}`);
  }}};
  const document = {querySelector: () => ({dataset: {ready: String(ready)}}), body: {innerText: preview ? 'Design-Vorschau im Browser' : 'Native UI'}};
  return {window, document, calls, reports};
}
test('launcher world script awaits real nova_play IPC in both phases and cannot run twice', async () => {
  for (const phase of ['game-create', 'game-restore']) {
    const env = environment(phase);
    await exercise(env.window, env.document, phase);
    assert.deepEqual(env.calls.find(([name]) => name === 'nova_play')[1], {offline: phase === 'game-restore'});
    assert.equal(env.reports[0].launched, true);
    const selection = env.calls.find(([name]) => name === 'nova_offline_profile');
    if (phase === 'game-create') {
      assert.deepEqual(selection[1], {name: 'Local_Nova', remember: true});
      assert.equal(env.reports[0].initial.account, null);
    } else { assert.equal(selection, undefined); }
    assert.deepEqual(env.reports[0].status.account, {name: 'Local_Nova', microsoft: false});
    await exercise(env.window, env.document, phase);
    assert.equal(env.reports.length, 1);
  }
});
test('failed native launch or absent profile is reported as error, never success', async () => {
  for (const option of [{fail: true}, {account: false}]) {
    const env = environment('game-create', option);
    await exercise(env.window, env.document, 'game-create');
    assert.equal(typeof env.reports[0].error, 'string');
    assert.equal(env.reports[0].launched, undefined);
  }
});
test('launcher world script refuses browser preview or an initializing UI', async () => {
  for (const option of [{preview: true}, {ready: false}]) {
    const env = environment('game-create', option);
    await exercise(env.window, env.document, 'game-create');
    assert.deepEqual(env.calls, []);
  }
});

test('public input uses real install IPC before play, never a preinstalled fixture', async () => {
  const env = environment('game-create', {publicSource: true});
  await exercise(env.window, env.document, 'game-create', 'public');
  assert.equal(env.reports[0].error, undefined);
  assert.equal(env.reports[0].source, 'public');
  assert.equal(env.reports[0].initial.installed, null);
  assert.ok(env.calls.findIndex(([name]) => name === 'nova_install') < env.calls.findIndex(([name]) => name === 'nova_play'));
  const stale = environment('game-create', {publicSource: false});
  await exercise(stale.window, stale.document, 'game-create', 'public');
  assert.equal(typeof stale.reports[0].error, 'string');
});
test('offline restart verifies all twelve network gates', async () => {
  const env = environment('game-restore', {publicSource: true});
  await exercise(env.window, env.document, 'game-restore', 'public');
  assert.equal(env.reports[0].offline_commands_blocked, 12);
});

test('world harness uses explicit modpack IPC and reselects only after a separate archive round trip', async () => {
  for (const phase of ['game-create', 'game-restore']) {
    const env = environment(phase);
    await exercise(env.window, env.document, phase);
    assert.equal(env.reports[0].modpack_checked, true);
    assert.equal(env.reports[0].mrpack_checked, true);
    assert.equal(env.reports[0].files_verified, true);
    assert.equal(env.reports[0].modpack.mods[0].file, 'unknown-nova-launcher-harness.jar');
    assert.ok(env.calls.some(([name]) => name === 'nova_pack_instance_options_preview'));
    assert.equal(env.reports[0].instance_id, 'b'.repeat(64));
    assert.ok(!env.calls.some(([name]) => name === 'nova_modpack_apply'));
    const selected = env.calls.findIndex(([name]) => name === 'nova_pack_instance_select');
    const play = env.calls.findIndex(([name]) => name === 'nova_play');
    if (phase === 'game-create') assert.ok(selected >= 0 && selected < play);
    else {assert.ok(selected>=0 && selected<play);assert.equal(env.reports[0].archive_checked,true);}
  }
});
test('missing, modified, implicitly selected or unverified harness cannot produce world success', async () => {
  for (const modIssue of ['missing', 'changed', 'implicit', 'verification', 'mrpack']) {
    const env = environment('game-create', {modIssue});
    await exercise(env.window, env.document, 'game-create');
    assert.ok(env.reports[0].error, modIssue);
    assert.equal(env.reports[0].launched, undefined);
    assert.ok(!env.calls.some(([name]) => name === 'nova_play'));
  }
});

test('fixture world harness is optional and requires explicit pinned selection before launch', async () => {
  const env=environment('game-create');await exercise(env.window,env.document,'game-create');
  assert.equal(env.reports[0].optional_checked,true);
  const previews=env.calls.filter(([name])=>name==='nova_pack_instance_options_preview');
  assert.deepEqual(previews.map(([,args])=>args.optionalFiles),[[],['unknown-nova-launcher-harness.jar']]);
  const install=env.calls.find(([name])=>name==='nova_pack_instance_options_install')[1];
  assert.equal(install.planSha256,'b'.repeat(64));assert.deepEqual(install.optionalFiles,['unknown-nova-launcher-harness.jar']);
});

test('fixture world uses a seedless pack while keeping explicit optional harness selection', async()=>{
  const env=environment('game-create');await exercise(env.window,env.document,'game-create');
  assert.equal(env.reports[0].plain_checked,true);assert.equal(env.reports[0].optional_checked,true);
  const native=await readFile(new URL('../../crates/launcher/src/nova/launch_smoke.rs',import.meta.url),'utf8');
  assert.match(native,/create_new\(true\)/);assert.match(native,/Only a new empty disposable fixture/);
  assert.match(native,/Fixture does not match actual selected game/);
});

test('offline real-world script archives and restores saved instance before reopening, without implicit selection',async()=>{
  const env=environment('game-restore');await exercise(env.window,env.document,'game-restore');
  assert.equal(env.reports[0].archive_checked,true);
  const names=env.calls.map(c=>c[0]);assert.ok(names.indexOf('nova_pack_instance_restore')<names.indexOf('nova_play'));
});
