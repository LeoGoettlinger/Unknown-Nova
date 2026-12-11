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

test('download selection needs fresh fingerprint and per-action consent, with no implicit required downloads', async () => {
  const { mrpackDownloadRequest } = await import('../src/lib/mrpack.js');
  const value = {source_sha256: 'c'.repeat(64), has_overrides: false, files: [
    {file: 'Required.jar', required: true, downloadable: true, download_size: 100},
    {file: 'Optional.jar', required: false, downloadable: true, download_size: 200},
  ]};
  assert.throws(() => mrpackDownloadRequest(value, {}, true));
  assert.throws(() => mrpackDownloadRequest(value, {'Required.jar': true}, false));
  assert.throws(() => mrpackDownloadRequest({...value, has_overrides: true}, {'Required.jar': true}, true));
  assert.throws(() => mrpackDownloadRequest({...value, source_sha256: ''}, {'Required.jar': true}, true));
  assert.deepEqual(mrpackDownloadRequest(value, {'Optional.jar': true}, true), {sourceSha256: 'c'.repeat(64), files: ['Optional.jar'], consent: true});
  value.files[1].artifact = {file: 'Optional.jar'};
  assert.throws(() => mrpackDownloadRequest(value, {'Optional.jar': true}, true));
  value.files[0].download_size = 513 * 1024 * 1024;
  assert.throws(() => mrpackDownloadRequest(value, {'Required.jar': true}, true));
});

test('override quarantine requests need an explicit content preview and contain no trusted destination/payload', async () => {
  const {overrideRequest} = await import('../src/lib/mrpack.js');
  const preview = {source_sha256: 'a'.repeat(64), files: [{path: 'config/test.json'}], directory: '/untrusted'};
  assert.throws(() => overrideRequest(preview, false), /bestätigen/);
  assert.throws(() => overrideRequest(null, true), /prüfen/);
  assert.throws(() => overrideRequest({...preview, files: []}, true), /prüfen/);
  assert.deepEqual(overrideRequest(preview, true), {sourceSha256: 'a'.repeat(64), confirmed: true});
});
