import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { chosenVersion, dependencyWarning, prepareRequest, dependencyLabel } from '../src/lib/modrinth.js';
const catalog = dependencies => ({project_id: 'AANobbMI', versions: [{source_sha256: 'a'.repeat(64), version: {id: 'Version1', dependencies}}]});
test('no default version or stale selection, and metadata consent required', () => {
  const data = catalog([]);
  assert.equal(chosenVersion(null, ''), null);
  assert.equal(chosenVersion(data, ''), null);
  assert.throws(() => prepareRequest(data, 'Other123', true, true), /auswählen/);
  assert.throws(() => prepareRequest(data, 'Version1', false, true), /bestätigen/);
  assert.throws(() => prepareRequest(data, 'Version1', 'true', true), /bestätigen/);
  const result = prepareRequest(data, 'Version1', true, false);
  assert.deepEqual(result, {projectId: 'AANobbMI', versionId: 'Version1', sourceSha256: 'a'.repeat(64), consent: true, acknowledgeDependencies: false});
  assert.ok(!('url' in result) && !('files' in result) && !('manifest' in result));
});
test('required and incompatible dependencies need explicit acknowledgement, optional do not', () => {
  for (const kind of ['required', 'incompatible']) {
    const data = catalog([{kind, project_id: 'Dep12345'}]);
    assert.equal(dependencyWarning(chosenVersion(data, 'Version1')), true);
    assert.throws(() => prepareRequest(data, 'Version1', true, false), /Abhängigkeiten/);
    assert.equal(prepareRequest(data, 'Version1', true, true).acknowledgeDependencies, true);
  }
  for (const kind of ['optional', 'embedded']) assert.equal(dependencyWarning(chosenVersion(catalog([{kind}]), 'Version1')), false);
  assert.equal(dependencyLabel('incompatible'), 'Inkompatibel');
});
test('invalid metadata pins cannot become preparation requests', () => {
  const data = catalog([]); data.versions[0].source_sha256 = 'bad';
  assert.throws(() => prepareRequest(data, 'Version1', true, true), /auswählen/);
});
test('UI has explicit native metadata steps, no browser API fetch or automatic search', async () => {
  const app = await readFile(new URL('../src/lib/main/settings/ModsSettings.svelte', import.meta.url), 'utf8');
  for (const name of ['nova_modrinth_search', 'nova_modrinth_versions', 'nova_modrinth_prepare']) assert.ok(app.includes(name));
  assert.match(app, /modrinthConsent = false/);
  assert.match(app, /modrinthVersionId = ''/);
  assert.match(app, /Keine Hintergrundsuche/);
  assert.doesNotMatch(app, /fetch\s*\(|https:\/\/api\.modrinth\.com/);
  const prepare = app.slice(app.indexOf('const prepareModrinth'), app.indexOf('const previewMrpack'));
  assert.doesNotMatch(prepare, /nova_mrpack_download|nova_modpack_apply/);
  assert.match(prepare, /mrNetworkConsent = false/);
});

test('collection requires deliberate additions and strips UI metadata from IPC', async () => {
  const {addToCollection, collectionRequest} = await import('../src/lib/modrinth.js');
  const data = {...catalog([]), title: 'Sodium', license: 'LGPL'};
  const original = [];
  assert.throws(() => addToCollection(original, data, ''), /auswählen/);
  const collection = addToCollection(original, data, 'Version1');
  assert.equal(original.length, 0);
  assert.equal(collection.length, 1);
  assert.throws(() => collectionRequest(collection, false), /bestätigen/);
  assert.deepEqual(collectionRequest(collection, true), {selections: [{project_id: 'AANobbMI', version_id: 'Version1', source_sha256: 'a'.repeat(64)}], consent: true});
});
test('duplicate projects and managed Fabric API cannot be added to collection', async () => {
  const {addToCollection} = await import('../src/lib/modrinth.js');
  const data = catalog([]), one = addToCollection([], data, 'Version1');
  assert.throws(() => addToCollection(one, data, 'Version1'), /verschiedene Projekte/);
  assert.throws(() => addToCollection([], {...data, project_id: 'P7dR8mSH'}, 'Version1'), /Nova verwaltet/);
  assert.throws(() => addToCollection(Array(16).fill({project_id: 'Other123'}), data, 'Version1'), /16/);
});
test('collection preparation rejects empty invalid duplicate and oversized choices', async () => {
  const {collectionRequest} = await import('../src/lib/modrinth.js');
  const good = {project_id: 'AANobbMI', version_id: 'Version1', source_sha256: 'a'.repeat(64)};
  for (const invalid of [[], [good, good], Array(17).fill(good), [{...good, version_id: '../bad'}], [{...good, source_sha256: 'bad'}]]) {
    assert.throws(() => collectionRequest(invalid, true));
  }
});
test('collection UI navigates explicit dependency IDs without choosing or downloading automatically', async () => {
  const app = await readFile(new URL('../src/lib/main/settings/ModsSettings.svelte', import.meta.url), 'utf8');
  assert.match(app, /loadModrinthVersions\(dep.project_id, dep.version_id\)/);
  assert.match(app, /modrinthVersionId = ''/);
  assert.match(app, /modrinthCollection = \[\]/);
  const prepare = app.slice(app.indexOf('const prepareModrinthCollection'), app.indexOf('const previewMrpack'));
  assert.match(prepare, /nova_modrinth_prepare_set/);
  assert.doesNotMatch(prepare, /nova_mrpack_download|nova_modpack_apply/);
  assert.match(prepare, /mrNetworkConsent = false/);
});

test('update metadata requests require consent and deliberate traceable local file selection', async () => {
  const {updateRequest} = await import('../src/lib/modrinth.js');
  const row = {artifact: {file: 'Local.jar'}, source: {project_id: 'Proj1234'}, issue: null};
  assert.throws(() => updateRequest([row], {'Local.jar': true}, false), /bestätigen/);
  assert.throws(() => updateRequest([row], {}, true), /1 bis 16/);
  assert.throws(() => updateRequest([{...row, source: null}], {'Local.jar': true}, true), /Herkunft/);
  assert.throws(() => updateRequest([{...row, issue: 'changed'}], {'Local.jar': true}, true), /Herkunft/);
  assert.throws(() => updateRequest(Array(17).fill(row), {'Local.jar': true}, true), /1 bis 16/);
  assert.deepEqual(updateRequest([row], {'Local.jar': true, 'Foreign.jar': true}, true), {files: ['Local.jar'], consent: true});
});
test('updates UI separates offline origin inventory, metadata check, details and activation', async () => {
  const app = await readFile(new URL('../src/lib/main/settings/ModsSettings.svelte', import.meta.url), 'utf8');
  const logic = app.slice(app.indexOf('const loadUpdateLocal'), app.indexOf('const previewMrpack'));
  assert.match(logic, /nova_modrinth_local/);
  assert.match(logic, /nova_modrinth_updates/);
  assert.match(logic, /updateResults = null/);
  assert.doesNotMatch(logic, /nova_mrpack_download|nova_modpack_apply|nova_modrinth_prepare/);
  assert.match(app, /loadModrinthVersions\(row.project_id, candidate.version.id\)/);
  assert.match(app, /Kein automatisches Update, Überschreiben oder Aktivieren/);
});

test('offline replacement targets require active origin and inactive different version of same project', async () => {
  const {replacementTargets, replacementRequest} = await import('../src/lib/modrinth.js');
  const row = (file, version, enabled = false, project = 'Proj1234') => ({artifact: {file}, enabled, source: {project_id: project, version_id: version}, issue: null});
  const old = row('Old.jar', 'Version1', true), good = row('New.jar', 'Version2');
  const rows = [old, good, row('Active.jar', 'Version3', true), row('Same.jar', 'Version1'), row('Other.jar', 'Version2', false, 'Else1234'), {...good, artifact: {file: 'Bad.jar'}, issue: 'changed'}, {...good, source: null}];
  assert.deepEqual(replacementTargets(rows, 'Old.jar'), [good]);
  assert.deepEqual(replacementTargets(rows, 'New.jar'), []);
  assert.deepEqual(replacementTargets(null, 'Old.jar'), []);
  const p = {source_sha256: 'a'.repeat(64), old: old.artifact, new: good.artifact, after: {untrusted: true}};
  assert.throws(() => replacementRequest(p, false), /bestätigen/);
  assert.throws(() => replacementRequest(null, true), /Vorschau/);
  assert.deepEqual(replacementRequest(p, true), {oldFile: 'Old.jar', newFile: 'New.jar', sourceSha256: 'a'.repeat(64), confirmed: true});
});
test('offline replacement UI separates preview and explicit commit from all network operations', async () => {
  const app = await readFile(new URL('../src/lib/main/settings/ModsSettings.svelte', import.meta.url), 'utf8');
  const logic = app.slice(app.indexOf('function clearReplacement'), app.indexOf('const previewMrpack'));
  assert.match(logic, /nova_modrinth_replacement_preview/);
  assert.match(logic, /nova_modrinth_replacement_apply/);
  assert.match(logic, /replacementRequest\(replacementPreview, replacementConfirmed\)/);
  assert.match(logic, /clearReplacement\(\)/);
  assert.doesNotMatch(logic, /nova_mrpack_download|nova_modpack_apply|modrinthAction|fetch\(/);
  assert.match(app, /replacementConfirmed = false/);
  assert.match(app, /Beide Dateien behalten/);
});

test('saved collection requests store only identity pins and no network consent/display metadata',async()=>{
  const {saveCollectionRequest}=await import('../src/lib/modrinth.js');
  const selection={project_id:'ProjectA',version_id:'VersionA',source_sha256:'a'.repeat(64),title:'A',license:'stale',dependencies:[{kind:'required'}]};
  assert.deepEqual(saveCollectionRequest('Local',[selection]),{name:'Local',selections:[{project_id:'ProjectA',version_id:'VersionA',source_sha256:'a'.repeat(64)}],confirmed:true});
  for(const name of ['', ' ', 'bad\nname','x'.repeat(65),'ä'.repeat(33)]) assert.throws(()=>saveCollectionRequest(name,[selection]));
});
test('restoring pins never invents current API license/dependencies or network permission',async()=>{
  const {restoredCollection,collectionRequest}=await import('../src/lib/modrinth.js');
  const selections=[{project_id:'ProjectA',version_id:'VersionA',source_sha256:'a'.repeat(64)}];
  const restored=restoredCollection({schema:1,name:'Local',selections});assert.equal(restored[0].metadata_pending,true);
  assert.deepEqual(restored[0].dependencies,[]);assert.equal(restored[0].license,'Nicht erneut abgefragt');assert.throws(()=>collectionRequest(restored,false));
  assert.deepEqual(collectionRequest(restored,true),{selections,consent:true});
  for(const saved of [{schema:2,name:'Local',selections},{schema:1,name:'Local',selections:[...selections,...selections]},{schema:1,name:'Local',selections:[{...selections[0],project_id:'P7dR8mSH'}]}]) assert.throws(()=>restoredCollection(saved));
});


test('portable import request binds the native preview and requires separate confirmation and byte limit',async()=>{
  const {collectionImportRequest}=await import('../src/lib/modrinth.js');
  const preview={id:'a'.repeat(64)};
  assert.deepEqual(collectionImportRequest('{}',preview,true),{text:'{}',expectedId:preview.id,confirmed:true});
  assert.throws(()=>collectionImportRequest('{}',preview,false),/bestätigen/);
  for(const p of [null,{id:'../escape'},{id:'A'.repeat(64)}]) assert.throws(()=>collectionImportRequest('{}',p,true),/erneut/);
  assert.throws(()=>collectionImportRequest('ä'.repeat(8193),preview,true),/erneut/);
});
