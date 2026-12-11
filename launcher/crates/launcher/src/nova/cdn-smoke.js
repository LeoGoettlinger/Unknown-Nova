async function (phase, pin) {
  if (window.__novaCdnStarted || document.querySelector('.shell')?.dataset.ready !== 'true' ||
      document.body.innerText.includes('Design-Vorschau im Browser')) return;
  window.__novaCdnStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (value, message) => { if (!value) throw new Error(message); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-cdn-smoke', payload: {phase, ...payload}});
  try {
    const initial = await invoke('nova_status');
    assert(!initial.installed && !initial.account, 'CDN test must not install/run a client or use an account');
    assert(initial.settings.offline_mode === (phase === 'cdn-restore'), 'CDN test offline settings mismatch');
    const archivePath = `${initial.data_path}/download.mrpack`;
    let sources = await invoke('nova_pack_instance_sources', {archivePath});
    let preview = sources.mods;
    assert(preview.has_overrides && sources.overrides.files.length === 1 && sources.overrides.client_replacements === 1 && sources.overrides.server_files === 1 && preview.files.length === 1 && preview.files[0].file === 'Cdn-Sodium.jar', 'Unexpected live CDN fixture');
    const before = await invoke('nova_modpack_status');
    assert(before.pack.mods.length === 0 && before.files.every(row => !row.enabled), 'CDN fixture unexpectedly activated');
    let discovery = null, updates = null;
    if (phase === 'cdn-fetch') {
      const projectId = pin.project_id, versionId = pin.version_id;
      const rejectedConsent = async (name, args) => {
        let rejected = false;
        try { await invoke(name, {...args, consent: false}); } catch (e) { rejected = String(e).includes('Zustimmung'); }
        assert(rejected, `Metadata request accepted without consent: ${name}`);
      };
      await rejectedConsent('nova_modrinth_updates', {files: ['Cdn-Sodium.jar']});
      await rejectedConsent('nova_modrinth_search', {query: 'sodium'});
      await rejectedConsent('nova_modrinth_versions', {projectId});
      await rejectedConsent('nova_modrinth_prepare', {projectId, versionId, sourceSha256: '0'.repeat(64), acknowledgeDependencies: true});
      const hits = await invoke('nova_modrinth_search', {query: 'sodium', consent: true});
      assert(hits.some(hit => hit.project_id === projectId), 'Real Modrinth search did not find pinned Sodium project');
      const catalog = await invoke('nova_modrinth_versions', {projectId, consent: true});
      assert(catalog.project_id === projectId && catalog.license && catalog.title, 'Missing project/license metadata');
      const selected = catalog.versions.find(entry => entry.version.id === versionId);
      assert(selected && /^[a-f0-9]{64}$/.test(selected.source_sha256), 'Pinned stable version not present in native API result');
      assert(selected.version.project_id === projectId && selected.version.sha512 === pin.sha512 && selected.version.size === pin.size && selected.version.url === pin.url, 'Native metadata differs from independent pre-launch pin');
      const selection = {projectId, versionId, sourceSha256: selected.source_sha256, acknowledgeDependencies: true, consent: true};
      let staleRejected = false;
      try { await invoke('nova_modrinth_prepare', {...selection, sourceSha256: selected.source_sha256 === '0'.repeat(64) ? '1'.repeat(64) : '0'.repeat(64)}); }
      catch (e) { staleRejected = String(e).includes('Versionsmetadaten seit Auswahl verändert'); }
      assert(staleRejected, 'Native prepare accepted changed metadata pin');
      const draft = await invoke('nova_modrinth_prepare', selection);
      const draftFile = `mr-${projectId}-${versionId}.jar`;
      assert(draft.preview.blocked && !draft.preview.has_overrides && draft.preview.files.length === 1 && draft.preview.files[0].file === draftFile && draft.preview.files[0].downloadable && !draft.preview.files[0].artifact, 'Draft preparation downloaded a JAR or returned an invalid preview');
      const repeated = await invoke('nova_modrinth_prepare', selection);
      assert(repeated.archive_path === draft.archive_path && repeated.preview.source_sha256 === draft.preview.source_sha256, 'Repeated preparation changed immutable draft');
      const reread = await invoke('nova_mrpack_preview', {archivePath: draft.archive_path});
      assert(reread.source_sha256 === draft.preview.source_sha256 && reread.blocked, 'Generated ZIP does not roundtrip through native preview');
      const noDownload = await invoke('nova_modpack_status');
      assert(noDownload.files.length === 0 && noDownload.pack.mods.length === 0, 'Metadata-only discovery downloaded or activated a JAR');
      discovery = {project_id: projectId, version_id: versionId, metadata_sha256: selected.source_sha256,
        archive_path: draft.archive_path, archive_source_sha256: draft.preview.source_sha256,
        consent_checked: true, stale_pin_rejected: true, repeat_unchanged: true, no_jar_before_download: true};
      assert(preview.blocked && preview.files[0].downloadable && !preview.files[0].artifact, 'CDN test must begin with a missing JAR');
      const request = {archivePath, sourceSha256: sources.overrides.source_sha256, files: ['Cdn-Sodium.jar'], consent: true};
      let legacyBlocked = false;
      try { await invoke('nova_mrpack_download', {...request, sourceSha256: preview.source_sha256}); } catch (e) { legacyBlocked = String(e).includes('Overrides'); }
      assert(legacyBlocked, 'Legacy override download guard removed');
      for (const invalid of [{...request, sourceSha256: preview.source_sha256}, {...request, archivePath: `${initial.data_path}/download-changed.mrpack`}]) {
        let rejected = false;try { await invoke('nova_pack_instance_download', invalid); } catch (e) { rejected = String(e).includes('seit Vorschau verändert'); }
        assert(rejected, 'Override full-content download accepted stale/index-only pin');
      }
      for (const suffix of ['unsafe', 'symlink']) {
        let rejected = false;try { await invoke('nova_pack_instance_sources', {archivePath: `${initial.data_path}/download-${suffix}.mrpack`}); } catch { rejected = true; }
        assert(rejected, 'Unsafe override download archive accepted');
      }
      let rejected = false;
      try { await invoke('nova_pack_instance_download', {...request, consent: false}); } catch (e) { rejected = String(e).includes('Zustimmung'); }
      assert(rejected, 'Live CDN request accepted without consent');
      sources = await invoke('nova_pack_instance_download', request); preview = sources.mods;
      assert(preview.blocked && preview.has_overrides && preview.files[0].artifact && !preview.files[0].downloadable, 'Real CDN download did not verify/publish');
      rejected = false;
      try { await invoke('nova_pack_instance_download', request); } catch (e) { rejected = String(e).includes('Datei'); }
      assert(rejected, 'Repeated live download overwrote an existing JAR');
      const local = await invoke('nova_modrinth_local');
      assert(local.length === 1 && local[0].source?.project_id === projectId && local[0].source?.version_id === versionId && !local[0].issue && !local[0].enabled, 'Verified download has no local provenance');
      updates = await invoke('nova_modrinth_updates', {files: ['Cdn-Sodium.jar'], consent: true});
      assert(updates.length === 1 && updates[0].project_id === projectId && updates[0].current_version_id === versionId && !updates[0].issue && updates[0].title && updates[0].license && Array.isArray(updates[0].candidates), 'Explicit live update check failed original API identity');
      await invoke('nova_settings', {value: {...initial.settings, offline_mode: true}});
    } else {
      assert(preview.blocked && preview.has_overrides && preview.files[0].artifact && !preview.files[0].downloadable, 'CDN JAR did not survive restart');
      for (const [name, args] of [
        ['nova_modrinth_updates', {files: ['Unknown.jar'], consent: true}], ['nova_modrinth_prepare_set', {selections: [], consent: true}], ['nova_modrinth_search', {query: 'sodium', consent: true}], ['nova_modrinth_versions', {projectId: 'AANobbMI', consent: true}], ['nova_modrinth_prepare', {projectId: 'AANobbMI', versionId: 'Version1', sourceSha256: '0'.repeat(64), acknowledgeDependencies: true, consent: true}], ['nova_latest', {}], ['nova_login', {remember: false}], ['nova_install', {}], ['nova_repair', {}],
        ['nova_pack_instance_download', {archivePath, sourceSha256: sources.overrides.source_sha256, files: ['Cdn-Sodium.jar'], consent: true}], ['nova_update_launcher', {}], ['nova_mrpack_download', {archivePath, sourceSha256: preview.source_sha256, files: ['Cdn-Sodium.jar'], consent: true}],
      ]) {
        let blocked = false;
        try { await invoke(name, args); } catch (e) { blocked = String(e).includes('Offline-Modus aktiv'); }
        assert(blocked, `CDN offline restart gate failed: ${name}`);
      }
    }
    const origins = await invoke('nova_modrinth_local');
    assert(origins.length === 1 && origins[0].source?.project_id === pin.project_id && origins[0].source?.version_id === pin.version_id && !origins[0].issue && !origins[0].enabled, 'Offline local provenance inventory failed');
    const after = await invoke('nova_modpack_status');
    assert(after.pack.mods.length === 0 && after.files.length === 1 && after.files[0].enabled === false && !after.files[0].changed, 'CDN download automatically activated or changed a JAR');
    await report({initial, status: await invoke('nova_status'), artifact: preview.files[0].artifact,
      source_sha256: sources.overrides.source_sha256, override_preview: sources.overrides, override_download_checked: true, discovery, updates, provenance_checked: true, download_checked: true, inactive: true,
      offline_commands_blocked: phase === 'cdn-restore' ? 12 : 0});
  } catch (e) { await report({error: String(e)}); }
}
