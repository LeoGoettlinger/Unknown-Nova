<script>
  import { onMount } from 'svelte';
  import { confirmationFocus } from './lib/confirmation-focus.js';
  import { projectSuggestions, suggestionRequest, suggestionResult } from './lib/suggestions.js';
  import { instanceSelectionBlocked, instanceArchiveRequest, selectedDependencyRequest, selectedDependencyResult } from './lib/instances.js';
  import { modpackDraft, selectionManifest } from './lib/modpacks.js';
  import { mrpackManifest, mrpackDownloadRequest, overrideRequest, instanceRows, instanceDownloadRequest, instanceOptionalFiles, instanceInstallRequest } from './lib/mrpack.js';
  import { chosenVersion, dependencyWarning, prepareRequest, dependencyLabel, addToCollection, collectionRequest, saveCollectionRequest, restoredCollection, collectionImportRequest, updateRequest, replacementTargets, replacementRequest } from './lib/modrinth.js';
  import { progressLabel, downloadSpeed } from './lib/progress.js';
  import { invoke, isTauri } from '@tauri-apps/api/core';
  import { listen } from '@tauri-apps/api/event';
  let initialized = false;
  let native = isTauri(), page = 'home', busy = false, running = false, message = '', failure = '';
  let status = null, latest = null, code = null, remember = false, logs = [], label = 'Bereit', progress = 0, max = 1, speed = 0;
  $: minecraftTarget=status?.minecraft || '26.2';
  $: packSupported=status?.modpacks_supported !== false;
  let localName = '', rememberLocal = false, processes = null, selectedPid = null;
  let modCatalog = null, selectedMods = {}, packName = 'Meine Nova-Mods', packText = '', pendingPackRemoval = null, pendingPackRemovalReturnTo = null;
  $: instanceBlocked = instanceSelectionBlocked(instances);
  let pendingInstanceArchive = null, instanceArchiveConfirmed = false;
  let instances = null, instancePlan = null, instanceConfirmed = false;
  let instanceSources = null, instanceOptions = {}, instanceDownloads = {}, instanceConsent = false, instanceDownloading = false;
  let overridePreview = null, overrideConfirmed = false, overridePrepared = null;
  let mrpackPath = '', mrPreview = null, mrOptional = {}, mrDownloadSelection = {}, mrNetworkConsent = false, mrDownloading = false;
  let modrinthQuery = '', modrinthHits = null, modrinthVersions = null, modrinthVersionId = '', modrinthConsent = false, modrinthAcknowledged = false, modrinthBusy = false;
  let modrinthCollection = [], savedCollections = null, collectionName = 'Meine Modrinth-Sammlung', pendingSavedCollection = null, savedCollectionConfirmed = false;
  let collectionText = '', collectionImportPreview = null, collectionImportConfirmed = false, collectionImportReturnTo = null;
  let dependencyReport = null, dependencyContext = null;
  let updateLocal = null, updateSelection = {}, updateResults = null;
  let replacementOld = '', replacementNew = '', replacementPreview = null, replacementConfirmed = false;
  $: replacementChoices = replacementTargets(updateLocal, replacementOld);
  $: modrinthChosen = chosenVersion(modrinthVersions, modrinthVersionId);
  $: localNameValid = /^[A-Za-z0-9_]{3,16}$/.test(localName);
  let preferences = { memory_mb: 4096, java_path: '', auto_update: true, offline_mode: false };
  const addLog = text => logs = [...logs.slice(-499), `${new Date().toLocaleTimeString('de-DE')}  ${text}`];
  async function refresh() { dependencyReport = null; dependencyContext = null; collectionImportConfirmed = false; pendingSavedCollection = null; savedCollectionConfirmed = false; pendingInstanceArchive = null; instanceArchiveConfirmed = false; status = await invoke('nova_status'); preferences = { ...status.settings }; instances = null; instances = status.modpacks_supported === false ? {selected:null,entries:[],archived:[],issues:[],archive_issues:[],selection_error:null} : await invoke('nova_pack_instances'); }
  async function action(task, startup = false) {
    if (!native || busy || (!initialized && !startup)) return;
    busy = true; failure = ''; message = ''; speed = 0; progress = 0; max = 1;
    try { await task(); } catch (e) { failure = String(e); addLog(failure); }
    finally { running = false; code = null; speed = 0; try { await refresh(); } catch (e) { failure ||= String(e); } finally { busy = false; } }
  }
  async function check() { latest = await invoke('nova_latest'); message = `Veröffentlicht: ${latest.version}`; }
  const login = () => action(async () => { await invoke('nova_login', { remember }); message = 'Microsoft-Konto angemeldet'; });
  const localProfile = () => action(async () => {
    await invoke('nova_offline_profile', { name: localName, remember: rememberLocal });
    message = 'Lokales Profil ausgewählt. Keine Microsoft-Anmeldung; kein Zugang zu authentifizierungspflichtigen Servern.';
  });
  const scanProcesses = () => action(async () => {
    processes = await invoke('nova_minecraft_processes'); selectedPid = null;
    message = `${processes.length} mögliche Minecraft-Clientprozesse erkannt. Prozessangaben sind keine Kompatibilitätsgarantie.`;
  });
  const useModCatalog = value => { clearReplacement(); pendingPackRemoval = null; modCatalog = value; packName = value.pack.name; selectedMods = modpackDraft(value); };
  const loadMods = () => action(async () => { if (!packSupported) throw new Error('Modpacks derzeit nur im 26.2-Launcherpfad.'); useModCatalog(await invoke('nova_modpack_status')); });
  const inspectDependencies = async (selected = false) => {
    if (!native || busy || !initialized || (selected && instanceBlocked)) return;
    dependencyReport=null;dependencyContext=null;
    let result=null;
    await action(async () => {
      if(selected) {
        const request=selectedDependencyRequest(instances);
        result=selectedDependencyResult(await invoke('nova_instance_dependencies',request),request.expectedInstanceId);
      } else {result=await invoke('nova_modpack_dependencies');}
      message='Gespeicherte Zusatzmods im gewählten Diagnoseumfang offline geprüft. Kein Download, keine Auswahländerung, keine Kompatibilitätsfreigabe.';
    });
    if (!failure) {
      // action() refreshed the catalog after IPC; do not redisplay a now-stale context.
      try {
        if(selected) selectedDependencyResult(result,selectedDependencyRequest(instances).expectedInstanceId);
        dependencyReport=selected ? result.report : result;
        dependencyContext=selected ? {instance_id:result.instance_id,context_sha256:result.context_sha256} : null;
      } catch(e) { failure=String(e);message='';addLog(failure); }
    }
  };
  const dependencyAssessment = value => ({satisfied_subset:'Im unterstützten Teilbereich erfüllt',version_mismatch:'Versionsabweichung',declared_break:'Deklarierter harter Konflikt',conflict_hint:'Deklarierter Konflikthinweis',not_triggered_subset:'Im Teilbereich nicht ausgelöst',advisory:'Optionaler Hinweis',unresolved:'Ungeklärt'})[value] || 'Ungeklärt';
  const savePack = () => action(async () => {
    useModCatalog(await invoke('nova_modpack_apply', {manifest: selectionManifest(modCatalog, packName, selectedMods)}));
    message = 'Modpack geprüft und gespeichert. Änderungen gelten beim nächsten regulären Spielstart.';
  });
  const importPack = () => action(async () => {
    useModCatalog(await invoke('nova_modpack_apply', {manifest: packText}));
    message = 'Lokales Modpack geprüft und ausgewählt. Keine Dateien heruntergeladen oder gelöscht.';
  });
  const archivePack = () => action(async () => {
    useModCatalog(await invoke('nova_modpack_library_save'));
    message = 'Aktuell gespeicherte Auswahl in der lokalen Bibliothek gesichert. Ungespeicherte Checkbox-Entwürfe wurden nicht übernommen.';
  });
  const loadLibraryPack = id => action(async () => {
    useModCatalog(await invoke('nova_modpack_library_load', {id}));
    message = 'Bibliotheksauswahl nach erneuter SHA-256- und Fabric-Metadatenprüfung aktiviert. Gilt beim nächsten Spielstart.';
  });
  const exportLibraryPack = id => action(async () => {
    packText = await invoke('nova_modpack_library_export', {id});
    message = 'Bibliotheksmanifest unten zum Kopieren bereit. Aktive Auswahl unverändert.';
  });
  const cancelLibraryRemoval = () => { pendingPackRemoval=null; };
  function beginLibraryRemoval(entry,event) { pendingPackRemovalReturnTo=event.currentTarget;pendingPackRemoval = entry.id; }
  const removeLibraryPack = () => action(async () => {
    if (!pendingPackRemoval) return;
    useModCatalog(await invoke('nova_modpack_library_remove', {id: pendingPackRemoval, confirmed: true}));
    message = 'Nur der Bibliothekseintrag entfernt. Aktive Auswahl, JARs und Welten bleiben unverändert.';
  });
  const modrinthAction = task => action(async () => { modrinthBusy = true; try { await task(); } finally { modrinthBusy = false; } });
  const searchModrinth = () => modrinthAction(async () => {
    modrinthHits = null; modrinthVersions = null; modrinthVersionId = ''; modrinthAcknowledged = false;
    modrinthHits = await invoke('nova_modrinth_search', {query: modrinthQuery, consent: modrinthConsent});
    message = `${modrinthHits.length} Modrinth-Treffer für Fabric 26.2. Keine Kompatibilitätsgarantie; keine JARs heruntergeladen.`;
  });
  const loadModrinthVersions = (projectId, versionId = null) => modrinthAction(async () => {
    modrinthVersions = null; modrinthVersionId = ''; modrinthAcknowledged = false;
    modrinthVersions = await invoke('nova_modrinth_versions', {projectId, versionId, consent: modrinthConsent});
  });
  const inspectSuggestion = projectId => modrinthAction(async () => {
    modrinthVersions = null; modrinthVersionId = ''; modrinthAcknowledged = false;
    const request = suggestionRequest(projectId,modrinthConsent,preferences.offline_mode);
    modrinthVersions = suggestionResult(projectId,await invoke('nova_modrinth_versions',request));
    message = 'Projektmetadaten geprüft. Keine Version vorausgewählt, keine JAR heruntergeladen oder aktiviert.';
  });
  const prepareModrinth = () => modrinthAction(async () => {
    const result = await invoke('nova_modrinth_prepare', prepareRequest(modrinthVersions, modrinthVersionId, modrinthConsent, modrinthAcknowledged));
    clearOverrides(); mrpackPath = result.archive_path; mrPreview = result.preview; mrOptional = {}; mrDownloadSelection = {}; mrNetworkConsent = false;
    message = 'Ausgewählte Version erneut gegen API-Metadaten geprüft und als lokaler Modpack-Entwurf unten vorbereitet. Noch kein JAR-Download und keine Aktivierung. Erforderliche Abhängigkeiten nicht automatisch ergänzt.';
  });
  function collectModrinth() {
    try { modrinthCollection = addToCollection(modrinthCollection, modrinthVersions, modrinthVersionId); failure = ''; message = 'Version nur in lokale Sitzungssammlung aufgenommen. Abhängigkeiten bewusst öffnen und ergänzen.'; }
    catch (e) { failure = String(e); }
  }
  const listCollections = () => action(async () => { savedCollections = await invoke('nova_modrinth_collection_list'); });
  const saveCollection = () => action(async () => {
    await invoke('nova_modrinth_collection_save',saveCollectionRequest(collectionName,modrinthCollection));
    savedCollections = await invoke('nova_modrinth_collection_list');
    message = 'Nur Projekt-/Versionskennungen und Metadatenpins lokal gespeichert. Keine Netzwerkzustimmung, JARs oder Aktivierung gespeichert.';
  });
  const exportCollection = entry => action(async () => {
    collectionImportPreview=null;collectionImportConfirmed=false;
    collectionText=JSON.stringify(await invoke('nova_modrinth_collection_load',{id:entry.id}),null,2);
    message='Nur gespeicherte Pins als JSON exportiert. Text bewusst kopieren; keine JARs, Konten oder Netzwerkfreigabe enthalten.';
  });
  const previewCollectionImport = event => {
    collectionImportReturnTo=event.currentTarget;
    return action(async () => {
      collectionImportPreview=null;collectionImportConfirmed=false;
      collectionImportPreview=await invoke('nova_modrinth_collection_import_preview',{text:collectionText});
      message='Import nur offline geprüft. Noch nicht gespeichert, geladen, heruntergeladen oder aktiviert.';
    });
  };
  const cancelCollectionImport = () => { collectionImportPreview=null;collectionImportConfirmed=false; };
  const cancelSavedCollection = () => { pendingSavedCollection=null;savedCollectionConfirmed=false; };
  const importCollection = () => action(async () => {
    const request=collectionImportRequest(collectionText,collectionImportPreview,collectionImportConfirmed);
    collectionImportPreview=null;collectionImportConfirmed=false;
    await invoke('nova_modrinth_collection_import',request);
    savedCollections=await invoke('nova_modrinth_collection_list');
    message='Pins ausschließlich in lokaler Bibliothek gespeichert. Sitzungssammlung unverändert; Laden, neue API-Prüfung und Downloads bleiben getrennt.';
  });
  function chooseSavedCollection(kind, entry, returnTo) { pendingSavedCollection={kind,id:entry.id,name:entry.name,returnTo}; savedCollectionConfirmed=false; }
  const applySavedCollection = () => action(async () => {
    if (!pendingSavedCollection || !savedCollectionConfirmed) throw new Error('Sammlungsaktion ausdrücklich bestätigen');
    const {kind,id}=pendingSavedCollection;pendingSavedCollection=null;savedCollectionConfirmed=false;
    if(kind==='load') {
      const saved=await invoke('nova_modrinth_collection_load',{id});
      modrinthCollection=restoredCollection(saved);collectionName=saved.name;modrinthVersions=null;modrinthVersionId='';modrinthAcknowledged=false;
      message='Sitzungssammlung ausdrücklich ersetzt. Gespeicherte Pins sind keine aktuelle API-/Lizenz-/Abhängigkeitsprüfung. Vor Entwurf erneut mit Zustimmung prüfen.';
    } else {
      await invoke('nova_modrinth_collection_remove',{id,confirmed:true});
      message='Nur gespeicherte Sammlungsmetadaten entfernt. Sitzungssammlung, Entwürfe, Mods und Welten unverändert.';
    }
    savedCollections=await invoke('nova_modrinth_collection_list');
  });
  const prepareModrinthCollection = () => modrinthAction(async () => {
    const result = await invoke('nova_modrinth_prepare_set', collectionRequest(modrinthCollection, modrinthConsent));
    clearOverrides(); mrpackPath = result.archive_path; mrPreview = result.preview; mrOptional = {}; mrDownloadSelection = {}; mrNetworkConsent = false;
    message = `Sammlung erneut gegen Metadatenpins geprüft: erforderliche Projekt-/Versionsverweise innerhalb der Sammlung erfüllt, deklarierte Konflikte geprüft. ${result.managed_dependencies.join(' · ')} Noch keine JARs heruntergeladen oder aktiviert. Keine Garantie für Versionsbereiche oder Konflikte mit anderen aktiven Mods; Fabric prüft beim Start.`;
  });
  const loadUpdateLocal = () => action(async () => {
    clearReplacement(); replacementOld = ''; replacementNew = ''; updateLocal = null;
    updateResults = null; updateSelection = {}; updateLocal = await invoke('nova_modrinth_local');
    message = 'Downloadherkunft ausschließlich lokal eingelesen. Noch keine API-Abfrage; Herkunft wird vor der Updateprüfung zusätzlich an SHA-256/SHA-512 und API-Metadaten geprüft.';
  });
  const checkModUpdates = () => modrinthAction(async () => {
    updateResults = null;
    updateResults = await invoke('nova_modrinth_updates', updateRequest(updateLocal || [], updateSelection, modrinthConsent));
    message = 'Bewusste Versionsprüfung beendet. Ergebnisse unten beachten; Fehler sind kein „aktuell“. Keine JARs heruntergeladen, ersetzt oder aktiviert.';
  });
  function clearReplacement() { replacementPreview = null; replacementConfirmed = false; }
  const inspectReplacement = () => action(async () => {
    clearReplacement();
    replacementPreview = await invoke('nova_modrinth_replacement_preview', {oldFile: replacementOld, newFile: replacementNew});
    message = 'Versionswechsel lokal geprüft, noch nichts geändert. Herkunft ist keine Signatur; kein API-/Versionsbereichs-Kompatibilitätsurteil. Gesamte Änderung unten prüfen.';
  });
  const applyReplacement = () => action(async () => {
    const request = replacementRequest(replacementPreview, replacementConfirmed);
    clearReplacement();
    const result = await invoke('nova_modrinth_replacement_apply', request);
    useModCatalog(result.catalog); updateLocal = null; updateResults = null; updateSelection = {}; replacementOld = ''; replacementNew = '';
    message = `Genau eine aktive Datei gewechselt; übrige Auswahl erhalten. Vorherige Auswahl als Bibliothekseintrag ${result.backup_id} gesichert. Beide JARs bleiben erhalten. Gilt beim nächsten Spielstart; Rückwechsel ausdrücklich lokal prüfen oder Bibliothek laden.`;
  });
  function clearOverrides() { instanceSources = null; instanceOptions = {}; instanceDownloads = {}; instanceConsent = false; instancePlan = null; instanceConfirmed = false; overridePreview = null; overrideConfirmed = false; overridePrepared = null; }
  const inspectOverrides = () => action(async () => {
    clearOverrides(); overridePreview = await invoke('nova_mrpack_overrides_preview', {archivePath: mrpackPath});
    message = 'Override-Inhalte offline geprüft und gehasht; noch nichts geschrieben. Bestehende Pack-Download-/Aktivierungssperren bleiben unverändert.';
  });
  const prepareOverrides = () => action(async () => {
    const request = overrideRequest(overridePreview, overrideConfirmed); overrideConfirmed = false; overridePrepared = null;
    overridePrepared = await invoke('nova_mrpack_overrides_prepare', {archivePath: mrpackPath, ...request});
    message = 'Override-Daten ausschließlich isoliert vorbereitet. Keine vollständige Packinstallation, kein Download, keine aktive Datei oder Auswahl verändert.';
  });
  const inspectInstanceSources = () => action(async () => {
    instanceSources = null; instanceOptions = {}; instancePlan = null; instanceConfirmed = false; instanceDownloads = {}; instanceConsent = false;
    instanceSources = await invoke('nova_pack_instance_sources', {archivePath: mrpackPath});
    message = 'Vollständigen Packinhalt offline geprüft. Fehlende Pflichtmods separat wählen und herunterladen; keine Installation/Auswahl.';
  });
  const downloadInstanceSources = () => action(async () => {
    const request = instanceDownloadRequest(instanceSources, instanceDownloads, instanceConsent);
    const previousPin = instanceSources.overrides.source_sha256;
    instanceDownloading = true; instancePlan = null; instanceConfirmed = false;
    try {
      instanceSources = await invoke('nova_pack_instance_download', {archivePath: mrpackPath, ...request});
      message = 'Pack-JARs heruntergeladen und geprüft, aber nicht installiert oder ausgewählt. Anschließend Instanz erneut prüfen und separat installieren.';
    } finally {
      instanceDownloading = false; instanceDownloads = {}; instanceConsent = false;
      try { instanceSources = await invoke('nova_pack_instance_sources', {archivePath: mrpackPath}); if (instanceSources.overrides.source_sha256 !== previousPin) instanceOptions = {}; } catch { instanceSources = null; instanceOptions = {}; }
    }
  });
  function changeInstanceOptions() { instancePlan = null; instanceConfirmed = false; instanceDownloads = {}; instanceConsent = false; }
  const previewInstance = () => action(async () => {
    instancePlan = null; instanceConfirmed = false;
    instancePlan = await invoke('nova_pack_instance_options_preview', {archivePath: mrpackPath, optionalFiles: instanceOptionalFiles(instanceSources, instanceOptions)});
  });
  const installInstance = () => action(async () => {
    if (!instancePlan) throw new Error('Instanz erneut prüfen');
    const request = instanceInstallRequest(instancePlan, instanceSources, instanceOptions, instanceConfirmed); instanceConfirmed = false;
    const entry = await invoke('nova_pack_instance_options_install', {archivePath: mrpackPath, ...request});
    instancePlan = null; message = `Pack separat installiert: ${entry.directory}. Noch nicht ausgewählt. Nur Pflichtmods und ausdrücklich gewählte optionale Mods installiert; Standardinstanz unverändert.`;
  });
  const cancelInstanceArchive = () => { pendingInstanceArchive=null;instanceArchiveConfirmed=false; };
  function beginInstanceArchive(kind, entry, returnTo) { pendingInstanceArchive = {kind, id:entry.id, name:entry.name,returnTo}; instanceArchiveConfirmed = false; }
  const applyInstanceArchive = () => action(async () => {
    const request=instanceArchiveRequest(instances,pendingInstanceArchive,instanceArchiveConfirmed);
    const kind=pendingInstanceArchive.kind; pendingInstanceArchive=null; instanceArchiveConfirmed=false;
    await invoke(kind==='archive' ? 'nova_pack_instance_archive' : 'nova_pack_instance_restore',request);
    message=kind==='archive' ? 'Instanz mitsamt Welten und Konfigurationen archiviert. Nichts gelöscht; Startauswahl unverändert.' : 'Instanz wiederhergestellt. Nicht automatisch ausgewählt; keine vorhandenen Daten überschrieben.';
  });
  const selectInstance = id => action(async () => {
    await invoke('nova_pack_instance_select', {id});
    message = id ? 'Isolierte Instanz für den nächsten Spielstart ausgewählt.' : 'Standardinstanz für den nächsten Spielstart ausgewählt.';
  });
  const previewMrpack = () => action(async () => {
    clearOverrides(); mrPreview = null; mrOptional = {}; mrDownloadSelection = {}; mrNetworkConsent = false;
    mrPreview = await invoke('nova_mrpack_preview', {archivePath: mrpackPath});
    message = 'Archiv offline gelesen; aktive Auswahl unverändert. SHA-512-Zuordnung ist keine Kompatibilitätsgarantie.';
  });
  const downloadMrpack = () => action(async () => {
    const request = mrpackDownloadRequest(mrPreview, mrDownloadSelection, mrNetworkConsent);
    mrDownloading = true;
    try {
      mrPreview = await invoke('nova_mrpack_download', {archivePath: mrpackPath, ...request});
      message = 'Ausgewählte JARs heruntergeladen und geprüft. Keine Aktivierung; aktive Auswahl unverändert. Anschließend lokale Auswahl ausdrücklich übernehmen.';
    } finally {
      // On cancellation/error some fully checked JARs may already be present.
      // Never retain an old approval or silently select newly downloaded optional mods.
      mrDownloading = false; mrNetworkConsent = false; mrDownloadSelection = {}; mrOptional = {};
      try { mrPreview = await invoke('nova_mrpack_preview', {archivePath: mrpackPath}); } catch { mrPreview = null; }
    }
  });
  const adoptMrpack = () => action(async () => {
    useModCatalog(await invoke('nova_modpack_apply', {manifest: mrpackManifest(mrPreview, mrOptional)}));
    message = 'Lokale Modpack-JAR-Auswahl nach Hash-/Fabric-Prüfung übernommen. Kein Download, keine Overrides oder Welten übernommen. Gilt beim nächsten Spielstart.';
  });
  const verifyFiles = () => action(async () => {
    const result = await invoke('nova_verify_files');
    message = `${result.managed_files} verwaltete Nova-/Fabric-Dateien und ${result.additional_mods} ausgewählte Zusatzmods geprüft. Keine vollständige Minecraft-/Java-Cacheprüfung.`;
  });
  const repair = () => action(async () => { page = 'logs'; await invoke('nova_repair'); message = 'Installierte Clientversion geprüft/repariert. Kein Versionswechsel; beschädigter alter Releaseordner gegebenenfalls unter recovery erhalten. Zusatzmods, Welten und Einstellungen unverändert.'; });
  const install = () => action(async () => { page = 'logs'; await invoke('nova_install'); message = 'Client geprüft und installiert. Beim ersten Spielstart werden Minecraft, Fabric und Java vorbereitet.'; });
  const play = offline => action(async () => { page = 'logs'; label = offline ? 'Installierten Client vorbereiten (offline)' : 'Updates prüfen und Spiel vorbereiten'; await invoke('nova_play', { offline }); label = 'Spiel beendet'; });
  onMount(() => {
    if (!native) return;
    const listeners = [];
    let disposed = false;
    const subscribe = async (name, handler) => { const unlisten = await listen(name, handler); if (disposed) unlisten(); else listeners.push(unlisten); };
    (async () => {
      await subscribe('nova-log', e => addLog(e.payload));
      await subscribe('nova-device-code', e => code = e.payload);
      await subscribe('nova-running', () => { running = true; label = 'Minecraft läuft'; });
      await subscribe('nova-progress', e => {
        const p = e.payload;
        if (p.type === 'label') { label = progressLabel(p.value); addLog(label); }
        if (p.type === 'max') max = Math.max(1, p.value);
        if (p.type === 'progress') progress = p.value;
        if (p.type === 'speed') speed = p.value;
      });
      await refresh();
      await action(async () => {
        try { await invoke('nova_restore_account'); } catch (e) { failure = String(e); addLog(failure); }
        await refresh();
        if (!preferences.offline_mode) try { await check(); } catch (e) { addLog(`Releaseprüfung: ${e}`); message = 'Kein aktueller Release abrufbar. Ein installierter Client bleibt verfügbar.'; }
        if (!preferences.offline_mode && status.self_update_configured && preferences.auto_update) { await invoke('nova_update_launcher'); }
      }, true);
    })().catch(e => failure = String(e)).finally(() => initialized = true);
    return () => { disposed = true; listeners.forEach(fn => fn()); };
  });
</script>

<svelte:head><title>Unknown Nova Launcher</title></svelte:head>
<a class="skip-link" href="#main-content">Zum Inhalt springen</a>
<div class="shell" data-ready={initialized} data-busy={busy || (native && !initialized)}>
  <aside>
    <a class="brand" href="#home" on:click={() => page = 'home'} aria-label="Unknown Nova Startseite"><span class="mark">N<span>✦</span></span><span>UNKNOWN<br/><strong>NOVA</strong></span></a>
    <div class="eyebrow">LAUNCHER · {minecraftTarget}</div>
    <nav aria-label="Hauptnavigation">
      {#each [['home', '◈', 'Spielen'], ['account', '◎', 'Konten & Profile'], ['inject', '⤴', 'Inject'], ['mods', '▦', 'Mods & Modpacks'], ['settings', '⚙', 'Einstellungen'], ['logs', '≡', 'Startprotokoll'], ['about', '↗', 'Über & Lizenzen']] as [id, icon, title]}
        <button disabled={id === 'mods' && !packSupported} data-page={id} class:active={page === id} aria-current={page === id ? 'page' : undefined} aria-label={title} on:click={() => { page = id; if (id === 'mods') loadMods(); }}><span aria-hidden="true">{icon}</span>{title}</button>
      {/each}
    </nav>
    <div class="sidebar-bottom"><span class="status-dot"></span> {native ? 'Native Anwendung' : 'Browser-Vorschau'}<small>v{status?.launcher_version || '0.1.0-dev'} · Fabric / Java 25</small></div>
  </aside>
  <main id="main-content" tabindex="-1">
    <header><div><span class="eyebrow">DEIN CLIENT. DEINE INSTANZ.</span><p>Willkommen bei Unknown Nova</p></div><button class="account-badge" aria-label={`Konten und Profile: ${status?.account?.name || 'Nicht angemeldet'}`} on:click={() => page = 'account'}><span class="avatar">{status?.account?.name?.[0]?.toUpperCase() || 'N'}</span>{status?.account?.name || 'Nicht angemeldet'}</button></header>
    {#if !native}<div class="notice">Design-Vorschau im Browser. Installation, Anmeldung und Spielstart sind nur in der nativen Anwendung verfügbar; hier werden keine Aktionen simuliert.</div>{/if}
    {#if status?.preview_channel}<div class="notice" role="status"><strong>Vorabversion · Preview-Kanal</strong><p>Dieser Launcher kann ausdrücklich auch veröffentlichte Nova-Vorabversionen installieren. Minecraft {minecraftTarget}; keine vollständige Produkt-/Hardwarefreigabe oder Live-Injection. Unsignierte Pakete haben kein automatisches Launcher-Selbstupdate.</p></div>{/if}
    {#if status?.minecraft === '26.3'}<div class="notice" role="status" data-target-scope><strong>26.3 · getrennter, experimenteller Clientpfad</strong><p>Eigene Einstellungen, Installation und Welten unter targets/26.3. Nur verwalteter Nova-Client und Fabric-API; Modpacks/Zusatzmods bleiben bis zum eigenen Port gesperrt. Kein veröffentlichter neuer Release wird vorgetäuscht.</p></div>{/if}
    {#if preferences.offline_mode}<div class="notice" role="status">Offline-Modus aktiv. Nur vorbereitete Spieldateien verwenden; ein lokales Profil oder zuvor gemerktes Microsoft-Konto ist erforderlich.</div>{/if}
    {#if failure}<div class="notice error" role="alert"><strong>Vorgang nicht abgeschlossen</strong><p>{failure}</p></div>{/if}
    {#if message}<div class="notice" role="status">{message}</div>{/if}
    <section class="panel" aria-label="Spielinstanz">
      <h3>Spielinstanz · {instanceBlocked ? 'Auswahl prüfen' : instances?.selected ? instances.entries.find(e => e.id === instances.selected)?.name || 'Auswahl prüfen' : 'Standardinstanz'}</h3>
      <p>Spielen und Dateiprüfung verwenden diese Auswahl. Zusatzmodauswahl/Bibliothek unten gelten nur für die Standardinstanz. Isolierte Packs besitzen eigene Modkopien, Konfigurationen und Welten; Nova/Fabric und Laufzeitcache werden geteilt. Keine garantierte Modkompatibilität.</p>
      {#if instances?.selection_error}<p class="notice error" role="alert">{instances.selection_error}</p>{/if}
      {#if instances?.issues?.length}<div class="notice" role="status"><strong>Instanzen benötigen Prüfung</strong><ul>{#each instances.issues as issue}<li>{#if issue.id}<code>{issue.id}</code> · {/if}{issue.message}</li>{/each}</ul><p>Keine Dateien werden gelöscht oder automatisch repariert. Eine gesunde Instanz oder die Standardinstanz kannst du ausdrücklich auswählen; defekte Daten bleiben erhalten.</p></div>{/if}
      <div class="row"><button disabled={!native || !initialized || busy} on:click={() => action(async () => { message = 'Instanzliste erneut geprüft; keine Daten verändert.'; })}>Instanzliste neu prüfen</button><button disabled={!native || !initialized || busy} on:click={() => selectInstance(null)}>Standardinstanz auswählen</button>
      {#each instances?.entries || [] as entry (entry.id)}<button disabled={!native || busy || (!instanceBlocked && instances?.selected === entry.id)} on:click={() => selectInstance(entry.id)}>{entry.name} · {entry.id.slice(0, 8)}</button><button data-instance-archive={entry.id} disabled={!native || busy || instanceBlocked || instances?.selected === entry.id} on:click={event => beginInstanceArchive('archive',entry,event.currentTarget)}>Archivieren · {entry.name}</button>{/each}</div>
      <h4>Archivierte Packinstanzen</h4><p>Archivieren verschiebt die ganze Instanz einschließlich Welten und Konfigurationen in archived-pack-instances. Kein Backup auf einem anderen Datenträger, keine Platzfreigabe und keine Löschung. Ausgewählte Instanzen zuerst abwählen; beschädigte Daten weiterhin manuell prüfen. Je höchstens 16 aktive und archivierte Einträge.</p>
      {#each instances?.archived || [] as entry (entry.id)}<button data-instance-restore={entry.id} disabled={!native || busy || instanceBlocked || instances?.entries.some(e => e.id === entry.id)} on:click={event => beginInstanceArchive('restore',entry,event.currentTarget)}>Wiederherstellen · {entry.name} · {entry.id.slice(0,8)}</button>{/each}
      {#each instances?.archive_issues || [] as issue}<p class="notice" role="status">Archiv: {issue.id || 'Verzeichnis'} · {issue.message}</p>{/each}
      {#if pendingInstanceArchive}<div class="notice" role="group" aria-labelledby="instance-archive-heading" data-instance-pending={pendingInstanceArchive.kind} use:confirmationFocus={{returnTo:pendingInstanceArchive.returnTo,busy,cancel:cancelInstanceArchive}}><h3 id="instance-archive-heading" data-confirmation-heading tabindex="-1">{pendingInstanceArchive.kind === 'archive' ? 'Archivieren' : 'Wiederherstellen'}: {pendingInstanceArchive.name}</h3><p><code>{pendingInstanceArchive.id}</code></p><label class="check"><input type="checkbox" data-instance-confirm bind:checked={instanceArchiveConfirmed} disabled={busy}/> Ich bestätige das Verschieben dieser gesamten Instanz. Welten bleiben erhalten; keine automatische Startauswahl und kein Überschreiben.</label><div class="row"><button data-instance-apply disabled={!native || busy || !instanceArchiveConfirmed} on:click={applyInstanceArchive}>Verschieben bestätigen</button><button data-instance-cancel disabled={busy} on:click={cancelInstanceArchive}>Abbrechen · nichts verschieben</button></div></div>{/if}
    </section>
    {#if code}
      <section class="device" role="status"><span class="eyebrow">SICHERE MICROSOFT-ANMELDUNG</span><h2>Bestätige die Anmeldung im Browser</h2><p>Code nur auf der offiziellen Microsoft-Seite eingeben. Keine Passwörter im Launcher.</p><strong class="code">{code.code}</strong><button class="primary" on:click={() => invoke('nova_open_microsoft', { url: code.url }).catch(e => failure = String(e))}>Microsoft-Seite öffnen ↗</button><p class="muted">{code.url} · Warte auf Bestätigung …</p><button on:click={() => invoke('nova_cancel_login')}>Anmeldung abbrechen</button></section>
    {/if}
    {#if page === 'home'}
      <section class="hero"><div class="orb orb-one"></div><div class="orb orb-two"></div><div class="hero-content"><span class="pill">UNKNOWN NOVA CLIENT</span><h1>Ein neuer<br/>Horizont<span>.</span></h1><p>Eigenes modulares Grundgerüst.<br class="desktop"/> Donor-Ports erst nach Herkunfts- und Versionsprüfung.</p><div class="hero-meta"><span>✦ Minecraft {minecraftTarget}</span><span>Fabric Loader</span><span>Java 25</span></div></div><div class="nova-art" aria-hidden="true">N<span>✧</span></div></section>
      <div class="section-title"><h2>Bereit für die nächste Session</h2><span class="muted">STABILER RELEASEKANAL</span></div>
      <section class="launch-card"><div class="client-icon">N</div><div class="client-info"><h3>Unknown Nova <span class="tag">FABRIC</span></h3><p>{status?.installed ? `Installiert: ${status.installed.manifest.version}` : 'Noch kein Client installiert'}{latest ? ` · Verfügbar: ${latest.version}` : ''}</p><small>SHA-256-geprüfte Nova-Dateien · getrennte Instanzdaten</small></div><button class="primary launch" disabled={!native || !initialized || busy || instanceBlocked || !status?.account} on:click={() => play(preferences.offline_mode)}>{busy ? 'Vorgang läuft …' : 'Spielen'} <span>→</span></button></section>
      <div class="secondary-actions"><button disabled={!native || !initialized || busy} on:click={() => action(check)}>Nach Releases suchen</button><button disabled={!native || !initialized || busy} on:click={install}>Client installieren / aktualisieren</button><button disabled={!native || !initialized || busy || instanceBlocked || !status?.installed || !status?.account} on:click={() => play(true)}>Installierten Client offline starten</button><button disabled={!native || !initialized || busy || instanceBlocked || !status?.installed} on:click={verifyFiles}>Nova-/Zusatzmod-Dateien prüfen</button><button disabled={!native || !initialized || busy || !status?.installed || preferences.offline_mode} on:click={repair}>Installierte Version reparieren</button></div>
      {#if !status?.account}<p class="hint">Zum Spielen zuerst unter „Konten & Profile“ ein Microsoft-Konto oder lokales Offline-Profil auswählen.</p>{/if}
      <div class="info-grid"><article><span class="mini-icon">↻</span><h3>Updates vor dem Start</h3><p>Standardmäßig wird der neueste veröffentlichte Client geprüft. Bei Fehlern wird kein angeblich aktueller Stand vorgetäuscht.</p></article><article><span class="mini-icon">◇</span><h3>Deine Daten bleiben deine</h3><p>Eigene Instanz, keine automatische Übernahme oder Löschung deiner anderen Mods, Welten oder Profile.</p></article><article><span class="mini-icon">⌁</span><h3>Kein Nova-Backend</h3><p>Releases über GitHub. Microsoft und Mojang für Anmeldung und Spieldateien. Einzelspieler ohne zusätzliche Servermod.</p></article></div>
      <p class="footnote">Entwicklungsstand: ausgewählte Integrationen, kein vollständiger Zusammenschluss aller Upstream-Funktionen.</p>
    {:else if page === 'account'}
      <div class="page-heading"><span class="eyebrow">IDENTITÄT & DATENSCHUTZ</span><h1>Deine Identität. Deine Wahl.</h1><p>Microsoft für authentifizierte Sitzungen. Lokale Profile ohne Anmeldung für Einzelspieler und Server, die solche Profile ausdrücklich zulassen.</p></div>
      <section class="panel"><h2>Microsoft Java Edition</h2>{#if status?.account}<p class="profile-status">Aktiv: <strong>{status.account.name}</strong> · {status.account.microsoft ? 'Microsoft-Konto' : 'Lokales Offline-Profil'}</p>{/if}<p>Ein gültiges Minecraft-Java-Profil ist erforderlich. Es gibt kein zusätzliches Nova- oder LiquidBounce-Premiumkonto.</p><label class="check"><input type="checkbox" bind:checked={remember} disabled={busy}/> Anmeldung im Betriebssystem-Kontospeicher merken</label><p class="muted">Ohne diese Auswahl bleiben Tokens nur in dieser Sitzung. Ist kein sicherer Kontospeicher verfügbar, gibt es keinen Klartext-Fallback.</p><div class="row"><button class="primary" disabled={!native || !initialized || busy} on:click={login}>Mit Microsoft anmelden ↗</button><button disabled={!native || !initialized || busy || !status?.account} on:click={() => action(() => invoke('nova_logout'))}>Konto lokal abmelden</button></div></section>
      <section class="panel local-profile"><span class="eyebrow">OHNE ZUSÄTZLICHES KONTO</span><h2>Lokales Offline-Profil</h2><p>Kein Passwort, keine Token, keine Nova-Registrierung. Der Name bestimmt eine stabile lokale Spieler-ID. Ein anderer Name kann zu anderen Inventaren und Spielerzuordnungen führen.</p><form on:submit|preventDefault={localProfile}><label class="field">Spielername<input bind:value={localName} placeholder="Dein_Nova_Name" minlength="3" maxlength="16" pattern="[A-Za-z0-9_]{3,16}" autocomplete="off" spellcheck="false" disabled={busy} required/></label><p class="muted">3–16 Zeichen: Buchstaben ohne Umlaute, Zahlen und Unterstrich.</p><label class="check"><input type="checkbox" bind:checked={rememberLocal} disabled={busy}/> Lokalen Namen auf diesem Gerät merken (kein Geheimnis, unverschlüsselte Profilauswahl)</label><button class="primary" type="submit" disabled={!native || !initialized || busy || !localNameValid}>Lokales Profil verwenden</button></form><p class="hint">Kein Ersatz für eine gültige Online-Authentifizierung. Ein lokales Profil umgeht keine Serverprüfung. Ohne „merken“ bleibt der Name nur für diese Sitzung; ein altes Microsoft-Konto wird danach nicht automatisch ausgewählt. Bereits gespeicherte Microsoft-Tokens bleiben bis zum Abmelden im OS-Speicher.</p><p class="muted">Offline-Profil und Offline-Modus sind getrennt: Spieldateien müssen zuerst vollständig vorhanden sein. Neue Downloads und Updates benötigen weiterhin Internet.</p></section>
      <section class="panel"><h3>Offline starten</h3><p>Mit einem lokalen Profil oder einem zuvor gemerkten Microsoft-Konto und vollständiger Vorbereitung kann der installierte Client im Einzelspieler offline gestartet werden. Kein Ersatz für Spielbesitz; Online-Multiplayer und externe Medien benötigen weiterhin Internet.</p></section>
    {:else if page === 'inject'}
      <div class="page-heading"><span class="eyebrow">UNKNOWN NOVA · INSTANZEN</span><h1>Inject<span class="mint">.</span></h1><p>Lokale Minecraft-Prozesse erkennen. Fähigkeiten ehrlich prüfen, statt einen erfolgreichen Inject vorzutäuschen.</p></div>
      <section class="panel injection-policy"><span class="pill">LIVE-INJECTION NICHT VERFÜGBAR</span><h2>Fabric startet vor den Spielklassen.</h2><p>Unser Client verwendet Mixins und frühe Fabric-Einstiegspunkte. Bereits geladene Spielklassen lassen sich damit nicht vollständig und zuverlässig nachträglich umbauen. Aktuell gibt es keinen geprüften Hot-Load-Agenten.</p><p>Diese Ansicht liest nur Prozessinformationen. Sie hängt keinen Agenten an, schreibt nicht in Prozessspeicher und beendet oder verändert keine laufende Instanz.</p><div class="row"><button class="primary" disabled={!native || !initialized || busy} on:click={scanProcesses}>Lokale Instanzen suchen</button><button on:click={() => page = 'home'}>Zum getrennten Nova-Start →</button></div></section>
      <div class="version-grid"><article class="panel"><span class="tag">26.2</span><h3>Buildpfad geprüft</h3><p>Für die bisher integrierten Funktionen. Keine Live-Injection.</p></article><article class="panel"><span class="tag">26.3</span><h3>Mod-CI geprüft · Launcherpfad experimentell</h3><p>Getrennter Start über --minecraft-target=26.3, nur verwaltete Kernmods. Keine Live-Injection oder Gesamtfreigabe. Eine Prozess-Versionsangabe beweist keine Kompatibilität.</p></article></div>
      {#if processes !== null}<section class="panel"><h2>Erkannte Clientprozesse <span class="muted">{processes.length}</span></h2><p class="muted">Nur PID, erkannter Einstiegspunkt und begrenzte Versionsangabe werden angezeigt; keine vollständigen Startargumente oder Zugriffstokens. Fehlende Rechte oder andere Startverfahren können die Erkennung verhindern.</p>{#if processes.length === 0}<p>Keine erkennbaren Minecraft-Clientprozesse gefunden.</p>{/if}<div class="process-list">{#each processes as instance}<button class="process-card" class:selected={selectedPid === instance.pid} on:click={() => selectedPid = instance.pid} aria-pressed={selectedPid === instance.pid}><span class="process-icon">◈</span><span><strong>{instance.loader} · PID {instance.pid}</strong><small>Gemeldete Version: {instance.reported_version} · nicht unabhängig verifiziert</small></span><span class="tag">{instance.version_verified_for_nova ? '26.2-ZIEL' : 'UNGEPRÜFT'}</span></button>{/each}</div>{#if selectedPid !== null}<div class="notice">PID {selectedPid} ausgewählt. Live-Injection ist für diesen Client nicht verfügbar. Speichere deine Welt selbst; ein regulärer Nova-Start ist eine getrennte Aktion und kein Inject.</div>{/if}<button disabled>Live-Injection nicht verfügbar</button></section>{/if}
    {:else if page === 'mods'}
      <div class="page-heading"><span class="eyebrow">UNKNOWN NOVA · MODVERWALTUNG</span><h1>Deine Mods. Dein Modpack.</h1><p>Zusätzliche lokale Fabric-Mods für 26.2 bewusst auswählen. Nova und Fabric API bleiben getrennt verwaltet und können hier nicht ersetzt werden.</p></div>
      <section class="panel"><h2>Zusatzmods vorbereiten</h2><p>Nur vertrauenswürdige Mods verwenden: Eine JAR ist ausführbarer Code mit deinen Benutzerrechten. Lege passende Fabric-JARs im Zusatzmodordner ab. Neue oder veränderte Dateien werden nicht automatisch freigegeben. Dateinamen: Buchstaben, Zahlen, Minus, Unterstrich, Punkt und Plus; keine Leerzeichen oder Pfade.</p><div class="row"><button disabled={!native || !initialized || busy} on:click={() => action(() => invoke('nova_modpack_folder'))}>Zusatzmodordner öffnen ↗</button><button disabled={!native || !initialized || busy} on:click={loadMods}>Dateien neu prüfen</button></div><code>{modCatalog?.directory || 'custom-mods/26.2 im isolierten Nova-Datenverzeichnis'}</code><p class="hint">Kein automatisches Modrinth-/Marketplace-Tracking, kein fremder Premiumdienst und kein Nova-Backend. Kein Löschen oder Leeren deines normalen Mods-/Weltordners. Mods, die du manuell in instances/default/mods ablegst, lädt Fabric unabhängig von dieser Auswahl.</p></section>
      {#if modCatalog}
        <section class="panel"><h2>Aktive Zusammenstellung</h2><label class="field">Modpackname<input bind:value={packName} maxlength="64" disabled={busy}/></label><p class="muted">Gespeichert: {modCatalog.pack.name} · {modCatalog.pack.mods.length} Zusatzmods. Checkboxen sind ein Entwurf, bis du ausdrücklich speicherst. Abhängigkeiten und Versionsbereiche prüft Fabric beim Start; diese Liste ist keine Kompatibilitätsgarantie.</p>
          {#if modCatalog.files.length === 0}<p>Noch keine Zusatz-JARs vorhanden. Nova und Fabric API funktionieren ohne zusätzliches Modpack.</p>{/if}
          <div class="mod-list">{#each modCatalog.files as row (row.artifact.file)}
            <label class="mod-row"><input type="checkbox" bind:checked={selectedMods[row.artifact.file]} disabled={busy || !row.present}/><span><strong>{row.artifact.file}</strong><small>{row.present ? `${row.artifact.size} Bytes` : 'FEHLT – Auswahl korrigieren'}{row.changed && row.present ? ' · GEÄNDERT – vor erneutem Aktivieren prüfen' : ''}</small><code>SHA-256: {row.artifact.sha256}</code></span></label>
          {/each}</div>
          <div class="row"><button class="primary" disabled={!native || busy || !packName.trim()} on:click={savePack}>Auswahl prüfen und speichern</button><button disabled={busy} on:click={() => selectedMods = {}}>Alle im Entwurf abwählen</button><button disabled={busy} on:click={() => packText = JSON.stringify(modCatalog.pack, null, 2)}>Gespeichertes Modpack exportieren ↓</button></div>
        </section>
        <section class="panel"><h2>Lokale Modpack-Bibliothek <span class="muted">{modCatalog.library.length}/64</span></h2><p>Mehrere benannte Auswahlen für dieselbe Nova-Instanz behalten. Gesichert wird nur die aktuell gespeicherte Auswahl, kein Checkbox-Entwurf. Keine JAR-Kopien, Downloads, Welten oder Kontodaten. Referenzierte Dateien müssen zum Aktivieren weiterhin unverändert im Zusatzmodordner liegen.</p>
          <button disabled={!native || busy} on:click={archivePack}>Aktuell gespeicherte Auswahl in Bibliothek sichern</button>
          {#if modCatalog.library.length === 0}<p class="muted">Noch keine Auswahlen gesichert.</p>{/if}
          <div class="library-list">{#each modCatalog.library as entry (entry.id)}
            <article class="library-entry"><h3>{entry.name || 'Ungültiger Bibliothekseintrag'} {#if entry.active}<span class="tag">AKTIV</span>{/if}</h3>
              <p class="muted">{entry.error || `${entry.mod_count} Zusatzmods · 26.2 · Fabric`}</p><code>{entry.id}</code>
              <div class="row"><button disabled={!native || busy || !!entry.error} on:click={() => loadLibraryPack(entry.id)}>Prüfen & aktivieren</button><button disabled={!native || busy || !!entry.error} on:click={() => exportLibraryPack(entry.id)}>Manifest exportieren ↓</button><button data-library-remove={entry.id} disabled={!native || busy} on:click={event => beginLibraryRemoval(entry,event)}>Bibliothekseintrag entfernen…</button></div>
              {#if pendingPackRemoval === entry.id}<div class="notice" role="group" aria-labelledby="library-removal-heading" data-library-pending={entry.id} use:confirmationFocus={{returnTo:pendingPackRemovalReturnTo,busy,cancel:cancelLibraryRemoval}}><h3 id="library-removal-heading" data-confirmation-heading tabindex="-1">Entfernen bestätigen · nur Bibliothekseintrag</h3><p>Nur diesen gespeicherten Bibliothekseintrag entfernen? Aktive Auswahl, Mods, Einstellungen und Welten bleiben erhalten.</p><div class="row"><button data-library-remove-apply disabled={busy} on:click={removeLibraryPack}>Ja, nur Bibliothekseintrag entfernen</button><button data-library-remove-cancel disabled={busy} on:click={cancelLibraryRemoval}>Abbrechen</button></div></div>{/if}
            </article>
          {/each}</div>
        </section>
      {/if}
      <section class="panel"><h2>Modpack importieren / exportieren</h2><p>Portables Nova-JSON mit Name, Zielversion, Dateinamen und SHA-256. Keine Konten, Token, absoluten Pfade, Welten oder JARs. Für Import müssen alle genannten JARs bereits unverändert im Zusatzmodordner liegen. Es werden weder URLs aufgerufen noch Archive entpackt. Für .mrpack-Archive die separate Offline-Vorschau unten verwenden. Kein CurseForge-Importer.</p><label class="field">Nova-Modpackmanifest<textarea class="pack-json" bind:value={packText} maxlength="65536" spellcheck="false" disabled={busy} placeholder="Hier exportiertes Nova-Modpack-JSON einfügen"></textarea></label><button disabled={!native || !initialized || busy || !packText.trim()} on:click={importPack}>Manifest prüfen und als aktive Auswahl übernehmen</button></section>
      <section class="panel"><h2>Modrinth · Zusatzmod-Versionen prüfen</h2><p>Nur explizit ausgewählte Dateien mit aufgezeichneter Downloadherkunft prüfen. Vor der API-Abfrage werden lokale Größe, SHA-256 und SHA-512 erneut geprüft; anschließend muss die API die ursprüngliche Projekt-/Versionsdatei bestätigen. Übertragen werden nur Projekt-/Versionskennungen, IP-Adresse und Launcherkennung, keine lokalen Dateipfade oder Dateihashes. Kein Hash-Lookup, keine Hintergrundprüfung.</p>
        <button disabled={!native || !initialized || busy} on:click={loadUpdateLocal}>Lokale Downloadherkunft einlesen (auch offline)</button>
        <label class="check"><input type="checkbox" data-modrinth-consent bind:checked={modrinthConsent} disabled={busy || preferences.offline_mode}/> Ich erlaube ausdrücklich Such-, Versions- und Update-Metadatenabfragen bei api.modrinth.com für diese Sitzung.</label>
        {#if updateLocal !== null}{#if updateLocal.length === 0}<p>Keine lokalen Zusatzmods vorhanden.</p>{/if}<div class="mod-list">{#each updateLocal as row (row.artifact.file)}<label class="mod-row"><input type="checkbox" bind:checked={updateSelection[row.artifact.file]} disabled={busy || !row.source || !!row.issue}/><span><strong>{row.artifact.file} {row.enabled ? '· AKTIV' : '· deaktiviert'}</strong><small>{row.issue || `Aufgezeichnet: ${row.source.project_id} / ${row.source.version_id} · wird vor API-Zugriff erneut geprüft`}</small></span></label>{/each}</div>{/if}
        <button disabled={!native || !initialized || busy || preferences.offline_mode || !modrinthConsent || !updateLocal?.some(row => updateSelection[row.artifact.file])} on:click={checkModUpdates}>Ausgewählte Versionen bewusst bei Modrinth prüfen</button>
        {#if modrinthBusy}<button class="danger" on:click={() => invoke('nova_cancel_work').catch(e => failure = String(e))}>Metadatenprüfung abbrechen</button>{/if}
        {#if updateResults !== null}<div class="library-list">{#each updateResults as row (row.file)}<article class="library-entry"><h3>{row.title} · {row.file}</h3><p>Lokale Version: {row.current_number || row.current_version_id} · {row.license}</p>{#if row.issue}<p class="error" role="alert">Nicht abschließend geprüft: {row.issue}</p>{:else}<p class="muted">{row.candidates.length ? 'Später veröffentlichte stabile Fabric-26.2-Versionen (kein Semver-/Kompatibilitätsurteil):' : 'Keine später veröffentlichte passende Version in der begrenzten Liste.'} {row.omitted} ältere/nicht unterstützte Einträge nicht angezeigt.</p>{#each row.candidates as candidate}<div class="row"><span>{candidate.version.number} · {candidate.version.published}</span><button disabled={busy || preferences.offline_mode || !modrinthConsent} on:click={() => loadModrinthVersions(row.project_id, candidate.version.id)}>Details erneut laden & selbst auswählen</button></div>{/each}{/if}</article>{/each}</div>{/if}
        <p class="hint">Herkunftsbelege werden erst mit neuen geprüften Downloads dieses Quellstands erstellt; bestehende/importierte JARs werden nicht anhand ihres Namens zugeordnet. Maximal 16 Dateien, eine Version pro Projekt, 120 Sekunden API-Gesamtprüfung. Neue Version danach bewusst in Sitzungssammlung/Entwurf aufnehmen; Abhängigkeiten erneut prüfen. Alte JARs, Bibliothek und aktive Auswahl bleiben erhalten. Kein automatisches Update, Überschreiben oder Aktivieren.</p>
      </section>
      <section class="panel"><h2>Lokaler Versionswechsel · eine aktive Zusatzmod</h2>
        <p>Neue Version zuerst separat herunterladen, nicht die gesamte Entwurfsauswahl aktivieren. Danach oben lokale Herkunft neu einlesen. Hier wird genau eine aktive JAR ersetzt; Modpackname, Reihenfolge und alle anderen aktiven Zusatzmods bleiben erhalten. Auch ein bewusster Rückwechsel ist möglich. Kein Download oder Löschen, kein automatischer Wechsel.</p>
        <label class="field">Aktive Datei mit Herkunftsbeleg<select bind:value={replacementOld} disabled={busy || !updateLocal} on:change={() => { replacementNew = ''; clearReplacement(); }}><option value="">Bewusst wählen</option>{#each (updateLocal || []).filter(row => row.enabled && row.source && !row.issue) as row}<option value={row.artifact.file}>{row.artifact.file} · {row.source.version_id}</option>{/each}</select></label>
        <label class="field">Bereits vorhandene, deaktivierte andere Version desselben Projekts<select bind:value={replacementNew} disabled={busy || !replacementOld} on:change={clearReplacement}><option value="">Bewusst wählen</option>{#each replacementChoices as row}<option value={row.artifact.file}>{row.artifact.file} · {row.source.version_id}</option>{/each}</select></label>
        <button disabled={!native || !initialized || busy || !replacementOld || !replacementNew} on:click={inspectReplacement}>Versionswechsel offline prüfen (noch nicht aktivieren)</button>
        {#if replacementPreview}<article class="library-entry"><h3>{replacementPreview.old.file} → {replacementPreview.new.file}</h3><p>Projekt laut lokalen Belegen: {replacementPreview.project_id}. {replacementPreview.old_version_id} → {replacementPreview.new_version_id}</p><p>Auswahl „{replacementPreview.before.name}“ · {replacementPreview.before.mods.length} aktive Dateien, davon genau eine ersetzt. Primäre Fabric-ID muss identisch sein, vollständige neue Auswahl wird auf Hashes, doppelte IDs/Aliasse und geschützte Komponenten geprüft.</p><ul>{#each replacementPreview.after.mods as mod}<li>{mod.file} {mod.file === replacementPreview.new.file ? '· NEU AKTIV' : '· unverändert'}<small> · SHA-256 {mod.sha256}</small></li>{/each}</ul><label class="check"><input type="checkbox" bind:checked={replacementConfirmed} disabled={busy}/> Genau diesen Versionswechsel bestätigen und bisherige Auswahl in der Bibliothek sichern. Beide Dateien behalten.</label><button class="primary" disabled={!native || !initialized || busy || !replacementConfirmed} on:click={applyReplacement}>Geprüften Versionswechsel ausdrücklich übernehmen</button></article>{/if}
        <p class="hint">Offline möglich. Lokale Belege sind keine signierte API-Bestätigung. Keine automatische Versionsreihenfolge oder allgemeine Abhängigkeits-/Kompatibilitätsauflösung; Fabric prüft Versionsbereiche beim Start. Änderung an Auswahl, Dateien oder Belegen seit Vorschau blockiert den Wechsel. Fehlende/volle/beschädigte Bibliothekssicherung blockiert ebenfalls. Rückwechsel prüft alle Dateien erneut.</p>
      </section>
      <section class="panel"><h2>Modrinth · Mods entdecken</h2><p>Die übernommene LiquidLauncher-Suche für Fabric 26.2. Modrinth erhält Suchtext, Projekt-/Versionskennungen, IP-Adresse und Launcherkennung. Keine lokalen Dateihashes, Konten oder Tokens. Keine Hintergrundsuche und keine automatischen Downloads. Ergebnisse sind Metadaten, keine Sicherheits-/Kompatibilitätsfreigabe.</p>
        <label class="check"><input type="checkbox" data-modrinth-consent bind:checked={modrinthConsent} disabled={busy || preferences.offline_mode}/> Ich erlaube ausdrücklich Such-, Versions- und Update-Metadatenabfragen bei api.modrinth.com für diese Sitzung.</label>
        <h3>Optionale Projektvorschläge</h3><p>Lokal hinterlegte Vorschläge aus dem LiquidLauncher-Konzept, kein geprüftes Gesamtpaket. Keine Hintergrundabfrage, Version vorausgewählt oder automatische Installation. Verfügbarkeit, Lizenz, Abhängigkeiten und Konflikte werden erst nach bewusster Abfrage angezeigt; Kompatibilität mit Nova oder untereinander ist nicht garantiert.</p>
        <div class="library-list">{#each projectSuggestions as suggestion (suggestion.project_id)}<article class="library-entry"><h4>{suggestion.title} · {suggestion.purpose}</h4><p>{suggestion.note}</p><small>Modrinth-Projekt {suggestion.project_id}</small><button data-project-suggestion={suggestion.project_id} disabled={!native || !initialized || busy || preferences.offline_mode || !modrinthConsent} on:click={() => inspectSuggestion(suggestion.project_id)}>Versionen & Lizenz für {suggestion.title} bewusst abfragen</button></article>{/each}</div>
        <label class="field">Mod suchen (leer: beliebte Mods)<input bind:value={modrinthQuery} maxlength="256" disabled={busy} on:input={() => { modrinthHits = null; modrinthVersions = null; modrinthVersionId = ''; modrinthAcknowledged = false; }} placeholder="Zum Beispiel Sodium"/></label>
        <div class="row"><button disabled={!native || !initialized || busy || preferences.offline_mode || !modrinthConsent} on:click={searchModrinth}>Bewusst bei Modrinth suchen</button>{#if modrinthBusy}<button class="danger" on:click={() => invoke('nova_cancel_work').catch(e => failure = String(e))}>Modrinth-Abfrage abbrechen</button>{/if}</div>
        {#if modrinthHits !== null}<p class="muted">Bis zu 20 gefilterte Treffer; nur Text, keine extern geladenen Bilder. Server-only-Projekte werden ausgeschlossen.</p>{#if modrinthHits.length === 0}<p>Keine passenden Treffer.</p>{/if}<div class="library-list">{#each modrinthHits as hit (hit.project_id)}<article class="library-entry"><h3>{hit.title}</h3><p>{hit.description}</p><small>{hit.author} · {hit.downloads} Downloads · Projekt {hit.project_id}</small><div class="row"><button disabled={busy || preferences.offline_mode || !modrinthConsent} on:click={() => loadModrinthVersions(hit.project_id)}>Versionen & Lizenz bewusst abfragen</button></div></article>{/each}</div>{/if}
        {#if modrinthVersions}<h3 data-modrinth-project={modrinthVersions.project_id} data-version-selection={modrinthVersionId}>{modrinthVersions.title} · stabile Fabric-26.2-Versionen</h3><p data-modrinth-license>Lizenz laut Modrinth: {modrinthVersions.license}. Keine Weiterverteilung durch Nova. Maximal 20 Versionen; {modrinthVersions.omitted} ältere, nicht passende oder nicht unterstützte Einträge nicht angezeigt.</p>
          <div class="mod-list">{#each modrinthVersions.versions as entry (entry.version.id)}<label class="mod-row"><input type="radio" data-modrinth-version={entry.version.id} bind:group={modrinthVersionId} value={entry.version.id} disabled={busy} on:change={() => modrinthAcknowledged = false}/><span><strong>{entry.version.number}</strong><small>{entry.version.published} · {entry.version.size} Bytes · {entry.version.id}</small><code>SHA-512: {entry.version.sha512}</code></span></label>{/each}</div>
          {#if modrinthVersions.versions.length === 0}<p>Keine unterstützte stabile Version mit freigegebener CDN-JAR vorhanden.</p>{/if}
          {#if modrinthChosen}<h3>Abhängigkeiten & Konflikte</h3><p>Kein automatischer Abhängigkeitsresolver. Benötigte Zusatzmods separat prüfen und auswählen. Nova/Fabric-Kern wird nicht durch Fremdmods ersetzt; Fabric prüft Versionsbereiche erst beim Spielstart.</p>{#each modrinthChosen.version.dependencies as dependency}<p class="muted">{dependencyLabel(dependency.kind)} · Projekt {dependency.project_id || 'nicht angegeben'} · Version {dependency.version_id || 'nicht festgelegt'}</p>{#if dependency.kind === 'required' && (dependency.project_id || dependency.version_id)}<button disabled={busy || preferences.offline_mode || !modrinthConsent || dependency.project_id === 'P7dR8mSH'} on:click={() => loadModrinthVersions(dependency.project_id, dependency.version_id)}>Abhängigkeit bewusst abfragen & Version wählen</button>{#if dependency.project_id === 'P7dR8mSH'}<small>Fabric API ist Nova-verwaltet. Exakte Modrinth-Versionsvorgaben werden nicht als erfüllt behauptet.</small>{/if}{/if}{/each}
            {#if dependencyWarning(modrinthChosen)}<label class="check"><input type="checkbox" bind:checked={modrinthAcknowledged} disabled={busy}/> Ich habe die erforderlichen Abhängigkeiten beziehungsweise Konflikte gesehen; Nova löst sie nicht automatisch auf.</label>{/if}
          {/if}
          <button disabled={busy || !modrinthChosen || modrinthCollection.length >= 16 || modrinthCollection.some(item => item.project_id === modrinthVersions.project_id)} on:click={collectModrinth}>Gewählte Version in Sitzungssammlung aufnehmen</button>
          <button disabled={!native || busy || preferences.offline_mode || !modrinthConsent || !modrinthChosen || (dependencyWarning(modrinthChosen) && !modrinthAcknowledged)} on:click={prepareModrinth}>Gewählte Version erneut prüfen & lokalen Entwurf vorbereiten</button><p class="hint">Erzeugt nur ein lokales .mrpack-Manifest unter modrinth-packs (maximal 64 Entwürfe), keine JARs. Vorhandene identische Entwürfe bleiben erhalten; veränderte werden nicht überschrieben. Downloadzustimmung und Aktivierung folgen getrennt in der Vorschau unten.</p>
        {/if}
      </section>
      <section class="panel"><h2>Gespeicherte Zusatzmods · Offline-Abhängigkeitshinweise</h2><p>Zwei getrennte Aktionen: gespeicherte Standard-Zusatzmods oder die ausdrücklich ausgewählte Spielinstanz einschließlich isolierter Packkopien. Keine ungespeicherten Checkboxen, verwalteten Kern-JARs oder beliebigen Mods im Spielordner. Bei ungültiger/geänderter Instanzauswahl kein Standard-Fallback. Hashgebundene Fabric-Deklarationen, keine API-Abfrage oder Versionswahl. Unterstützte Versionsvergleiche: numerische Kerne (bis vier Komponenten) mit begrenzten ASCII-Vorab-/Buildkennungen, =, &gt;, &gt;=, &lt;, &lt;=, UND-Leerzeichen, ODER-Listen, ^ (gleiche Majorversion, auch bei 0), ~ (gleiche Major-/Minorversion; ~1 bedeutet ~1.0), a.x / a.b.x (auch X oder *, nur = oder ohne Operator) und alleinstehendes *. Vorabkennungen werden numerisch/ASCII-lexikalisch verglichen; eine stabile Version folgt ihren Vorabversionen. Buildkennungen beeinflussen die Reihenfolge nicht. Maximal 16 Kennungsteile à 32 Zeichen, zusammen höchstens 128 Zeichen. Leere Kennungen, rein numerische Vorabteile mit führenden Nullen, Wildcard-Suffixkombinationen, tiefere Wildcards wie 1.2.3.x, sonstige Syntax und unbekannte Anbieter bleiben ungeklärt. Fabric-0.19.3-Regeln, nicht npm-SemVer. Zielwerte Java 25 / Minecraft 26.2 / Fabric 0.19.3 sind keine Messung einer laufenden JVM.</p><button data-dependency-inspect disabled={!native || !initialized || busy} on:click={() => inspectDependencies(false)}>Gespeicherte Standard-Zusatzmods offline diagnostizieren</button><button data-instance-dependency-inspect disabled={!native || !initialized || busy || instanceBlocked} on:click={() => inspectDependencies(true)}>Ausgewählte Spielinstanz offline diagnostizieren</button>
        {#if dependencyReport}<article data-dependency-report={dependencyReport.selection_sha256}><p data-dependency-scope>{dependencyContext ? `Ausgewählte Spielinstanz · ${dependencyContext.instance_id || 'Standardinstanz'}` : 'Gespeicherte Standard-Zusatzmods (unabhängig von Startauswahl)'}</p><h3>{dependencyReport.pack_name} · {dependencyReport.mods.length} Zusatzmods</h3>{#if dependencyContext}<code data-dependency-context={dependencyContext.context_sha256}>Instanz-Kontextpin: {dependencyContext.context_sha256}</code>{/if}<code>Auswahlpin: {dependencyReport.selection_sha256}</code><p data-dependency-summary>{dependencyReport.version_mismatches} Versionsabweichungen · {dependencyReport.declared_breaks} deklarierte harte Konflikte · {dependencyReport.conflict_hints} Konflikthinweise · {dependencyReport.unresolved} ungeklärte Deklarationen</p><p class="notice">Keine Gesamtfreigabe. Verschachtelte JARs, Fabric-API-Untermodule, weitere Mods im Spielordner, Mixins und vollständige Fabric-Versionsregeln sind nicht aufgelöst. „Nicht aufgeführt“ bedeutet nicht sicher „fehlt“. Fabric prüft beim tatsächlichen Start; dieser Bericht aktiviert oder sperrt nichts.</p>
        {#each dependencyReport.mods as mod}<p>{mod.file}: {mod.id} · {mod.version} · {mod.nested_jars} verschachtelte JAR-Deklarationen (nicht geöffnet)</p>{/each}
        <div class="library-list">{#each dependencyReport.relations as relation}<article class="library-entry" data-dependency-assessment={relation.assessment}><h3>{relation.file} → {relation.target}</h3><p>{relation.kind} · {dependencyAssessment(relation.assessment)}</p><code>{relation.requirements.join(' ODER ')}</code><p>Anbieter: {relation.provider_file || (relation.presence === 'target_runtime' ? 'Nova-Zielversion, nicht Laufzeitmessung' : relation.presence === 'managed_unverified' ? 'Nova-verwaltet, hier nicht versionsgeprüft' : 'Nicht in oberster Zusatzmodauswahl aufgeführt')} · Version {relation.provider_version || 'nicht sicher bestimmt'}</p></article>{/each}</div></article>{/if}
      </section>
      <section class="panel"><h2>Modrinth · Abhängigkeiten gemeinsam vorbereiten</h2><p>Bis zu 16 Projekte ausdrücklich auswählen. Keine automatische Versionswahl oder rekursive Hintergrundsuche. Die native Prüfung lädt jede gewählte Version erneut und prüft erforderliche Projekt-/exakte Versionsverweise sowie deklarierte Konflikte innerhalb dieser Sammlung. Optionale Mods werden nicht ergänzt. Kein vollständiger Versionsbereichs-/Modkompatibilitätsresolver.</p>
        {#if modrinthCollection.length === 0}<p class="muted">Noch keine Version in der Sitzungssammlung. Oben auswählen und bewusst hinzufügen; die Sammlung bleibt bei der Suche nach Abhängigkeiten erhalten.</p>{/if}
        <div class="library-list">{#each modrinthCollection as item (item.project_id)}<article class="library-entry" data-session-project={item.project_id} data-session-version={item.version_id} data-metadata-pending={!!item.metadata_pending}><h3>{item.title} · {item.number}</h3><small>{item.project_id} / {item.version_id} · {item.license}</small>{#if item.metadata_pending}<p class="notice">Nur gespeicherte Pins geladen; aktuelle Lizenz/Abhängigkeiten nicht geprüft.</p><button disabled={busy || preferences.offline_mode || !modrinthConsent} on:click={() => loadModrinthVersions(item.project_id,item.version_id)}>Exakte Version mit Zustimmung erneut ansehen</button>{/if}{#each item.dependencies as dep}<p class="muted">{dependencyLabel(dep.kind)} · {dep.project_id || 'Projekt nicht angegeben'} · {dep.version_id || 'Version nicht festgelegt'}</p>{#if dep.kind === 'required' && (dep.project_id || dep.version_id) && dep.project_id !== 'P7dR8mSH'}<button disabled={busy || preferences.offline_mode || !modrinthConsent} on:click={() => loadModrinthVersions(dep.project_id, dep.version_id)}>Diese Abhängigkeit bewusst abfragen</button>{/if}{/each}<button data-session-remove={item.project_id} disabled={busy} on:click={() => modrinthCollection = modrinthCollection.filter(entry => entry.project_id !== item.project_id)}>Nur aus Sitzungssammlung entfernen</button></article>{/each}</div>
        <button data-collection-prepare disabled={!native || !initialized || busy || preferences.offline_mode || !modrinthConsent || !modrinthCollection.length} on:click={prepareModrinthCollection}>Sammlung nativ prüfen & gemeinsamen Entwurf vorbereiten</button><p class="hint">Gesamtprüfung maximal 120 Sekunden, 512 MiB deklarierte JAR-Größe. Fabric API wird ausschließlich von Nova bereitgestellt; exakte fremde API-Versionspins werden nicht angenommen. Downloads und Aktivierung danach getrennt unten. Aktivierung ersetzt die aktive Zusatzmodauswahl, sie führt keine Listen zusammen. Sitzungssammlung bleibt ohne bewusstes Speichern flüchtig; gespeicherte Pins ersetzen keine erneute API-Prüfung.</p>
      </section>
      <section class="panel"><h2>Modrinth · Gespeicherte Sammlungen</h2><p>Bis zu 64 benannte lokale Pin-Schnappschüsse mit je 1–16 Projekten. Keine JARs, aktuelle Lizenz-/Abhängigkeitsdaten oder Netzwerkzustimmung gespeichert. Laden ersetzt nur die Sitzungssammlung nach Bestätigung; vor Entwurf weiterhin erneut Metadaten prüfen. Auch offline möglich.</p>
        <label class="field">Sammlungsname<input data-collection-name bind:value={collectionName} maxlength="64" disabled={busy}/></label><div class="row"><button data-collection-save disabled={!native || !initialized || busy || !modrinthCollection.length} on:click={saveCollection}>Aktuelle Pins lokal speichern</button><button data-collection-list disabled={!native || !initialized || busy} on:click={listCollections}>Gespeicherte Sammlungen offline einlesen</button></div>
        {#each savedCollections || [] as entry (entry.id)}<article class="library-entry" data-saved-collection={entry.id} data-saved-issue={!!entry.issue}><h3>{entry.name || 'Beschädigte Sammlung'}</h3><code>{entry.id}</code><p>{entry.issue || `${entry.count} Projekt-/Versionspins · nicht erneut geprüft`}</p><div class="row"><button data-collection-export={entry.id} disabled={busy || !!entry.issue} on:click={() => exportCollection(entry)}>Pins als JSON exportieren</button><button data-collection-load={entry.id} disabled={busy || !!entry.issue} on:click={event => chooseSavedCollection('load',entry,event.currentTarget)}>In Sitzung laden · ersetzt aktuelle Sammlung</button><button data-collection-remove={entry.id} disabled={busy} on:click={event => chooseSavedCollection('remove',entry,event.currentTarget)}>Gespeicherten Eintrag entfernen …</button></div></article>{/each}
        <label class="field">Sammlung als JSON exportieren / importieren<textarea class="pack-json" data-collection-text bind:value={collectionText} maxlength="16384" rows="7" disabled={busy} on:input={() => { collectionImportPreview=null;collectionImportConfirmed=false; }} spellcheck="false" placeholder="Exportierte Sammlung hier bewusst einfügen. Nur Name und Pins, keine JARs."></textarea></label>
        <button data-collection-import-preview disabled={!native || !initialized || busy || !collectionText.trim()} on:click={previewCollectionImport}>Sammlungsimport offline prüfen</button>
        {#if collectionImportPreview}<article class="notice" role="group" aria-labelledby="collection-import-heading" use:confirmationFocus={{returnTo:collectionImportReturnTo,busy,cancel:cancelCollectionImport}} data-collection-import-id={collectionImportPreview.id}><h3 id="collection-import-heading" tabindex="-1" data-confirmation-heading>Importvorschau: {collectionImportPreview.snapshot.name}</h3><code>{collectionImportPreview.id}</code><ul>{#each collectionImportPreview.snapshot.selections as pin}<li>{pin.project_id} / {pin.version_id}<small> · Metadaten-SHA-256 {pin.source_sha256}</small></li>{/each}</ul><p>Ungeprüfte Pins, keine aktuelle Lizenz-/Abhängigkeits- oder Kompatibilitätsfreigabe. Nur in Bibliothek speichern; Sitzung und aktive Mods unverändert. Bestehende beschädigte Einträge werden nicht überschrieben.</p><label class="check"><input data-collection-import-confirm type="checkbox" bind:checked={collectionImportConfirmed} disabled={busy}/> Genau diesen Metadatenimport bestätigen.</label><button data-collection-import disabled={busy || !collectionImportConfirmed} on:click={importCollection}>Geprüfte Pins nur in Bibliothek importieren</button><button data-collection-import-cancel disabled={busy} on:click={cancelCollectionImport}>Import abbrechen · nichts speichern</button></article>{/if}
        {#if pendingSavedCollection}<div class="notice" role="group" aria-labelledby="collection-action-heading" use:confirmationFocus={{returnTo:pendingSavedCollection.returnTo,busy,cancel:cancelSavedCollection}} data-collection-pending={pendingSavedCollection.kind}><h3 id="collection-action-heading" tabindex="-1" data-confirmation-heading>{pendingSavedCollection.kind === 'load' ? 'Sitzungssammlung ersetzen' : 'Nur gespeicherte Metadaten entfernen'}: {pendingSavedCollection.name || pendingSavedCollection.id}</h3><label class="check"><input type="checkbox" data-collection-confirm bind:checked={savedCollectionConfirmed} disabled={busy}/> Genau diese lokale Sammlungsaktion bestätigen. Keine Downloads oder aktive Modänderung.</label><div class="row"><button data-collection-apply disabled={busy || !savedCollectionConfirmed} on:click={applySavedCollection}>Sammlungsaktion bestätigen</button><button data-collection-cancel disabled={busy} on:click={cancelSavedCollection}>Abbrechen · Sammlung behalten</button></div></div>{/if}
      </section>
      <section class="panel"><h2>Modrinth .mrpack · Offline-Vorschau</h2><p>Archiv lokal prüfen und bereits vorhandene, exakt passende JARs als Auswahl übernehmen. Nur Minecraft 26.2 / Fabric Loader 0.19.3. Kein vollständiger .mrpack-Installer: keine Extraktion oder Konfigurationsübernahme. Fehlende JARs selbst ablegen oder separat nach ausdrücklicher Zustimmung vom freigegebenen Modrinth-CDN laden. Vorhandene oder noch aktiv referenzierte Dateien werden nicht überschrieben/ergänzt.</p>
        <label class="field">Absoluter Pfad zur .mrpack-Datei<input bind:value={mrpackPath} on:input={() => { clearOverrides(); mrPreview = null; mrOptional = {}; mrDownloadSelection = {}; mrNetworkConsent = false; }} disabled={busy} maxlength="4096" placeholder="Vollständigen lokalen Archivpfad eingeben"/></label><button disabled={!native || !initialized || busy || !mrpackPath.trim()} on:click={previewMrpack}>Archiv offline prüfen (ändert keine Auswahl)</button>
        <h3>Client-Overrides isoliert vorbereiten · noch keine Packinstallation</h3>
        <p>Offline-Inhaltsprüfung für Konfigurationsdaten unter config/ und ZIP-Dateien direkt unter resourcepacks/ oder shaderpacks/. Keine eingebetteten Mods, Skripte, Welten oder ausführbaren Dateien. Enthält das Archiv weitere Client-Dateiarten, wird die gesamte Vorbereitung abgelehnt, nicht still teilweise übernommen. ZIP-Inhalte werden hier nicht ausgeführt oder verschachtelt entpackt.</p>
        <button disabled={!native || !initialized || busy || !mrpackPath.trim()} on:click={inspectOverrides}>Override-Inhalte offline prüfen (schreibt nichts)</button>
        {#if overridePreview}<article class="library-entry"><h3>{overridePreview.name} · {overridePreview.version}</h3><p>{overridePreview.files.length} Zieldateien · {overridePreview.client_replacements} explizite Client-Vorränge vor gemeinsamen Overrides · {overridePreview.server_files} Server-Override-Dateien nicht vorbereiten.</p><div class="mod-list">{#each overridePreview.files as file (file.path)}<div><strong>{file.path}</strong><small> · Quelle {file.source} · {file.size} Bytes · SHA-256 {file.sha256}</small></div>{/each}</div><p class="muted">Inhaltspin: {overridePreview.source_sha256}</p><label class="check"><input type="checkbox" bind:checked={overrideConfirmed} disabled={busy}/> Nur diese Daten unveränderlich unter pack-preparations vorbereiten. Keine Installation oder Aktivierung; bestehende Spielinstanz, Welten und Einstellungen nicht verändern.</label><button disabled={!native || !initialized || busy || !overrideConfirmed} on:click={prepareOverrides}>Geprüfte Override-Daten ausdrücklich isoliert vorbereiten</button></article>{/if}
        {#if overridePrepared}<p class="notice" role="status">Isoliert vorbereitet: {overridePrepared.directory}. Noch nicht im Spiel eingebunden. Wiederholung prüft den gesamten Datensatz; veränderte/unvollständige Vorbereitungen werden nicht überschrieben.</p>{/if}
        <p class="hint">Bis zu 128 Zieldateien, 16 MiB je ZIP-Datei/64 MiB Nutzdaten insgesamt, 16 Vorbereitungen. Pfade, ZIP-Header/CRC, reguläre Dateitypen, Kollisionen und alle Inhaltsbytes werden geprüft. Client-Overrides haben nur bei exakt gleichem Ziel Vorrang. Serverdaten werden nur gezählt. Hashes sind keine Signatur oder Sicherheits-/Kompatibilitätsgarantie. Diese Vorbereitung allein installiert keine Spielinstanz. Dafür den getrennten, vollständig geprüften Instanzablauf unten verwenden.</p>
        {#if mrPreview}<h3>{mrPreview.name} · {mrPreview.version}</h3>
          {#each mrPreview.warnings as warning}<p class="notice">{warning}</p>{/each}
          <p class="muted">{mrPreview.server_only} reine Serverdateien nicht übernommen. Optionale Clientmods sind zunächst abgewählt. Fabric-Identitäten werden erst bei Übernahme geprüft; Hashübereinstimmung allein garantiert keine sichere oder kompatible Mod.</p>
          <div class="mod-list">{#each mrPreview.files as row (row.file)}<label class="mod-row">
            {#if row.required}<input type="checkbox" checked={!!row.artifact} disabled aria-label={`Erforderlich: ${row.file}`}/>{:else}<input type="checkbox" bind:checked={mrOptional[row.file]} disabled={busy || !row.artifact}/>{/if}
            <span><strong>{row.file}</strong><small>{row.required ? 'ERFORDERLICH' : 'OPTIONAL'} · {row.issue || 'Lokal vorhanden · Größe und SHA-512 stimmen überein'}</small></span></label>{/each}</div>
          {#if mrPreview.blocked}<p class="notice" role="status">Übernahme gesperrt: erforderliche Dateien fehlen/passen nicht oder das Archiv enthält Client-Overrides/Index-ZIPs. Für zulässige Daten die getrennte isolierte Instanzinstallation unten verwenden.</p>{/if}
          <h3>Fehlende JARs separat herunterladen</h3><p>Nur direkte HTTPS-Adressen von cdn.modrinth.com; keine Weiterleitungen oder anderen Hosts. Modrinth erhält dabei IP-Adresse, Launcher-Kennung und angefragte Datei, keine lokalen Dateihashes oder Kontodaten. Maximal 512 MiB pro Gruppe. Die JARs bleiben nach dem Download deaktiviert. Keine Kompatibilitätsgarantie; nur vertrauenswürdigen Code verwenden.</p>
          {#each mrPreview.files.filter(row => !row.artifact) as row (row.file)}<label class="check"><input type="checkbox" bind:checked={mrDownloadSelection[row.file]} disabled={busy || !row.downloadable || mrPreview.has_overrides || !!mrPreview.data_files?.length}/><span>{row.file} · {row.download_size} Bytes · {row.downloadable ? row.download_origin : 'Kein Download: Ziel vorhanden/aktiv referenziert, Ordner voll oder Quelle nicht freigegeben'}</span></label>{/each}
          <label class="check"><input type="checkbox" bind:checked={mrNetworkConsent} disabled={busy || preferences.offline_mode || mrPreview.has_overrides || !!mrPreview.data_files?.length}/> Ich stimme dieser Modrinth-Datenverbindung für die ausdrücklich ausgewählten Dateien zu.</label>
          <div class="row"><button disabled={!native || busy || preferences.offline_mode || !mrNetworkConsent || mrPreview.has_overrides || !!mrPreview.data_files?.length || !mrPreview.files.some(row => row.downloadable && mrDownloadSelection[row.file])} on:click={downloadMrpack}>Ausgewählte JARs nur herunterladen & prüfen</button>{#if mrDownloading}<button class="danger" on:click={() => invoke('nova_cancel_work').catch(e => failure = String(e))}>Download abbrechen</button>{/if}</div><p class="hint">Bei Abbruch/Fehler bleiben bereits vollständig geprüfte Downloads deaktiviert erhalten; die laufende Teildatei wird verworfen. Keine Änderung der aktiven Auswahl. Neue Vorschau und Zustimmung vor jedem weiteren Download.</p>
          <p>Die Übernahme ersetzt die aktive Zusatzmodauswahl, sie führt keine Listen zusammen. Sichere deine bisherige Auswahl bei Bedarf zuerst in der Bibliothek.</p>
          <button class="primary" disabled={!native || busy || mrPreview.blocked} on:click={adoptMrpack}>Geprüfte lokale JAR-Auswahl ausdrücklich übernehmen</button>
        {/if}
      </section>
      <section class="panel"><h3>Pack als isolierte Spielinstanz installieren</h3>
        <p>Unterstützter Teilumfang: exakt Minecraft 26.2 / Fabric 0.19.3, mit oder ohne zulässige Client-Override-Daten; alle erforderlichen Client-JARs und ZIPs direkt unter resourcepacks/shaderpacks lokal mit passendem SHA-512 (fehlende unten separat herunterladen). Optionale Clientmods sind standardmäßig abgewählt; Serverdateien werden nicht installiert. Kein Download und keine automatische Auswahl. Nicht unterstützte Archivdateien sperren die gesamte Installation.</p>
        <button data-instance-inspect disabled={!native || busy || !mrpackPath.trim()} on:click={inspectInstanceSources}>Packinhalt & fehlende Datei-Quellen offline prüfen</button>
        {#if instanceSources}
          <p>{instanceSources.overrides.name} · {instanceSources.overrides.files.length} geprüfte Datendateien. Pflichtdateien sowie bewusst gewählte optionale Dateien hier separat beziehen. Optionale Auswahl ist weder Downloadzustimmung noch Installationsbestätigung. Ohne Overrides ist ebenfalls eine eigene Instanz möglich. Die JAR-only-Übernahme oben bleibt für Packs mit Overrides oder Index-ZIPs gesperrt.</p>
          {#if instanceSources.mods.data_files?.length}<h4>Index-Ressourcen/Shader · keine automatische Spielaktivierung</h4>{#each instanceSources.mods.data_files as row (row.file)}<p data-instance-data={row.file}>{row.file} · {row.download_size} Bytes · {row.required ? 'Erforderlich' : 'Optional, zunächst abgewählt'} · {row.artifact ? 'Lokal hashgeprüft' : row.issue}</p>{/each}{/if}
          <h4>Optionale Clientmods & Ressourcen/Shader · standardmäßig abgewählt</h4>
          {#each instanceRows(instanceSources).filter(row => !row.required) as row (row.file)}<label class="check"><input type="checkbox" data-instance-option={row.file} bind:checked={instanceOptions[row.file]} on:change={changeInstanceOptions} disabled={busy}/><span>{row.file} · {row.artifact ? 'lokal indexgeprüft' : 'fehlt/abweichend; separat beziehen oder abgewählt lassen'}</span></label>{/each}
          {#each instanceRows(instanceSources).filter(row => (row.required || instanceOptions[row.file]) && !row.artifact) as row (row.file)}<label class="check"><input type="checkbox" data-instance-download={row.file} bind:checked={instanceDownloads[row.file]} disabled={busy || !row.downloadable}/><span>{row.file} · {row.download_size} Bytes · {row.downloadable ? row.download_origin : 'Gesperrt: Ziel vorhanden/aktiv, Quelle nicht freigegeben oder Ordner voll'}</span></label>{/each}
          <label class="check"><input type="checkbox" data-instance-network bind:checked={instanceConsent} disabled={busy || preferences.offline_mode}/> Ich stimme der Modrinth-Datenverbindung für die ausdrücklich ausgewählten Pack-JARs/ZIPs zu. Modrinth erhält IP-Adresse, Launcher-Kennung und Dateianfrage, keine Kontodaten.</label>
          <div class="row"><button disabled={!native || busy || preferences.offline_mode || !instanceConsent || !Object.values(instanceDownloads).some(Boolean)} data-instance-fetch on:click={downloadInstanceSources}>Ausgewählte Packdateien nur herunterladen & prüfen</button>{#if instanceDownloading}<button class="danger" on:click={() => invoke('nova_cancel_work').catch(e => failure = String(e))}>Packdownload abbrechen</button>{/if}</div>
          <p class="hint">Nur direkte freigegebene cdn.modrinth.com-JARs/ZIPs, keine Weiterleitungen; Größe/SHA-512 geprüft. JARs zusätzlich Fabric-geprüft. ZIPs nur mit ZIP-Headerprüfung, ohne Extraktion oder Sicherheits-/Kompatibilitätsfreigabe; im inaktiven 1-GiB-Datencache. Maximal 512 MiB pro Gruppe. Abbruch verwirft die laufende Teildatei; bereits vollständig geprüfte Dateien bleiben deaktiviert. Danach neue Prüfung/Zustimmung. Kein Vertrauens- oder Kompatibilitätsnachweis für Modcode.</p>
        {/if}
        <button disabled={!native || busy || !instanceSources} data-instance-plan on:click={previewInstance}>Archiv & erforderliche lokale Mods für eigene Instanz prüfen</button>
        {#if instancePlan}<p>{instancePlan.plan.pack.name} · {instancePlan.plan.pack.mods.length} gewählte Mods · {(instancePlan.plan.data_files || []).length} Index-ZIPs · {instancePlan.optional_files.length} optionale Dateien · {instancePlan.plan.overrides.files.length} Override-Datendateien</p>
          <p>Archivinhalt: <code>{instancePlan.plan.overrides.source_sha256}</code></p><p>Exakter Installationsplan: <code>{instancePlan.plan_sha256}</code></p>
          <label class="check"><input type="checkbox" data-instance-confirm bind:checked={instanceConfirmed} disabled={busy}/> Ich vertraue diesem Modcode und den Packdaten und möchte eine neue, isolierte Packinstanz installieren. Konfigurationen/Ressourcen werden einmalig kopiert und dürfen danach vom Spiel verändert werden. Kein Überschreiben oder Reparieren vorhandener Instanzen.</label>
          <button disabled={!native || busy || !instanceConfirmed} data-instance-install on:click={installInstance}>Isoliert installieren · nicht auswählen</button>
        {/if}
      </section>
    {:else if page === 'settings'}
      <section class="panel" data-target-workspace><h2>Minecraft-Ziel: {minecraftTarget}</h2><p>Ohne Zusatzargument startet der bestehende 26.2-Pfad. Für ein getrenntes 26.3-Datenverzeichnis den Launcher mit <code>--minecraft-target=26.3</code> starten; für 26.2 mit <code>--minecraft-target=26.2</code>. Kein Umschalten während eines laufenden Vorgangs, keine Weltmigration oder Übernahme von 26.2-Modpacks.</p></section>
      <div class="page-heading"><span class="eyebrow">KONTROLLE STATT ÜBERRASCHUNGEN</span><h1>Deine Startumgebung</h1><p>Einstellungen gelten nur für diese Launcher-Installation.</p></div>
      <section class="panel"><label class="field">Arbeitsspeicher <span>{preferences.memory_mb} MiB</span><input type="range" min="2048" max="32768" step="512" bind:value={preferences.memory_mb} disabled={busy}/></label><label class="field">Eigener Java-25-Pfad <input placeholder="Leer lassen: Temurin 25 automatisch installieren" bind:value={preferences.java_path} disabled={busy}/></label><p class="muted">Vollständiger Pfad zur java-/javaw-Programmdatei. Nur vertrauenswürdige Programme auswählen.</p><label class="check"><input type="checkbox" bind:checked={preferences.offline_mode} disabled={busy}/> Offline-Modus merken (auch beim nächsten Launcherstart keine Release-/Anmelde-/Updateaufrufe)</label><label class="check"><input type="checkbox" bind:checked={preferences.auto_update} disabled={busy}/> Client vor jedem Online-Start automatisch aktualisieren</label><div class="row"><button class="primary" disabled={!native || !initialized || busy} on:click={() => action(async () => { await invoke('nova_settings', { value: { ...preferences, memory_mb: Number(preferences.memory_mb) } }); message = 'Einstellungen gespeichert'; })}>Einstellungen speichern</button><button disabled={!native || !initialized || busy || !status?.self_update_configured} on:click={() => action(async () => { message = await invoke('nova_update_launcher'); })}>Signiertes Launcher-Update prüfen</button></div><p class="muted">Launcher-Selbstupdate: {status?.self_update_configured ? 'Signaturprüfung konfiguriert' : 'In diesem Entwicklungsbuild nicht freigeschaltet; kein fremder Updater.'}</p></section>
      <section class="panel"><h3>Isoliertes Datenverzeichnis</h3><code>{status?.data_path || 'Wird in der nativen Anwendung bestimmt'}</code><p>Welten und Konfiguration: instances/default bzw. pack-instances/&lt;Inhaltspin&gt;/game · geprüfte Nova-Releases: releases · Minecraft/Java: minecraft-cache. Keine Verknüpfung mit deiner normalen Minecraft-Installation.</p></section>
    {:else if page === 'logs'}
      <div class="page-heading"><span class="eyebrow">TRANSPARENTER STARTABLAUF</span><h1>Startprotokoll</h1><p aria-live="polite">{label}</p></div>
      <section class="panel"><progress value={progress} max={max} aria-label="Downloadfortschritt"></progress><div class="row"><span>{busy ? 'Vorgang aktiv' : 'Bereit'}</span>{#if busy && speed > 0}<span class="download-speed" aria-label="Aktuelle Downloadgeschwindigkeit">{downloadSpeed(speed)}</span>{/if}{#if busy && !running && !code}<button class="danger" disabled={!native} on:click={() => invoke('nova_cancel_work').catch(e => failure = String(e))}>Vorbereitung abbrechen</button>{/if}<button class="danger" disabled={!native || !running} on:click={() => invoke('nova_stop').catch(e => failure = String(e))}>Spiel beenden</button><button on:click={() => logs = []}>Anzeige leeren</button></div><textarea class="logs" readonly aria-label="Letzte 500 Protokollzeilen" value={logs.join('\n') || 'Noch keine Meldungen.'}></textarea></section>
    {:else}
      <div class="page-heading"><span class="eyebrow">OFFEN ENTWICKELT</span><h1>Unknown Nova</h1><p>Projektleitung: SampleCraft · Minecraft {minecraftTarget} / Fabric / Java 25</p></div><section class="panel"><h2>Herkunft & Lizenzen</h2><p>Launcher auf Basis von LiquidLauncher, Copyright CCBlueX und Mitwirkende, GPL-3.0. Der Minecraft-Startkern bleibt erhalten. LiquidBounces Build-API, Marketplace, Premiumkonto und Updater sind nicht Teil des aktiven Nova-Startpfads.</p><p>Der Client nutzt eine eigene Nova-Basis mit bisher 13 kanonischen, überwiegend begrenzten Feature-Implementierungen aus eigener Entwicklung und geprüften Donut-/Meteor-/LiquidBounce-Anpassungen. Das ist kein vollständiger Drei-Client-Port. Herkunft, Lizenzen und Zielgrenzen werden je Übernahme dokumentiert. Nicht von Mojang oder Microsoft herausgegeben oder unterstützt.</p><p>Quellcode, genaue Prüfergebnisse und Lizenztexte liegen im Repository LeoGoettlinger/Unknown-Nova und den verteilten Quellarchiven. Keine Gesamtparität aller Clients versprochen.</p></section>
    {/if}
  </main>
</div>
