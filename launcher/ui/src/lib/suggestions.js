// Optional project suggestions adapted from LiquidLauncher's recommended mods.
// No version pins, URLs, remote icons, auto-selection or compatibility promise.
export const projectSuggestions = Object.freeze([
  Object.freeze({project_id:'AANobbMI',title:'Sodium',purpose:'Rendering-Optimierung',note:'Die tatsächliche Wirkung hängt von System, Treibern und übrigen Mods ab.'}),
  Object.freeze({project_id:'YL57xq9U',title:'Iris',purpose:'Shader-Unterstützung',note:'Benötigte Zusatzmods und Grafikverträglichkeit separat prüfen. Shaderpakete werden nicht mitgeliefert.'}),
]);

export function suggestionRequest(projectId, consent, offline) {
  if (!projectSuggestions.some(entry=>entry.project_id===projectId)) throw new Error('Unbekannter Projektvorschlag');
  if (offline === true) throw new Error('Offline-Modus aktiv');
  if (consent !== true) throw new Error('Modrinth-Metadatenverbindung ausdrücklich erlauben');
  return {projectId,versionId:null,consent:true};
}

// A local suggestion never overrides the identity returned by the native checks.
export function suggestionResult(projectId, result) {
  if (!projectSuggestions.some(entry=>entry.project_id===projectId) || result?.project_id!==projectId ||
      typeof result.title!=='string' || !result.title.trim() || typeof result.license!=='string' || !result.license.trim() ||
      !Array.isArray(result.versions) || result.versions.length>20 ||
      result.versions.some(entry=>entry.version?.project_id!==projectId || !/^[A-Za-z0-9]{8}$/.test(entry.version?.id || '') || !/^[a-f0-9]{64}$/.test(entry.source_sha256 || ''))) {
    throw new Error('Projektvorschlag erneut prüfen: widersprüchliche Versionsmetadaten');
  }
  return result;
}
