// Diagnostics never silently turn a corrupt/missing pointer into the default game.
export function instanceSelectionBlocked(catalog) {
  return !catalog || !Array.isArray(catalog.entries) || !!catalog.selection_error ||
    (catalog.selected != null && !catalog.entries.some(entry => entry.id === catalog.selected));
}

// The pending operation must still refer to a healthy entry in the fresh catalog.
export function instanceArchiveRequest(catalog, pending, confirmed) {
  if (confirmed !== true || !pending || !['archive','restore'].includes(pending.kind) || !/^[a-f0-9]{64}$/.test(pending.id || '')) throw new Error('Archivaktion erneut prüfen und ausdrücklich bestätigen');
  if (instanceSelectionBlocked(catalog)) throw new Error('Zuerst Startauswahl ausdrücklich klären');
  const entries=pending.kind==='archive' ? catalog.entries : catalog.archived;
  if (!entries?.some(e=>e.id===pending.id)) throw new Error('Instanzliste erneut prüfen');
  if (pending.kind==='archive' && catalog.selected===pending.id) throw new Error('Zuerst eine andere Spielinstanz auswählen');
  if (pending.kind==='restore' && catalog.entries.some(e=>e.id===pending.id)) throw new Error('Instanz bereits vorhanden; kein Überschreiben');
  return {id:pending.id,confirmed:true};
}

export function selectedDependencyRequest(catalog) {
  if (instanceSelectionBlocked(catalog) || (catalog.selected != null && !/^[a-f0-9]{64}$/.test(catalog.selected))) throw new Error('Spielinstanzauswahl erneut prüfen; kein Standard-Fallback');
  return {expectedInstanceId:catalog.selected ?? null};
}
export function selectedDependencyResult(value, expected) {
  if (value?.instance_id !== expected || value.report?.scope !== 'selected_game_selection' || !/^[a-f0-9]{64}$/.test(value.context_sha256 || '') || !/^[a-f0-9]{64}$/.test(value.report?.selection_sha256 || '') || !Array.isArray(value.report?.mods) || !Array.isArray(value.report?.relations)) throw new Error('Diagnose gehört nicht sicher zur angezeigten Spielinstanz; erneut prüfen');
  return value;
}
