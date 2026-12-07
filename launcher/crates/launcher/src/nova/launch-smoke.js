async function (phase) {
  if (window.__novaLaunchSmokeStarted || document.querySelector('.shell')?.dataset.ready !== 'true' ||
      document.body.innerText.includes('Design-Vorschau im Browser') || document.body.innerText.includes('Vorgang läuft')) return;
  window.__novaLaunchSmokeStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (test, message) => { if (!test) throw new Error(message); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-launch-smoke', payload: {phase, ...payload}});
  try {
    const initial = await invoke('nova_status');
    assert(initial.installed, 'Missing real installed client');
    assert(initial.settings.java_path === '', 'Managed Java must not use a custom/runner executable');
    if (phase === 'game-create') {
      assert(initial.account === null, 'Expected no profile before explicit local selection');
      const local = await invoke('nova_offline_profile', {name: 'Local_Nova', remember: true});
      assert(local.name === 'Local_Nova' && local.microsoft === false, 'Local profile creation failed');
    } else {
      assert(initial.account?.name === 'Local_Nova' && initial.account.microsoft === false, 'Local profile did not survive launcher restart');
    }
    assert(initial.settings.auto_update === false && initial.settings.offline_mode === (phase === 'game-restore'), 'Unexpected smoke settings');
    await invoke('nova_play', {offline: phase === 'game-restore'});
    await report({launched: true, initial, status: await invoke('nova_status')});
  } catch (e) { await report({error: String(e)}); }
}
