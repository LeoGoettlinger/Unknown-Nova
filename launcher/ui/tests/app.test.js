import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile, writeFile, unlink } from 'node:fs/promises';
import { compile } from 'svelte/compiler';
const source = await readFile(new URL('../src/App.svelte', import.meta.url), 'utf8');
const target = new URL('../src/.app-test.mjs', import.meta.url);
await writeFile(target, compile(source, { generate: 'ssr' }).js.code);
const App = (await import(target.href + '?test')).default;
await unlink(target);
test('browser preview is explicit and never simulates native actions', () => {
  const { html } = App.render();
  assert.match(html, /Design-Vorschau im Browser/);
  assert.match(html, /hier werden keine Aktionen simuliert/);
  assert.match(html, /disabled[^>]*>Spielen/);
  assert.doesNotMatch(html, /https:\/\/(?:api\.)?liquidbounce\.net/);
  assert.doesNotMatch(html, /type="password"/);
});
test('real native commands and minimal account scope are wired', () => {
  for (const name of ['nova_status','nova_login','nova_install','nova_play','nova_stop','nova_logout','nova_settings','nova_update_launcher']) assert.ok(source.includes(name));
  assert.ok(source.includes('remember = false'));
  assert.ok(source.includes('return () => { disposed = true;'));
  assert.ok(!source.includes('login_offline'));
});
