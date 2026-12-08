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
