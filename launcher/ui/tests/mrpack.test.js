import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mrpackManifest } from '../src/lib/mrpack.js';
const row = (file, required = true) => ({file, required, artifact: {file, size: 7, sha256: 'a'.repeat(64)}});
const preview = () => ({name: 'Pack', version: '1', blocked: false, server_only: 1, files: [row('Required.jar'), row('Optional.jar', false)]});
test('required local matches are adopted only on explicit translation; optional mods start deselected', () => {
  const value = preview();
  const manifest = JSON.parse(mrpackManifest(value));
  assert.deepEqual(manifest.mods.map(m => m.file), ['Required.jar']);
  assert.deepEqual(JSON.parse(mrpackManifest(value, {'Optional.jar': true})).mods.map(m => m.file), ['Required.jar', 'Optional.jar']);
  assert.equal(value.files[1].enabled, undefined);
});
test('blocked, absent, missing required and explicitly chosen missing optional rows are never adopted', () => {
  assert.throws(() => mrpackManifest(null));
  assert.throws(() => mrpackManifest({...preview(), blocked: true}));
  const missing = preview(); missing.files[0].artifact = null;
  assert.throws(() => mrpackManifest(missing));
  const optional = preview(); optional.files[1].artifact = null;
  assert.equal(JSON.parse(mrpackManifest(optional)).mods.length, 1);
  assert.throws(() => mrpackManifest(optional, {'Optional.jar': true}));
});
test('export is plain Nova selection without archive paths, download URLs, server files or private metadata', () => {
  const value = preview(); value.files[0].artifact.downloads = ['https://example.org/test']; value.archive_path = '/home/private.mrpack';
  const manifest = JSON.parse(mrpackManifest(value));
  assert.deepEqual(Object.keys(manifest), ['schema', 'name', 'minecraft', 'loader', 'mods']);
  assert.deepEqual(Object.keys(manifest.mods[0]), ['file', 'size', 'sha256']);
  assert.doesNotMatch(JSON.stringify(manifest), /https:|private|server_only/);
  value.files[0].artifact.file = 'Different.jar'; assert.throws(() => mrpackManifest(value));
});

test('download selection needs fresh fingerprint and per-action consent, with no implicit required downloads', async () => {
  const { mrpackDownloadRequest } = await import('../src/lib/mrpack.js');
  const value = {source_sha256: 'c'.repeat(64), has_overrides: false, files: [
    {file: 'Required.jar', required: true, downloadable: true, download_size: 100},
    {file: 'Optional.jar', required: false, downloadable: true, download_size: 200},
  ]};
  assert.throws(() => mrpackDownloadRequest(value, {}, true));
  assert.throws(() => mrpackDownloadRequest(value, {'Required.jar': true}, false));
  assert.throws(() => mrpackDownloadRequest({...value, has_overrides: true}, {'Required.jar': true}, true));
  assert.throws(() => mrpackDownloadRequest({...value, source_sha256: ''}, {'Required.jar': true}, true));
  assert.deepEqual(mrpackDownloadRequest(value, {'Optional.jar': true}, true), {sourceSha256: 'c'.repeat(64), files: ['Optional.jar'], consent: true});
  value.files[1].artifact = {file: 'Optional.jar'};
  assert.throws(() => mrpackDownloadRequest(value, {'Optional.jar': true}, true));
  value.files[0].download_size = 513 * 1024 * 1024;
  assert.throws(() => mrpackDownloadRequest(value, {'Required.jar': true}, true));
});

test('override quarantine requests need an explicit content preview and contain no trusted destination/payload', async () => {
  const {overrideRequest} = await import('../src/lib/mrpack.js');
  const preview = {source_sha256: 'a'.repeat(64), files: [{path: 'config/test.json'}], directory: '/untrusted'};
  assert.throws(() => overrideRequest(preview, false), /bestätigen/);
  assert.throws(() => overrideRequest(null, true), /prüfen/);
  assert.throws(() => overrideRequest({...preview, files: []}, true), /prüfen/);
  assert.deepEqual(overrideRequest(preview, true), {sourceSha256: 'a'.repeat(64), confirmed: true});
});

test('instance downloads use the full payload pin, explicit selection and separate network consent', async () => {
  const {instanceDownloadRequest} = await import('../src/lib/mrpack.js');
  const sources = {overrides: {source_sha256: 'd'.repeat(64), files: [{path: 'config/test.json'}]}, mods: {has_overrides: true, source_sha256: 'c'.repeat(64), files: [{file: 'Required.jar', downloadable: true, download_size: 10, artifact: null}]}};
  assert.deepEqual(instanceDownloadRequest(sources, {'Required.jar': true}, true), {sourceSha256: 'd'.repeat(64), files: ['Required.jar'], consent: true});
  for (const [selected, consent] of [[{}, true], [{'Required.jar': true}, false], [{'Unknown.jar': true}, true]]) assert.throws(() => instanceDownloadRequest(sources, selected, consent));
  for (const change of [v => v.overrides.source_sha256 = '', v => v.overrides.files = null, v => v.mods.files = null, v => v.mods.files[0].artifact = {}, v => v.mods.files[0].downloadable = false, v => v.mods.files[0].download_size = 513*1024*1024]) {
    const value = structuredClone(sources);change(value);assert.throws(() => instanceDownloadRequest(value, {'Required.jar': true}, true));
  }
  assert.throws(() => instanceDownloadRequest(null, {}, true));
});

test('optional client mods default empty, reject required/server/unknown names and require exact fresh plan for installation', async () => {
  const {instanceOptionalFiles,instanceInstallRequest} = await import('../src/lib/mrpack.js');
  const sources={overrides:{source_sha256:'a'.repeat(64)},mods:{files:[{file:'Required.jar',required:true},{file:'Optional.jar',required:false},{file:'Second.jar',required:false}]}};
  assert.deepEqual(instanceOptionalFiles(sources,{}),[]);
  assert.deepEqual(instanceOptionalFiles(sources,{'Second.jar':true,'Optional.jar':true}),['Optional.jar','Second.jar']);
  for (const name of ['Required.jar','Server.jar','optional.jar','../Unknown.jar']) assert.throws(() => instanceOptionalFiles(sources,{[name]:true}));
  const choice={plan:{overrides:sources.overrides},plan_sha256:'b'.repeat(64),optional_files:['Optional.jar']};
  assert.deepEqual(instanceInstallRequest(choice,sources,{'Optional.jar':true},true),{sourceSha256:'a'.repeat(64),planSha256:'b'.repeat(64),optionalFiles:['Optional.jar'],confirmed:true});
  assert.throws(() => instanceInstallRequest(choice,sources,{'Optional.jar':true},false));
  assert.throws(() => instanceInstallRequest(choice,sources,{},true));
  assert.throws(() => instanceInstallRequest({...choice,plan_sha256:''},sources,{'Optional.jar':true},true));
  assert.throws(() => instanceInstallRequest({...choice,plan:{overrides:{source_sha256:'c'.repeat(64)}}},sources,{'Optional.jar':true},true));
});

test('plain pack sources with zero seeds keep full-content download consent distinct from legacy index pin and quarantine', async () => {
  const {instanceDownloadRequest,overrideRequest,instanceInstallRequest} = await import('../src/lib/mrpack.js');
  const sources={overrides:{source_sha256:'a'.repeat(64),files:[]},mods:{has_overrides:false,source_sha256:'b'.repeat(64),files:[{file:'Plain.jar',required:true,downloadable:true,download_size:7,artifact:null}]}};
  assert.deepEqual(instanceDownloadRequest(sources,{'Plain.jar':true},true),{sourceSha256:'a'.repeat(64),files:['Plain.jar'],consent:true});
  assert.throws(()=>instanceDownloadRequest(sources,{'Plain.jar':true},false));
  assert.throws(()=>overrideRequest(sources.overrides,true));
  const choice={plan:{overrides:sources.overrides},plan_sha256:'c'.repeat(64),optional_files:[]};
  assert.deepEqual(instanceInstallRequest(choice,sources,{},true),{sourceSha256:'a'.repeat(64),planSha256:'c'.repeat(64),optionalFiles:[],confirmed:true});
});

test('index ZIPs cannot silently pass through legacy JAR-only adoption or transfer', async()=>{
  const {mrpackDownloadRequest}=await import('../src/lib/mrpack.js');const data={file:'resourcepacks/Pack.zip',required:true,artifact:null,downloadable:true,download_size:22};
  const value={...preview(),blocked:false,source_sha256:'a'.repeat(64),has_overrides:false,data_files:[data]};
  assert.throws(()=>mrpackManifest(value));assert.throws(()=>mrpackDownloadRequest(value,{'Required.jar':true},true));
});
test('isolated ZIP download choices need full archive pin and their own per-action consent',async()=>{
  const {instanceDownloadRequest,instanceOptionalFiles}=await import('../src/lib/mrpack.js');
  const sources={overrides:{source_sha256:'a'.repeat(64),files:[]},mods:{files:[],data_files:[{file:'resourcepacks/Pack.zip',required:true,downloadable:true,download_size:22},{file:'shaderpacks/Shader.zip',required:false,downloadable:true,download_size:22}]}};
  assert.deepEqual(instanceOptionalFiles(sources,{}),[]);
  assert.deepEqual(instanceOptionalFiles(sources,{'shaderpacks/Shader.zip':true}),['shaderpacks/Shader.zip']);
  assert.throws(()=>instanceOptionalFiles(sources,{'resourcepacks/Pack.zip':true}));assert.throws(()=>instanceOptionalFiles(sources,{'config/test.json':true}));
  assert.throws(()=>instanceDownloadRequest(sources,{'resourcepacks/Pack.zip':true},false));
  assert.deepEqual(instanceDownloadRequest(sources,{'resourcepacks/Pack.zip':true},true),{sourceSha256:'a'.repeat(64),files:['resourcepacks/Pack.zip'],consent:true});
  sources.mods.data_files[0].artifact={file:'resourcepacks/Pack.zip'};assert.throws(()=>instanceDownloadRequest(sources,{'resourcepacks/Pack.zip':true},true));
});
