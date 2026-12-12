// Diagnostics never silently turn a corrupt/missing pointer into the default game.
export function instanceSelectionBlocked(catalog) {
  return !catalog || !Array.isArray(catalog.entries) || !!catalog.selection_error ||
    (catalog.selected != null && !catalog.entries.some(entry => entry.id === catalog.selected));
}
