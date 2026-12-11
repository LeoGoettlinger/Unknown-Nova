// Offline preview translation only; native apply revalidates hashes and Fabric identities.
export function mrpackManifest(preview, optional = {}) {
  if (!preview || preview.blocked) throw new Error('Modpackvorschau fehlt oder Übernahme gesperrt');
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
  if (!preview || preview.has_overrides || !/^[a-f0-9]{64}$/.test(preview.source_sha256 || '')) throw new Error('Erneut eine unterstützte Archivvorschau erstellen');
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

// Distinct full-content pin: never substitute the legacy index/name-only pin.
export function instanceDownloadRequest(sources, selected, consent) {
  if (!sources || !/^[a-f0-9]{64}$/.test(sources.overrides?.source_sha256 || '') || !sources.overrides.files?.length || !sources.mods?.has_overrides) throw new Error('Vollständigen Packinhalt erneut prüfen');
  if (consent !== true) throw new Error('Modrinth-Datenverbindung ausdrücklich bestätigen');
  const names = Object.keys(selected).filter(name => selected[name]);
  if (!names.length || names.length > 128) throw new Error('Downloaddateien bewusst auswählen');
  const rows = names.map(name => sources.mods.files.find(row => row.file === name));
  if (rows.some(row => !row || !row.downloadable || row.artifact)) throw new Error('Vorhandene, unbekannte oder nicht freigegebene Datei');
  if (rows.reduce((sum, row) => sum + row.download_size, 0) > 512 * 1024 * 1024) throw new Error('Maximal 512 MiB pro Downloadgruppe');
  return {sourceSha256: sources.overrides.source_sha256, files: names, consent: true};
}
