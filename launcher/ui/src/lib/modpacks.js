// Local selection helpers only. Native validation is always authoritative.
export function modpackDraft(catalog) {
  // A changed file must be explicitly re-approved, never silently trusted again.
  return Object.fromEntries(catalog.files.map(row => [row.artifact.file, row.enabled && row.present && !row.changed]));
}
export function selectionManifest(catalog, name, selected) {
  if (!catalog || !name.trim() || name.length > 64 || /[\u0000-\u001f\u007f]/.test(name)) throw new Error('Modpackname fehlt oder ist ungültig');
  const mods = catalog.files.filter(row => selected[row.artifact.file]).map(row => {
    if (!row.present) throw new Error(`Moddatei fehlt: ${row.artifact.file}`);
    return {...row.artifact};
  });
  return JSON.stringify({schema: 1, name, minecraft: '26.2', loader: 'fabric', mods}, null, 2);
}
