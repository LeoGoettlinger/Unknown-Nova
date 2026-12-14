import {test} from 'node:test';
import assert from 'node:assert/strict';
import {projectSuggestions,suggestionRequest,suggestionResult} from '../src/lib/suggestions.js';
const id='AANobbMI';
const result=()=>({project_id:id,title:'Sodium',license:'LGPL',versions:[{version:{project_id:id,id:'Version1'},source_sha256:'a'.repeat(64)}]});
test('local optional suggestions contain only fixed project hints, no URLs, versions or default enablement',()=>{
  assert.deepEqual(projectSuggestions.map(e=>e.project_id),['AANobbMI','YL57xq9U']);
  assert.ok(Object.isFrozen(projectSuggestions));
  for (const entry of projectSuggestions) {
    assert.ok(Object.isFrozen(entry));assert.deepEqual(Object.keys(entry).sort(),['note','project_id','purpose','title']);
    assert.doesNotMatch(JSON.stringify(entry),/https?:|\.jar|version_id|enabled/);
  }
});
test('project requests require an explicit known suggestion, fresh metadata consent and online mode',()=>{
  assert.deepEqual(suggestionRequest(id,true,false),{projectId:id,versionId:null,consent:true});
  for (const args of [[id,false,false],[id,true,true],['P7dR8mSH',true,false],['../sodium',true,false],['aanobbmi',true,false]]) assert.throws(()=>suggestionRequest(...args));
});
test('a suggestion never auto-selects versions and can honestly return no compatible releases',()=>{
  const metadata=result();assert.equal(suggestionResult(id,metadata),metadata);
  const empty={...metadata,versions:[]};assert.equal(suggestionResult(id,empty),empty);
  assert.equal(metadata.selected_version,undefined);
});
test('cross-project metadata, malformed pins and unsupported response shape fail closed',()=>{
  for (const alter of [v=>v.project_id='YL57xq9U',v=>v.title='',v=>v.license='',v=>v.versions=null,v=>v.versions=Array(21).fill(v.versions[0]),v=>v.versions[0].version.project_id='YL57xq9U',v=>v.versions[0].source_sha256='invalid',v=>v.versions[0].version.id='../bad']) {
    const value=result();alter(value);assert.throws(()=>suggestionResult(id,value));
  }
  assert.throws(()=>suggestionResult('Unknown1',result()));
});
