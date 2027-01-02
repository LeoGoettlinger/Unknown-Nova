// Simulated IPC script contracts, not native acceptance or network evidence.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
const source = await readFile(new URL('../../crates/launcher/src/nova/replacement-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', `return (${source})(phase);`);
function environment(phase, issue = '') {
  const calls = [], reports = [];
  const artifact = file => ({file, sha256: 'a'.repeat(64), size: 100});
  let pack = {schema: 1, name: 'Replacement fixture', mods: [artifact('Other.jar'), artifact(phase === 'replacement-rollback' ? 'New.jar' : 'Old.jar')]};
  let backup;
  const window = {__TAURI_INTERNALS__: {invoke: async (name, args) => {
    calls.push([name, args]);
    if (name === 'nova_status') return {data_path: '/fixture', account: null, installed: null, settings: {offline_mode: issue !== 'online'}};
    if (name === 'nova_modpack_status') return {pack: structuredClone(pack), files: ['Old.jar','New.jar','Other.jar','Alias.jar','Duplicate.jar','OtherProject.jar','SameVersion.jar'].map(file => ({artifact: artifact(file), enabled: pack.mods.some(m => m.file === file), changed: issue === 'changed'}))};
    if (name === 'nova_modrinth_replacement_preview') {
      if (!['Old.jar','New.jar'].includes(args.newFile)) {if (issue === 'negative') return {}; throw 'Invalid target';}
      const before = structuredClone(pack), after = {...before, mods: [artifact('Other.jar'), artifact(args.newFile)]};
      if (issue === 'preview-activates') pack = structuredClone(after);
      return {before, after, source_sha256: 'a'.repeat(64)};
    }
    if (name === 'nova_modrinth_replacement_apply') {
      if (!args.confirmed && issue !== 'consent') throw 'Versionswechsel ausdrücklich bestätigen';
      if (args.sourceSha256 !== 'a'.repeat(64) && issue !== 'stale') throw 'Versionswechsel-Vorschau verändert';
      if (!pack.mods.some(m => m.file === args.oldFile)) throw 'Datei nicht exakt aktiv';
      backup = structuredClone(pack);
      pack.mods[1] = artifact(args.newFile);
      if (issue === 'lost-other') pack.mods[0] = artifact('Unexpected.jar');
      return {backup_id: 'b'.repeat(64), catalog: {pack: structuredClone(pack)}};
    }
    if (name === 'nova_modpack_library_export') return JSON.stringify(issue === 'backup' ? {mods: []} : backup);
    if (name === 'plugin:event|emit') {reports.push(args.payload);return;}
    throw new Error(`Unexpected command: ${name}`);
  }}};
  const document = {querySelector: () => ({dataset: {ready: issue === 'initializing' ? 'false' : 'true'}}), body: {innerText: issue === 'browser' ? 'Design-Vorschau im Browser' : 'Native'}};
  return {window, document, calls, reports};
}
test('replacement script exercises offline explicit switch, rollback and unchanged restart without play/network commands', async () => {
  for (const phase of ['replacement-forward','replacement-rollback','replacement-restore']) {
    const env = environment(phase);await exercise(env.window, env.document, phase);
    assert.equal(env.reports[0].error, undefined);
    assert.equal(env.reports[0].fixture_only, true);
    assert.equal(env.reports[0].network_used, false);
    assert.equal(env.reports[0].mod_executed, false);
    assert.ok(!env.calls.some(([name]) => ['nova_play','nova_install','nova_mrpack_download','nova_modrinth_updates','nova_modpack_apply'].includes(name)));
    await exercise(env.window, env.document, phase);assert.equal(env.reports.length, 1);
  }
});
test('replacement script refuses missing negative checks, implicit changes, stale pins, lost mods and invalid snapshots', async () => {
  for (const issue of ['online','negative','preview-activates','consent','stale','lost-other','backup','changed']) {
    const env = environment('replacement-forward', issue);await exercise(env.window, env.document, 'replacement-forward');
    assert.ok(env.reports[0].error, issue);assert.equal(env.reports[0].replacement_checked, undefined);
  }
});
test('replacement script does not run in browser preview or before initialization', async () => {
  for (const issue of ['browser','initializing']) {
    const env = environment('replacement-forward', issue);await exercise(env.window, env.document, 'replacement-forward');assert.equal(env.calls.length, 0);
  }
});
