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
  const preview = () => ({blocked: true, has_overrides: false, source_sha256: 'c'.repeat(64),
    files: pin.pins.map(p => ({file: `mr-${p.metadata.project_id}-${p.metadata.id}.jar`, downloadable: true, artifact: issue === 'jar' ? {} : null}))});
  const window = {__TAURI_INTERNALS__: {invoke: async (name, args) => {
    calls.push([name, args]);
    if (name === 'nova_status') return {data_path: '/isolated', account: null, installed: null, settings: {offline_mode: offline}};
    if (name === 'nova_modpack_status') return {pack: {mods: issue === 'active' && preparations ? [{}] : []}, files: []};
    if (name === 'nova_mrpack_preview') return preview();
    if (name === 'plugin:event|emit') { reports.push(args.payload); return; }
    if (name === 'nova_settings') { offline = args.value.offline_mode; return; }
    if (offline) { if (issue === 'offline') return; throw 'Offline-Modus aktiv'; }
    if (name === 'nova_modrinth_versions') {
      const p = pin.pins.find(p => p.metadata.id === args.versionId);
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
  const document = {querySelector: () => ({dataset: {ready: issue === 'initializing' ? 'false' : 'true'}}), body: {innerText: issue === 'browser' ? 'Design-Vorschau im Browser' : 'Native'}};
  return {window, document, calls, reports};
}
test('native collection script prepares two explicit pins, navigates exact IDs and never installs/downloads/activates', async () => {
  const env = environment('collection-fetch'); await exercise(env.window, env.document, 'collection-fetch', pin);
  assert.equal(env.reports[0].error, undefined); assert.equal(env.reports[0].metadata_only, true);
  assert.ok(Object.values(env.reports[0].checks).every(value => value === true));
  assert.equal(env.calls.filter(([name]) => name === 'nova_modrinth_versions').length, 2);
  assert.ok(env.calls.filter(([name]) => name === 'nova_modrinth_versions').every(([, args]) => args.projectId === null && args.versionId));
  assert.ok(!env.calls.some(([name]) => ['nova_mrpack_download', 'nova_play', 'nova_modpack_apply', 'nova_install'].includes(name)));
  await exercise(env.window, env.document, 'collection-fetch', pin); assert.equal(env.reports.length, 1);
});
test('collection script refuses invented consent/stale/missing/duplicate/repeat/metadata or empty-mod proof', async () => {
  for (const issue of ['consent', 'stale', 'missing', 'duplicate', 'repeat', 'metadata', 'active', 'jar']) {
    const env = environment('collection-fetch', issue); await exercise(env.window, env.document, 'collection-fetch', pin);
    assert.ok(env.reports[0].error, issue); assert.equal(env.reports[0].metadata_only, undefined);
  }
});
test('offline collection process previews unchanged archive and checks eleven gates without fresh API proof', async () => {
  const env = environment('collection-restore'); await exercise(env.window, env.document, 'collection-restore', pin);
  assert.equal(env.reports[0].error, undefined); assert.equal(env.reports[0].offline_commands_blocked, 11);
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
