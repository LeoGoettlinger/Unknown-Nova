import { test } from 'node:test';
import assert from 'node:assert/strict';
import { modpackDraft, selectionManifest } from '../src/lib/modpacks.js';

const artifact = file => ({file, sha256: 'a'.repeat(64), size: 100});
const catalog = {pack: {name: 'Original'}, files: [
  {artifact: artifact('Enabled.jar'), present: true, changed: false, enabled: true},
  {artifact: artifact('New.jar'), present: true, changed: false, enabled: false},
  {artifact: artifact('Changed.jar'), present: true, changed: true, enabled: true},
  {artifact: artifact('Missing.jar'), present: false, changed: true, enabled: true},
]};
test('new, modified and missing mods need deliberate selection, never implicit approval', () => {
  const draft = modpackDraft(catalog);
  assert.deepEqual(draft, {'Enabled.jar': true, 'New.jar': false, 'Changed.jar': false, 'Missing.jar': false});
  const manifest = JSON.parse(selectionManifest(catalog, 'My Pack', draft));
  assert.deepEqual(manifest, {schema: 1, name: 'My Pack', minecraft: '26.2', loader: 'fabric', mods: [artifact('Enabled.jar')]});
  assert.equal(catalog.pack.name, 'Original');
  draft['Changed.jar'] = true;
  assert.equal(JSON.parse(selectionManifest(catalog, 'My Pack', draft)).mods.length, 2);
});
test('selection allows disabling all but refuses missing files and invalid names', () => {
  assert.deepEqual(JSON.parse(selectionManifest(catalog, 'Empty', {})).mods, []);
  assert.throws(() => selectionManifest(catalog, 'Missing', {'Missing.jar': true}), /fehlt/);
  for (const name of ['', ' ', 'a\nb', 'x'.repeat(65)]) assert.throws(() => selectionManifest(catalog, name, {}));
});
test('export contains no local directory, arbitrary URLs or transient UI properties', () => {
  const manifest = JSON.parse(selectionManifest({...catalog, directory: '/private/local/path'}, 'Portable', modpackDraft(catalog)));
  const text = JSON.stringify(manifest);
  assert.doesNotMatch(text, /private|directory|present|changed|enabled|https?:/);
});
