import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { chosenVersion, dependencyWarning, prepareRequest, dependencyLabel } from '../src/lib/modrinth.js';
const catalog = dependencies => ({project_id: 'AANobbMI', versions: [{source_sha256: 'a'.repeat(64), version: {id: 'Version1', dependencies}}]});
test('no default version or stale selection, and metadata consent required', () => {
  const data = catalog([]);
  assert.equal(chosenVersion(null, ''), null);
  assert.equal(chosenVersion(data, ''), null);
  assert.throws(() => prepareRequest(data, 'Other123', true, true), /auswählen/);
  assert.throws(() => prepareRequest(data, 'Version1', false, true), /bestätigen/);
  assert.throws(() => prepareRequest(data, 'Version1', 'true', true), /bestätigen/);
  const result = prepareRequest(data, 'Version1', true, false);
  assert.deepEqual(result, {projectId: 'AANobbMI', versionId: 'Version1', sourceSha256: 'a'.repeat(64), consent: true, acknowledgeDependencies: false});
  assert.ok(!('url' in result) && !('files' in result) && !('manifest' in result));
});
test('required and incompatible dependencies need explicit acknowledgement, optional do not', () => {
  for (const kind of ['required', 'incompatible']) {
    const data = catalog([{kind, project_id: 'Dep12345'}]);
    assert.equal(dependencyWarning(chosenVersion(data, 'Version1')), true);
    assert.throws(() => prepareRequest(data, 'Version1', true, false), /Abhängigkeiten/);
    assert.equal(prepareRequest(data, 'Version1', true, true).acknowledgeDependencies, true);
  }
  for (const kind of ['optional', 'embedded']) assert.equal(dependencyWarning(chosenVersion(catalog([{kind}]), 'Version1')), false);
  assert.equal(dependencyLabel('incompatible'), 'Inkompatibel');
});
test('invalid metadata pins cannot become preparation requests', () => {
  const data = catalog([]); data.versions[0].source_sha256 = 'bad';
  assert.throws(() => prepareRequest(data, 'Version1', true, true), /auswählen/);
});
test('UI has explicit native metadata steps, no browser API fetch or automatic search', async () => {
  const app = await readFile(new URL('../src/App.svelte', import.meta.url), 'utf8');
  for (const name of ['nova_modrinth_search', 'nova_modrinth_versions', 'nova_modrinth_prepare']) assert.ok(app.includes(name));
  assert.match(app, /modrinthConsent = false/);
  assert.match(app, /modrinthVersionId = ''/);
  assert.match(app, /Keine Hintergrundsuche/);
  assert.doesNotMatch(app, /fetch\s*\(|https:\/\/api\.modrinth\.com/);
  const prepare = app.slice(app.indexOf('const prepareModrinth'), app.indexOf('const previewMrpack'));
  assert.doesNotMatch(prepare, /nova_mrpack_download|nova_modpack_apply/);
  assert.match(prepare, /mrNetworkConsent = false/);
});
