// Mock IPC contracts only. The CI job, not this test, executes the real native game.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
const source = await readFile(new URL('../../crates/launcher/src/nova/launch-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', `return (${source})(phase);`);
function environment(phase, {fail = false, preview = false, ready = true, account = true} = {}) {
  const calls = [], reports = [];
  let selected = phase === 'game-restore';
  const window = {__TAURI_INTERNALS__: {invoke: async (name, args) => {
    calls.push([name, args]);
    if (name === 'nova_status') return {installed: {manifest: {version: 'test'}}, account: account && selected ? {name: 'Local_Nova', microsoft: false} : null,
      settings: {auto_update: false, offline_mode: phase === 'game-restore', java_path: ''}};
    if (name === 'nova_offline_profile') { selected = true; if (!account) throw 'Local profile selection failed'; return {name: 'Local_Nova', microsoft: false}; }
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
