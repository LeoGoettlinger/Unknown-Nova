import { test } from 'node:test';
import assert from 'node:assert/strict';
import { progressLabel, downloadSpeed } from '../src/lib/progress.js';
import german from '../src/locales/de.json' with { type: 'json' };

test('retained upstream progress labels are translated with bounded textual values', () => {
  assert.equal(progressLabel({key: 'checkingJre'}), 'JRE wird gesucht...');
  assert.equal(progressLabel({key: 'downloadingLibrary', values: {name: 'org.example:demo:1.0'}}), 'Library org.example:demo:1.0 wird heruntergeladen');
  assert.match(progressLabel({key: 'openingDownloadPage', values: {attempt: 2, attempts: 3}}), /2\/3/);
  assert.doesNotMatch(progressLabel({key: 'downloadingMod', values: {name: 'bad\nname'}}), /\n/);
  assert.ok(progressLabel({key: 'downloadingMod', values: {name: 'x'.repeat(1000)}}).length < 200);
  assert.doesNotMatch(progressLabel({key: 'downloadingMod', values: {name: {object: 'unexpected'}}}), /object/);
  for (const key of Object.keys(german.progress)) assert.doesNotMatch(progressLabel({key}), /\{\w+\}/);
  for (const key of ['unknownKey', '__proto__', 'toString', null]) assert.equal(progressLabel({key}), 'Vorgang wird ausgeführt …');
});
test('download speed uses binary units, German decimals and no stale/non-finite values', () => {
  for (const value of [0, -1, NaN, Infinity, null, '1024']) assert.equal(downloadSpeed(value), '');
  assert.equal(downloadSpeed(512), '512 B/s');
  assert.equal(downloadSpeed(1536), '1,5 KiB/s');
  assert.equal(downloadSpeed(1024 * 1024), '1 MiB/s');
});
