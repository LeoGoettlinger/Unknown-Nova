import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mrpackManifest } from '../src/lib/mrpack.js';
const row = (file, required = true) => ({file, required, artifact: {file, size: 7, sha256: 'a'.repeat(64)}});
const preview = () => ({name: 'Pack', version: '1', blocked: false, server_only: 1, files: [row('Required.jar'), row('Optional.jar', false)]});
test('required local matches are adopted only on explicit translation; optional mods start deselected', () => {
  const value = preview();
  const manifest = JSON.parse(mrpackManifest(value));
  assert.deepEqual(manifest.mods.map(m => m.file), ['Required.jar']);
  assert.deepEqual(JSON.parse(mrpackManifest(value, {'Optional.jar': true})).mods.map(m => m.file), ['Required.jar', 'Optional.jar']);
  assert.equal(value.files[1].enabled, undefined);
});
test('blocked, absent, missing required and explicitly chosen missing optional rows are never adopted', () => {
  assert.throws(() => mrpackManifest(null));
  assert.throws(() => mrpackManifest({...preview(), blocked: true}));
  const missing = preview(); missing.files[0].artifact = null;
  assert.throws(() => mrpackManifest(missing));
  const optional = preview(); optional.files[1].artifact = null;
  assert.equal(JSON.parse(mrpackManifest(optional)).mods.length, 1);
  assert.throws(() => mrpackManifest(optional, {'Optional.jar': true}));
});
test('export is plain Nova selection without archive paths, download URLs, server files or private metadata', () => {
  const value = preview(); value.files[0].artifact.downloads = ['https://example.org/test']; value.archive_path = '/home/private.mrpack';
  const manifest = JSON.parse(mrpackManifest(value));
  assert.deepEqual(Object.keys(manifest), ['schema', 'name', 'minecraft', 'loader', 'mods']);
  assert.deepEqual(Object.keys(manifest.mods[0]), ['file', 'size', 'sha256']);
  assert.doesNotMatch(JSON.stringify(manifest), /https:|private|server_only/);
  value.files[0].artifact.file = 'Different.jar'; assert.throws(() => mrpackManifest(value));
});
