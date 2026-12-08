async function (phase) {
  if (window.__novaSmokeStarted || document.querySelector('.shell')?.dataset.ready !== 'true' || !document.body.innerText.includes('DEIN CLIENT. DEINE INSTANZ.') ||
      document.body.innerText.includes('Design-Vorschau im Browser') || document.body.innerText.includes('Vorgang läuft')) return;
  window.__novaSmokeStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (test, message) => { if (!test) throw new Error(message); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-native-smoke', payload: {phase, ...payload}});
  try {
    const initial = await invoke('nova_status');
    assert(!initial.installed, 'Expected isolated test data without a game installation');
    const restoredName = phase === 'restore' ? 'Local_Nova' : null;
    assert((initial.account?.name ?? null) === restoredName && (!initial.account || initial.account.microsoft === false), 'Unexpected restored local profile');
    const expected = {fresh: [4096, false], restore: [6144, true], cli: [7168, true]}[phase];
    assert(initial.settings.memory_mb === expected[0] && initial.settings.offline_mode === expected[1], 'Initial persisted/CLI settings mismatch');
    if (phase === 'fresh') {
      await invoke('nova_settings', {value: {...initial.settings, memory_mb: 6144, auto_update: false, offline_mode: true}});
    }
    const offline = await invoke('nova_status');
    assert(offline.settings.offline_mode, 'Offline setting not effective');
    for (const [command, args] of [['nova_latest', {}], ['nova_login', {remember: false}], ['nova_install', {}], ['nova_repair', {}], ['nova_update_launcher', {}]]) {
      let blocked = false;
      try { await invoke(command, args); } catch (e) { blocked = String(e).includes('Offline-Modus aktiv'); }
      assert(blocked, `Online command not rejected by native offline gate: ${command}`);
    }
    if (phase === 'fresh') {
      for (const invalid of [{memory_mb: 1024}, {java_path: 'invalid\npath'}]) {
        let rejected = false;
        try { await invoke('nova_settings', {value: {...offline.settings, ...invalid}}); } catch { rejected = true; }
        assert(rejected, 'Invalid settings accepted');
      }
      const after = await invoke('nova_status');
      assert(after.settings.memory_mb === 6144 && after.settings.java_path === '', 'Rejected settings changed persisted values');
    }
    if (phase === 'restore') {
      await invoke('nova_settings', {value: {...offline.settings, memory_mb: 7168, offline_mode: false}});
    }
    const mods = await invoke('nova_modpack_status');
    const extra = mods.files.find(row => row.artifact.file === 'Smoke-Extra.jar');
    const protectedMod = mods.files.find(row => row.artifact.file === 'Protected.jar');
    assert(extra && protectedMod && extra.present && !extra.changed, 'Missing disposable mod fixtures');
    if (phase === 'fresh') {
      assert(mods.pack.mods.length === 0 && !extra.enabled, 'New JAR automatically enabled');
      const pack = {...mods.pack, name: 'Native Smoke Pack', mods: [extra.artifact]};
      await invoke('nova_modpack_apply', {manifest: JSON.stringify(pack)});
      for (const artifact of [{...extra.artifact, sha256: '0'.repeat(64)}, {...extra.artifact, file: '../escape.jar'}, protectedMod.artifact]) {
        let rejected = false;
        try { await invoke('nova_modpack_apply', {manifest: JSON.stringify({...pack, mods: [artifact]})}); } catch { rejected = true; }
        assert(rejected, 'Invalid hash/path/protected Fabric identity accepted');
      }
      assert(JSON.stringify((await invoke('nova_modpack_status')).pack) === JSON.stringify(pack), 'Rejected modpack changed active selection');
    } else {
      assert(mods.pack.mods.length === 1 && extra.enabled, 'Modpack did not survive process restart');
      if (phase === 'cli') await invoke('nova_modpack_apply', {manifest: JSON.stringify({...mods.pack, mods: []})});
    }
    if (phase === 'fresh') {
      const local = await invoke('nova_offline_profile', {name: 'Local_Nova', remember: true});
      assert(local.name === 'Local_Nova' && local.microsoft === false, 'Local profile misrepresented as Microsoft');
      for (const name of ['../bad', 'ab', 'bad\nname']) {
        let rejected = false;
        try { await invoke('nova_offline_profile', {name, remember: true}); } catch { rejected = true; }
        assert(rejected, 'Invalid local profile accepted');
      }
      assert((await invoke('nova_status')).account.name === 'Local_Nova', 'Rejected name changed active profile');
    }
    if (phase === 'restore') {
      await invoke('nova_offline_profile', {name: 'SessionOnly', remember: false});
      assert((await invoke('nova_status')).account.name === 'SessionOnly', 'Ephemeral profile not active');
    }
    if (phase === 'cli') {
      const candidates = await invoke('nova_minecraft_processes');
      assert(Array.isArray(candidates) && candidates.every(p => p.live_injection_available === false && !('cmd' in p) && !('args' in p)), 'Process scan leaked arguments or claimed injection');
      await invoke('nova_logout');
    }
    await report({initial, status: await invoke('nova_status'), offline_commands_blocked: 5, local_profile_checked: true, modpack_checked: true, invalid_settings_rejected: phase === 'fresh' ? 2 : 0});
  } catch (e) {
    await report({error: String(e)});
  }
}
