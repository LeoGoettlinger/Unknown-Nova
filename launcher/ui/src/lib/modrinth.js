// UI choices only; the native API pins and revalidates selected versions.
export function chosenVersion(catalog, id) {
  return catalog?.versions.find(entry => entry.version.id === id) || null;
}
export function dependencyWarning(entry) {
  return !!entry?.version.dependencies.some(dep => ['required', 'incompatible'].includes(dep.kind));
}
export function prepareRequest(catalog, id, consent, acknowledged) {
  const entry = chosenVersion(catalog, id);
  if (!entry || !/^[A-Za-z0-9]{8}$/.test(catalog.project_id) || !/^[a-f0-9]{64}$/.test(entry.source_sha256)) throw new Error('Version ausdrücklich aus aktueller Liste auswählen');
  if (consent !== true) throw new Error('Modrinth-Metadatenverbindung bestätigen');
  if (dependencyWarning(entry) && acknowledged !== true) throw new Error('Abhängigkeiten/Konflikte beachten');
  return {projectId: catalog.project_id, versionId: entry.version.id, sourceSha256: entry.source_sha256, consent: true, acknowledgeDependencies: acknowledged === true};
}
export function dependencyLabel(kind) {
  return ({required: 'Erforderlich', optional: 'Optional', incompatible: 'Inkompatibel', embedded: 'Eingebettet'})[kind] || 'Unbekannt';
}
export function addToCollection(collection, catalog, id) {
  const entry = chosenVersion(catalog, id);
  if (!entry || !/^[A-Za-z0-9]{8}$/.test(entry.version.id) || !/^[a-f0-9]{64}$/.test(entry.source_sha256)) throw new Error('Aktuelle Version ausdrücklich auswählen');
  if (catalog.project_id === 'P7dR8mSH') throw new Error('Fabric API wird von Nova verwaltet');
  if (collection.length >= 16 || collection.some(item => item.project_id === catalog.project_id)) throw new Error('Maximal 16 verschiedene Projekte; alte Version zuerst entfernen');
  return [...collection, {project_id: catalog.project_id, version_id: entry.version.id, source_sha256: entry.source_sha256,
    title: catalog.title, number: entry.version.number, license: catalog.license, dependencies: entry.version.dependencies}];
}
export function collectionRequest(collection, consent) {
  if (consent !== true) throw new Error('Modrinth-Metadatenverbindung bestätigen');
  if (!collection.length || collection.length > 16) throw new Error('1 bis 16 Projekte auswählen');
  const projects = new Set();
  const selections = collection.map(item => {
    if (!/^[A-Za-z0-9]{8}$/.test(item.project_id) || !/^[A-Za-z0-9]{8}$/.test(item.version_id) || !/^[a-f0-9]{64}$/.test(item.source_sha256) || projects.has(item.project_id)) throw new Error('Ungültige/doppelte Projektauswahl');
    projects.add(item.project_id);
    return {project_id: item.project_id, version_id: item.version_id, source_sha256: item.source_sha256};
  });
  return {selections, consent: true};
}
export function updateRequest(rows, selected, consent) {
  if (consent !== true) throw new Error('Modrinth-Metadatenverbindung bestätigen');
  const files = rows.filter(row => selected[row.artifact.file]).map(row => {
    if (!row.source || row.issue) throw new Error('Nur Dateien mit aufgezeichneter Herkunft prüfen');
    return row.artifact.file;
  });
  if (!files.length || files.length > 16) throw new Error('1 bis 16 lokale Dateien bewusst wählen');
  return {files, consent: true};
}
export function replacementTargets(rows, oldFile) {
  const old = rows?.find(row => row.artifact.file === oldFile);
  if (!old?.enabled || !old.source || old.issue) return [];
  return rows.filter(row => !row.enabled && row.source && !row.issue &&
    row.source.project_id === old.source.project_id && row.source.version_id !== old.source.version_id);
}
export function replacementRequest(preview, confirmed) {
  if (confirmed !== true) throw new Error('Versionswechsel ausdrücklich bestätigen');
  if (!preview || !/^[a-f0-9]{64}$/.test(preview.source_sha256)) throw new Error('Lokale Vorschau erneut prüfen');
  return {oldFile: preview.old.file, newFile: preview.new.file, sourceSha256: preview.source_sha256, confirmed: true};
}
