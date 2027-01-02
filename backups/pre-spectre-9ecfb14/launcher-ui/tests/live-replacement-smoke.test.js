// Script contracts with IPC doubles, NOT real API/CDN/native acceptance.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
const source = await readFile(new URL('../../crates/launcher/src/nova/live-replacement-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', 'pin', `return (${source})(phase, pin);`);
const pin = {project_id: 'AANobbMI', old: {version_id: 'Version1', published: '2026-01-01T00:00:00Z', target: 'mr-AANobbMI-Version1.jar', url: 'https://cdn.modrinth.com/data/AANobbMI/versions/Version1/old.jar', size: 200, sha512: 'a'.repeat(128)}, new: {version_id: 'Version2', published: '2026-01-02T00:00:00Z', target: 'mr-AANobbMI-Version2.jar', url: 'https://cdn.modrinth.com/data/AANobbMI/versions/Version2/new.jar', size: 300, sha512: 'b'.repeat(128)}};
function environment(phase, issue = '') {
  const calls = [], reports = [], backups = new Map();
  const artifact = entry => ({file: entry.target, size: entry.size, sha256: 'c'.repeat(64)});
  const other = {file: 'Other.jar', size: 50, sha256: 'e'.repeat(64)};
  const entries = [pin.old, pin.new];
  const downloaded = new Set(phase === 'live-replacement-forward' ? [] : entries.map(e => e.target));
  let offline = phase !== 'live-replacement-forward';
  let pack = {schema: 1, name: 'Real replacement acceptance', minecraft: '26.2', loader: 'fabric', mods: [other, ...(phase === 'live-replacement-forward' ? [] : [artifact(phase === 'live-replacement-rollback' ? pin.new : pin.old)])]};
  const preview = entry => ({source_sha256: 'f'.repeat(64), blocked: !downloaded.has(entry.target), files: [{file: entry.target, downloadable: !downloaded.has(entry.target), artifact: downloaded.has(entry.target) ? artifact(entry) : null}]});
  const window = {__TAURI_INTERNALS__: {invoke: async (name, args) => {
    calls.push([name, args]);
    if (name === 'nova_status') return {data_path: '/live', account: null, installed: null, settings: {offline_mode: offline}};
    if (name === 'nova_modpack_status') return {pack: structuredClone(pack), files: [other, ...entries.filter(e => downloaded.has(e.target)).map(artifact)].map(artifact => ({artifact, enabled: pack.mods.some(m => m.file === artifact.file), changed: issue === 'changed'}))};
    if (name === 'nova_modrinth_local') return entries.map(e => ({artifact: artifact(e), source: issue === 'origin' ? null : {project_id: pin.project_id, version_id: e.version_id}, issue: null}));
    if (name === 'nova_settings') {offline = args.value.offline_mode;return;}
    if (name === 'nova_modpack_apply') {pack = JSON.parse(args.manifest);return;}
    if (name === 'nova_modrinth_replacement_preview') return {source_sha256: 'd'.repeat(64)};
    if (name === 'nova_modrinth_replacement_apply') {
      if (!args.confirmed && issue !== 'confirmation') throw 'Versionswechsel bestätigen';
      if (args.sourceSha256 !== 'd'.repeat(64) && issue !== 'stale') throw 'Vorschau verändert';
      if (!pack.mods.some(m => m.file === args.oldFile)) throw 'nicht exakt aktiv';
      const id = String(backups.size);backups.set(id, structuredClone(pack));
      pack.mods[1] = artifact(entries.find(e => e.target === args.newFile));
      return {backup_id: id};
    }
    if (name === 'nova_modpack_library_export') return JSON.stringify(issue === 'backup' ? {} : backups.get(args.id));
    if (name === 'plugin:event|emit') {reports.push(args.payload);return;}
    if (offline) {if (issue === 'offline') return;throw 'Offline-Modus aktiv';}
    if (!args.consent) {if (issue === 'consent') return {};throw 'Zustimmung';}
    const entry = entries.find(e => e.version_id === args.versionId || e.target === args.files?.[0]);
    if (name === 'nova_modrinth_versions') return {project_id: pin.project_id, title: 'Sodium', license: 'LGPL', versions: [{source_sha256: 'd'.repeat(64), version: {id: entry.version_id, ...entry, published: issue === 'date' ? '2027-01-01T00:00:00Z' : entry.published, size: issue === 'metadata' ? 100 : entry.size}}]};
    if (name === 'nova_modrinth_prepare') return {archive_path: `/live/${entry.version_id}.mrpack`, preview: preview(entry)};
    if (name === 'nova_mrpack_download') {
      if (downloaded.has(entry.target)) throw 'Datei existiert';
      downloaded.add(entry.target);
      if (issue === 'auto-activate') pack.mods.push(artifact(entry));
      return preview(entry);
    }
    if (name === 'nova_modrinth_updates') return [{file: entry.target, project_id: pin.project_id, current_version_id: entry.version_id, issue: issue === 'identity' ? 'mismatch' : null, candidates: issue === 'candidate' ? [] : [{version: {id: pin.new.version_id}}]}];
    throw new Error(`Unexpected command ${name}`);
  }}};
  const document = {querySelector: () => ({dataset: {ready: issue === 'initializing' ? 'false' : 'true'}}), body: {innerText: issue === 'browser' ? 'Design-Vorschau im Browser' : 'Native'}};
  return {window, document, calls, reports};
}
test('live replacement script downloads two explicit versions, rechecks API identity, switches and rolls back without playing', async () => {
  for (const phase of ['live-replacement-forward','live-replacement-rollback','live-replacement-restore']) {
    const env = environment(phase);await exercise(env.window, env.document, phase, pin);
    assert.equal(env.reports[0].error, undefined);assert.equal(env.reports[0].offline_commands_blocked, 12);assert.equal(env.reports[0].mod_executed, false);
    assert.ok(!env.calls.some(([name]) => name === 'nova_play'));
    if (phase === 'live-replacement-forward') {assert.equal(env.reports[0].downloads.length, 2);assert.equal(env.reports[0].updates.length, 2);}
    else {assert.equal(env.reports[0].downloads, null);assert.equal(env.reports[0].updates, null);}
    await exercise(env.window, env.document, phase, pin);assert.equal(env.reports.length, 1);
  }
});
test('live replacement script rejects missing consent, wrong metadata, activation, API failures, stale approval or absent origin', async () => {
  for (const issue of ['consent','metadata','date','auto-activate','identity','candidate','confirmation','stale','backup','offline','origin','changed']) {
    const env = environment('live-replacement-forward', issue);await exercise(env.window, env.document, 'live-replacement-forward', pin);
    assert.ok(env.reports[0].error, issue);assert.equal(env.reports[0].replacement_checked, undefined);
  }
});
test('live replacement script refuses browser preview or uninitialized app', async () => {
  for (const issue of ['browser','initializing']) {
    const env = environment('live-replacement-forward', issue);await exercise(env.window, env.document, 'live-replacement-forward', pin);assert.equal(env.calls.length, 0);
  }
});
