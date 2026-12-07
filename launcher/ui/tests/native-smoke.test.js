// These are script contract tests with a simulated IPC transport, NOT native GUI acceptance.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
const source = await readFile(new URL('../../crates/launcher/src/nova/native-smoke.js', import.meta.url), 'utf8');
const exercise = new Function('window', 'document', 'phase', `return (${source})(phase);`);

function environment(settings, options = {}) {
  const calls = [], reports = [];
  const window = {__TAURI_INTERNALS__: {invoke: async (command, args) => {
    calls.push(command);
    if (command === 'nova_status') return {data_path: '/isolated-test', account: null, installed: null,
      settings: {...settings, offline_mode: options.cli || settings.offline_mode}};
    if (command === 'nova_settings') {
      const value = args.value;
      if (value.memory_mb < 2048 || /[\n\r\0]/.test(value.java_path)) throw 'Invalid settings';
      Object.assign(settings, value); return;
    }
    if (command === 'plugin:event|emit') { reports.push(args.payload); return; }
    if (!options.allowNetworkCommand && (options.cli || settings.offline_mode)) throw 'Offline-Modus aktiv';
    return null;
  }}};
  const document = {body: {innerText: options.preview ? 'Design-Vorschau im Browser' : 'DEIN CLIENT. DEINE INSTANZ.'},
    querySelector: () => ({dataset: {ready: options.ready === false ? 'false' : 'true'}})};
  return {window, document, calls, reports};
}

test('smoke script verifies fresh writes, restart restoration and non-persistent CLI override', async () => {
  const settings = {memory_mb: 4096, java_path: '', auto_update: true, offline_mode: false};
  for (const phase of ['fresh', 'restore', 'cli']) {
    const env = environment(settings, {cli: phase === 'cli'});
    await exercise(env.window, env.document, phase);
    assert.equal(env.reports.length, 1);
    assert.equal(env.reports[0].error, undefined);
    assert.equal(env.reports[0].offline_commands_blocked, 4);
    assert.equal(env.reports[0].invalid_settings_rejected, phase === 'fresh' ? 2 : 0);
    assert.equal(settings.memory_mb, phase === 'fresh' ? 6144 : 7168);
    assert.equal(settings.offline_mode, phase === 'fresh');
    await exercise(env.window, env.document, phase);
    assert.equal(env.reports.length, 1, 'must not rerun mutation checks in same window');
  }
});

test('smoke reports failure when a native offline command is not blocked', async () => {
  const env = environment({memory_mb: 7168, java_path: '', offline_mode: false}, {cli: true, allowNetworkCommand: true});
  await exercise(env.window, env.document, 'cli');
  assert.match(env.reports[0].error, /Online command not rejected/);
  assert.equal(env.reports[0].status, undefined);
});

test('smoke refuses a browser preview or a still-initializing UI', async () => {
  for (const options of [{preview: true}, {ready: false}]) {
    const env = environment({}, options);
    await exercise(env.window, env.document, 'fresh');
    assert.equal(env.calls.length, 0);
  }
});
