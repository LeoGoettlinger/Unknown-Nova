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
