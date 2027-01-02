// Offline preview translation only; native apply revalidates hashes and Fabric identities.
export function mrpackManifest(preview, optional = {}) {
  if (!preview || preview.blocked || preview.data_files?.length) throw new Error('Modpackvorschau fehlt oder Übernahme gesperrt');
  if (!preview.name?.trim() || preview.name.length > 64) throw new Error('Ungültiger Modpackname');
  const mods = preview.files.filter(row => row.required || optional[row.file]).map(row => {
    if (!row.artifact || row.issue) throw new Error(`Passende lokale JAR fehlt: ${row.file}`);
    const {file, size, sha256} = row.artifact;
    if (file !== row.file) throw new Error('Widersprüchliche Modpackvorschau');
    return {file, size, sha256};
  });
  return JSON.stringify({schema: 1, name: preview.name, minecraft: '26.2', loader: 'fabric', mods}, null, 2);
}

// A separate per-action network decision. It does not create an activation manifest.
export function mrpackDownloadRequest(preview, selected, consent) {
  if (!preview || preview.has_overrides || preview.data_files?.length || !/^[a-f0-9]{64}$/.test(preview.source_sha256 || '')) throw new Error('Erneut eine unterstützte Archivvorschau erstellen');
  if (consent !== true) throw new Error('Modrinth-Datenverbindung ausdrücklich bestätigen');
  const rows = preview.files.filter(row => selected[row.file]);
  if (!rows.length || rows.length > 128) throw new Error('Downloaddateien bewusst auswählen');
  if (rows.some(row => !row.downloadable || row.artifact)) throw new Error('Vorhandene oder nicht freigegebene Datei kann nicht heruntergeladen werden');
  if (rows.reduce((sum, row) => sum + row.download_size, 0) > 512 * 1024 * 1024) throw new Error('Maximal 512 MiB pro Downloadgruppe');
  return {sourceSha256: preview.source_sha256, files: rows.map(row => row.file), consent: true};
}

// Quarantine data only; native re-reads every ZIP byte and never trusts UI paths/files.
export function overrideRequest(preview, confirmed) {
  if (confirmed !== true) throw new Error('Isolierte Override-Vorbereitung ausdrücklich bestätigen');
  if (!preview || !/^[a-f0-9]{64}$/.test(preview.source_sha256 || '') || !preview.files?.length) throw new Error('Override-Inhalte erneut offline prüfen');
  return {sourceSha256: preview.source_sha256, confirmed: true};
}

export function instanceRows(sources) { return [...(sources?.mods?.files || []), ...(sources?.mods?.data_files || [])]; }

// Distinct full-content pin: never substitute the legacy index/name-only pin.
export function instanceDownloadRequest(sources, selected, consent) {
  if (!sources || !/^[a-f0-9]{64}$/.test(sources.overrides?.source_sha256 || '') || !Array.isArray(sources.overrides.files) || !Array.isArray(sources.mods?.files)) throw new Error('Vollständigen Packinhalt erneut prüfen');
  if (consent !== true) throw new Error('Modrinth-Datenverbindung ausdrücklich bestätigen');
  const names = Object.keys(selected).filter(name => selected[name]);
  if (!names.length || names.length > 128) throw new Error('Downloaddateien bewusst auswählen');
  const rows = names.map(name => instanceRows(sources).find(row => row.file === name));
  if (rows.some(row => !row || !row.downloadable || row.artifact)) throw new Error('Vorhandene, unbekannte oder nicht freigegebene Datei');
  if (rows.reduce((sum, row) => sum + row.download_size, 0) > 512 * 1024 * 1024) throw new Error('Maximal 512 MiB pro Downloadgruppe');
  return {sourceSha256: sources.overrides.source_sha256, files: names, consent: true};
}

// Choosing an optional mod is NOT download consent or installation confirmation.
export function instanceOptionalFiles(sources, selection) {
  if (!sources?.mods?.files || !sources.overrides?.source_sha256) throw new Error('Packquellen erneut prüfen');
  const names = Object.keys(selection).filter(name => selection[name]).sort();
  if (names.length > 128 || names.some(name => !instanceRows(sources).some(row => row.file === name && !row.required))) throw new Error('Unbekannte/nicht optionale Clientdateiauswahl');
  return names;
}
export function instanceInstallRequest(choice, sources, selection, confirmed) {
  if (confirmed !== true) throw new Error('Isolierte Packinstallation ausdrücklich bestätigen');
  const optionalFiles = instanceOptionalFiles(sources, selection);
  if (!choice?.plan || !/^[a-f0-9]{64}$/.test(choice.plan_sha256 || '') || !/^[a-f0-9]{64}$/.test(choice.plan.overrides?.source_sha256 || '') || choice.plan.overrides.source_sha256 !== sources.overrides.source_sha256 || JSON.stringify(optionalFiles) !== JSON.stringify(choice.optional_files)) throw new Error('Packinhalt/Modauswahl erneut prüfen');
  return {sourceSha256: choice.plan.overrides.source_sha256, planSha256: choice.plan_sha256, optionalFiles, confirmed: true};
}
