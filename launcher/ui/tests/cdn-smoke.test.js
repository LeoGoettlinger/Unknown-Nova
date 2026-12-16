// IPC contract doubles only; live proof comes from the separate CI/native process.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
const source = await readFile(new URL('../../crates/launcher/src/nova/cdn-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', `return (${source})(phase, ${JSON.stringify({project_id: 'AANobbMI', version_id: 'Version1', sha512: 'a'.repeat(128), size: 200, url: 'https://cdn.modrinth.com/data/AANobbMI/versions/Version1/sodium.jar'})});`);
function environment(phase, issue = '') {
  const calls = [], reports = [];
  let downloaded = phase === 'cdn-restore', offline = downloaded;
  const artifact = {file: 'Cdn-Sodium.jar', size: 200, sha256: 'a'.repeat(64)};
  const preview = () => ({has_overrides: true, source_sha256: 'c'.repeat(64), blocked: true,
    files: [{file: artifact.file, artifact: downloaded ? artifact : null, downloadable: !downloaded}]});
  const overridePreview = {source_sha256: 'f'.repeat(64), files: [{path: 'config/test.json'}], client_replacements: 1, server_files: 1};
  let prepareCount = 0;
  const draft = () => ({archive_path: '/isolated-cdn/modrinth-packs/AANobbMI-Version1-'+'d'.repeat(64)+'.mrpack',
    preview: {has_overrides: false, blocked: true, source_sha256: 'b'.repeat(64), files: [{file: 'mr-AANobbMI-Version1.jar', downloadable: true, artifact: null}]}});
  const window = {__TAURI_INTERNALS__: {invoke: async (name, args) => {
    calls.push([name, args]);
    if (name === 'nova_status') return {data_path: '/isolated-cdn', installed: null, account: null, settings: {offline_mode: offline}};
    if (name === 'nova_pack_instance_sources') {
      if (/download-(unsafe|symlink)/.test(args.archivePath) && issue !== 'unsafe') throw 'Unsafe archive';
      return {mods: preview(), overrides: overridePreview};
    }
    if (name === 'nova_mrpack_preview') return args.archivePath.includes('modrinth-packs') ? draft().preview : preview();
    if (name === 'nova_modpack_status') return {pack: {mods: issue === 'active' && downloaded ? [artifact] : []}, files: downloaded ? [{artifact, enabled: issue === 'active', changed: false}] : []};
    if (name === 'nova_settings') { offline = args.value.offline_mode; return; }
    if (name === 'plugin:event|emit') { reports.push(args.payload); return; }
    if (name === 'nova_modrinth_local') return [{artifact, enabled: false, source: issue === 'origin' ? null : {project_id: 'AANobbMI', version_id: 'Version1'}, issue: null}];
    if (offline) { if (issue === 'offline') return; throw 'Offline-Modus aktiv'; }
    if (name.startsWith('nova_modrinth_')) {
      if (!args.consent) { if (issue === 'metadata-consent') return []; throw 'Zustimmung erforderlich'; }
      if (name === 'nova_modrinth_updates') return [{project_id: 'AANobbMI', current_version_id: 'Version1', title: 'Sodium', license: 'LGPL', candidates: [], issue: issue === 'update' ? 'API mismatch' : null}];
      if (name === 'nova_modrinth_search') return issue === 'search' ? [] : [{project_id: 'AANobbMI'}];
      if (name === 'nova_modrinth_versions') return {project_id: 'AANobbMI', title: 'Sodium', license: 'LGPL', versions: [{source_sha256: 'd'.repeat(64), version: {
        project_id: 'AANobbMI', id: 'Version1', size: issue === 'metadata' ? 201 : 200, sha512: 'a'.repeat(128), url: 'https://cdn.modrinth.com/data/AANobbMI/versions/Version1/sodium.jar', dependencies: []}}]};
      if (args.sourceSha256 !== 'd'.repeat(64)) { if (issue === 'stale') return draft(); throw 'Versionsmetadaten seit Auswahl verändert'; }
      prepareCount++;
      if (issue === 'draft-download') downloaded = true;
      const result = draft();
      if (issue === 'repeat' && prepareCount > 1) result.preview.source_sha256 = 'e'.repeat(64);
      return result;
    }
    if (name === 'nova_mrpack_download') { if (issue === 'legacy-guard') return preview(); throw 'Overrides block legacy download'; }
    if (name === 'nova_pack_instance_download') {
      if ((args.sourceSha256 !== overridePreview.source_sha256 || args.archivePath.includes('changed')) && issue !== 'content-pin') throw 'Archivinhalt seit Vorschau verändert';
      if (!args.consent && issue !== 'consent') throw 'Zustimmung erforderlich';
      if (downloaded) throw 'Datei bereits vorhanden';
      if (issue === 'network') throw 'CDN connection failed';
      downloaded = true; return {mods: preview(), overrides: overridePreview};
    }
    throw new Error(`Unexpected command: ${name}`);
  }}};
  const document = {querySelector: () => ({dataset: {ready: issue === 'initializing' ? 'false' : 'true'}}), body: {innerText: issue === 'browser' ? 'Design-Vorschau im Browser' : 'Native'}};
  return {window, document, calls, reports};
}
test('live CDN script invokes the actual transfer then verifies inactive persistence, never play/apply', async () => {
  for (const phase of ['cdn-fetch', 'cdn-restore']) {
    const env = environment(phase); await exercise(env.window, env.document, phase);
    assert.equal(env.reports[0].error, undefined);
    assert.equal(env.reports[0].download_checked, true);
    assert.equal(env.reports[0].inactive, true);
    assert.equal(env.reports[0].offline_commands_blocked, phase === 'cdn-restore' ? 12 : 0);
    assert.ok(!env.calls.some(([name]) => ['nova_play', 'nova_modpack_apply'].includes(name)));
    if (phase === 'cdn-fetch') assert.ok(env.calls.some(([name, args]) => name === 'nova_pack_instance_download' && args.consent === true));
    await exercise(env.window, env.document, phase); assert.equal(env.reports.length, 1);
  }
});
test('live CDN script reports failure instead of inventing a network/consent/activation proof', async () => {
  for (const issue of ['network', 'consent', 'content-pin', 'unsafe', 'legacy-guard', 'active', 'metadata-consent', 'search', 'metadata', 'stale', 'repeat', 'draft-download', 'origin', 'update']) {
    const env = environment('cdn-fetch', issue); await exercise(env.window, env.document, 'cdn-fetch');
    assert.ok(env.reports[0].error); assert.equal(env.reports[0].download_checked, undefined);
  }
});
test('live CDN script refuses an unblocked offline network command', async () => {
  const env = environment('cdn-restore', 'offline'); await exercise(env.window, env.document, 'cdn-restore');
  assert.match(env.reports[0].error, /offline restart gate failed/);
});
test('live CDN script cannot run in browser preview or before startup completes', async () => {
  for (const issue of ['browser', 'initializing']) {
    const env = environment('cdn-fetch', issue); await exercise(env.window, env.document, 'cdn-fetch'); assert.equal(env.calls.length, 0);
  }
});

test('discovery precedes CDN transfer and requires separate metadata consent and immutable pin', async () => {
  const env = environment('cdn-fetch'); await exercise(env.window, env.document, 'cdn-fetch');
  assert.equal(env.reports[0].discovery.no_jar_before_download, true);
  assert.equal(env.reports[0].discovery.stale_pin_rejected, true);
  const firstDownload = env.calls.findIndex(([name]) => name === 'nova_pack_instance_download');
  const lastPrepare = env.calls.findLastIndex(([name]) => name === 'nova_modrinth_prepare');
  assert.ok(lastPrepare > 0 && firstDownload > lastPrepare);
  for (const name of ['nova_modrinth_search', 'nova_modrinth_versions', 'nova_modrinth_prepare']) {
    assert.ok(env.calls.some(([command, args]) => command === name && args.consent === false));
  }
});
