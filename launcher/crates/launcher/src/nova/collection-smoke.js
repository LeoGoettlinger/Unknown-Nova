async function (phase, pin) {
  if (window.__novaCollectionStarted || document.querySelector('.shell')?.dataset.ready !== 'true' || document.body.innerText.includes('Design-Vorschau im Browser')) return;
  window.__novaCollectionStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (value, message) => { if (!value) throw new Error(message); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-collection-smoke', payload: {phase, ...payload}});
  const empty = async () => {
    const catalog = await invoke('nova_modpack_status');
    assert(catalog.files.length === 0 && catalog.pack.mods.length === 0, 'Collection wrote JARs or activated mods');
  };
  const rejected = async (args, expected) => {
    let denied = false;
    try { await invoke('nova_modrinth_prepare_set', args); } catch (e) { denied = String(e).includes(expected); }
    assert(denied, `Collection did not reject ${expected}`);
    await empty();
  };
  try {
    const initial = await invoke('nova_status');
    assert(!initial.account && !initial.installed, 'Collection used an account or installation');
    assert(initial.settings.offline_mode === (phase === 'collection-restore'), 'Unexpected collection offline setting');
    assert(pin.pins.length === 2, 'Collection fixture must have two explicitly pinned projects');
    await empty();
    // Exercise the rendered production UI, not a second suggestion-only IPC.
    const waitUi=async(predicate,label)=>{
      const until=Date.now()+90000;
      while(Date.now()<until) {if(predicate()) return;await new Promise(resolve=>setTimeout(resolve,100));}
      throw new Error(`Suggestion UI timed out: ${label}`);
    };
    const idle=()=>document.querySelector('.shell')?.dataset.busy==='false';
    const nav=document.querySelector('button[data-page="mods"]');assert(nav,'Missing real Mods navigation');nav.click();
    await waitUi(()=>idle() && document.querySelectorAll('[data-project-suggestion]').length===2,'local suggestions');
    const buttons=[...document.querySelectorAll('[data-project-suggestion]')];
    const projects=buttons.map(b=>b.dataset.projectSuggestion);
    assert(JSON.stringify([...projects].sort())===JSON.stringify(pin.pins.map(p=>p.metadata.project_id).sort()),'Rendered suggestions differ from explicit fixture projects');
    const consent=document.querySelector('input[data-modrinth-consent]');
    assert(consent && !consent.checked && buttons.every(b=>b.disabled),'Suggestions enabled without session metadata consent');
    buttons[0].click();assert(!document.querySelector('[data-modrinth-project]') && idle(),'Disabled suggestion triggered version selection/request');
    const suggestionUi={projects,disabled_without_consent:true,offline_blocked:phase==='collection-restore',results:[]};
    if(phase==='collection-fetch') {
      assert(!consent.disabled,'Online metadata consent unavailable');consent.click();
      for(const project of projects) {
        await waitUi(()=>idle() && !document.querySelector(`[data-project-suggestion="${project}"]`)?.disabled,'explicit consent');
        document.querySelector(`[data-project-suggestion="${project}"]`).click();
        await waitUi(()=>idle() && document.querySelector('[data-modrinth-project]')?.dataset.modrinthProject===project,'version metadata');
        const heading=document.querySelector('[data-modrinth-project]');
        const versions=[...document.querySelectorAll('input[data-modrinth-version]')];
        const license=document.querySelector('[data-modrinth-license]')?.textContent?.trim();
        assert(versions.length>0 && versions.length<=20 && versions.every(v=>!v.checked) && heading.dataset.versionSelection==='' && license,'Suggestion implicitly selected a version or omitted license/available releases');
        suggestionUi.results.push({project_id:project,versions:versions.map(v=>v.dataset.modrinthVersion),license,selected_version:heading.dataset.versionSelection});
        await empty();
      }
    } else {assert(consent.disabled,'Offline suggestion consent not disabled');}
    let checks = null, prepared;
    let selections = pin.pins.map(p => ({project_id: p.metadata.project_id, version_id: p.metadata.id, source_sha256: p.source_sha256}));
    const savedName='Native saved pins';
    const badId='0'.repeat(64);
    const initialSaved=await invoke('nova_modrinth_collection_list');
    assert(initialSaved.some(e=>e.id===badId && e.issue),'Damaged saved collection hidden');
    let savedId;
    if(phase==='collection-fetch') {
      for(const change of [{confirmed:false},{selections:[selections[0],selections[0]]},{selections:[{...selections[0],source_sha256:'bad'}]}]) {
        let denied=false;try {await invoke('nova_modrinth_collection_save',{name:savedName,selections,confirmed:true,...change});} catch {denied=true;}
        assert(denied,'Local collection accepted missing confirmation or invalid pins');
      }
      savedId=await invoke('nova_modrinth_collection_save',{name:savedName,selections,confirmed:true});
      assert(await invoke('nova_modrinth_collection_save',{name:savedName,selections:[...selections].reverse(),confirmed:true})===savedId,'Saved pins are not canonical/idempotent');
    } else {
      const found=initialSaved.find(e=>e.name===savedName && !e.issue);assert(found,'Saved pins did not survive offline restart');savedId=found.id;
    }
    const savedSnapshot=await invoke('nova_modrinth_collection_load',{id:savedId});
    assert(savedSnapshot.schema===1 && savedSnapshot.name===savedName && savedSnapshot.selections.length===2,'Saved pin snapshot incomplete');
    const ordered=xs=>[...xs].sort((a,b)=>a.project_id.localeCompare(b.project_id));
    const pinsOnly=xs=>ordered(xs).map(x=>[x.project_id,x.version_id,x.source_sha256]);
    assert(JSON.stringify(pinsOnly(savedSnapshot.selections))===JSON.stringify(pinsOnly(selections)),'Loaded pins differ from explicit API selection');
    selections=savedSnapshot.selections;
    for(const [command,args] of [['nova_modrinth_collection_load',{id:badId}],['nova_modrinth_collection_load',{id:'../escape'}],['nova_modrinth_collection_remove',{id:savedId,confirmed:false}]]) {
      let denied=false;try {await invoke(command,args);} catch {denied=true;}
      assert(denied,'Saved collection guard failed');
    }
    if(phase==='collection-restore') {
      await invoke('nova_modrinth_collection_remove',{id:savedId,confirmed:true});
      assert(!(await invoke('nova_modrinth_collection_list')).some(e=>e.id===savedId),'Metadata removal failed');
      assert(await invoke('nova_modrinth_collection_save',{name:savedName,selections,confirmed:true})===savedId,'Offline re-save changed pin identity');
    }
    const savedEvidence={id:savedId,snapshot:savedSnapshot,entries:await invoke('nova_modrinth_collection_list'),guards_checked:true};
    await empty();
    if (phase === 'collection-fetch') {
      await rejected({selections, consent: false}, 'Zustimmung');
      for (const p of pin.pins) {
        // Deliberately navigate by exact version ONLY, including missing project
        // and versions outside the ordinary latest-20 listing.
        const catalog = await invoke('nova_modrinth_versions', {projectId: null, versionId: p.metadata.id, consent: true});
        assert(catalog.project_id === p.metadata.project_id && catalog.title && catalog.license && catalog.versions.length === 1, 'Exact version navigation failed');
        assert(catalog.versions[0].version.id === p.metadata.id && catalog.versions[0].source_sha256 === p.source_sha256, 'Native exact metadata differs from independent pre-launch pin');
      }
      const stale = selections.map((choice, i) => i ? choice : {...choice, source_sha256: choice.source_sha256 === '0'.repeat(64) ? '1'.repeat(64) : '0'.repeat(64)});
      await rejected({selections: stale, consent: true}, 'Versionsmetadaten seit Auswahl verändert');
      const iris = selections.find(s => s.project_id === 'YL57xq9U');
      assert(iris, 'Missing explicit Iris fixture');
      await rejected({selections: [iris], consent: true}, 'Erforderliche Abhängigkeit');
      await rejected({selections: [iris, iris], consent: true}, 'Projekt doppelt');
      prepared = await invoke('nova_modrinth_prepare_set', {selections, consent: true});
      assert(prepared.archive_path === pin.archive_path, 'Collection did not use independently pinned canonical set hash');
      const repeat = await invoke('nova_modrinth_prepare_set', {selections: [...selections].reverse(), consent: true});
      assert(repeat.archive_path === prepared.archive_path && repeat.preview.source_sha256 === prepared.preview.source_sha256, 'Collection order/repeat changed immutable draft');
      await empty();
      checks = {consent: true, stale_pin: true, missing_dependency: true, duplicate: true, canonical_repeat: true, exact_navigation: true, no_jars: true};
      await invoke('nova_settings', {value: {...initial.settings, offline_mode: true}});
    } else {
      for (const [name, args] of [
        ['nova_modrinth_prepare_set', {selections, consent: true}], ['nova_modrinth_search', {query: 'iris', consent: true}],
        ['nova_modrinth_versions', {projectId: null, versionId: selections[0].version_id, consent: true}],
        ['nova_modrinth_prepare', {projectId: selections[0].project_id, versionId: selections[0].version_id, sourceSha256: selections[0].source_sha256, acknowledgeDependencies: true, consent: true}],
        ['nova_latest', {}], ['nova_login', {remember: false}], ['nova_install', {}], ['nova_repair', {}], ['nova_update_launcher', {}],
        ['nova_pack_instance_download', {archivePath: 'blocked.mrpack', sourceSha256: '0'.repeat(64), files: ['Blocked.jar'], consent: true}], ['nova_mrpack_download', {archivePath: pin.archive_path, sourceSha256: '0'.repeat(64), files: ['NotDownloaded.jar'], consent: true}],
      ]) {
        let denied = false;
        try { await invoke(name, args); } catch (e) { denied = String(e).includes('Offline-Modus aktiv'); }
        assert(denied, `Collection offline gate failed: ${name}`);
      }
    }
    const preview = await invoke('nova_mrpack_preview', {archivePath: pin.archive_path});
    assert(preview.blocked && !preview.has_overrides && preview.files.length === 2 && preview.files.every(row => row.downloadable && !row.artifact), 'Collection ZIP preview incomplete or JAR already present');
    assert(preview.files.every(row => selections.some(s => row.file === `mr-${s.project_id}-${s.version_id}.jar`)), 'Wrong collection files');
    if (prepared) assert(prepared.preview.source_sha256 === preview.source_sha256, 'Prepared collection did not roundtrip through native ZIP reader');
    await empty();
    await report({initial, status: await invoke('nova_status'), metadata_only: true, suggestions_ui:suggestionUi, saved_collection:savedEvidence, checks, archive_path: pin.archive_path,
      archive_source_sha256: preview.source_sha256, managed_dependencies: prepared?.managed_dependencies ?? null,
      offline_commands_blocked: phase === 'collection-restore' ? 12 : 0});
  } catch (e) { await report({error: String(e)}); }
}
