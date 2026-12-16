import { test } from 'node:test';
import assert from 'node:assert/strict';
import { instanceSelectionBlocked, instanceArchiveRequest } from '../src/lib/instances.js';

test('missing diagnostics and unresolved selection never masquerade as default', () => {
  for (const value of [null, {}, {entries:[],selected:'missing'}, {entries:[],selected:null,selection_error:'Corrupt pointer'}]) assert.equal(instanceSelectionBlocked(value),true);
});
test('healthy explicit selection or real default stays usable despite unrelated damaged entries', () => {
  const catalog={entries:[{id:'healthy'}],selected:'healthy',issues:[{id:'bad',message:'Incomplete'}],selection_error:null};
  assert.equal(instanceSelectionBlocked(catalog),false);
  assert.equal(instanceSelectionBlocked({...catalog,selected:null}),false);
  assert.equal(instanceSelectionBlocked({...catalog,selection_error:'Selected bytes changed'}),true);
});

test('archive actions require fresh healthy catalog entry, explicit consent and an unselected source',()=>{
  const id='a'.repeat(64), catalog={selected:null,entries:[{id}],archived:[],selection_error:null};
  const pending={id,kind:'archive'};assert.deepEqual(instanceArchiveRequest(catalog,pending,true),{id,confirmed:true});
  for(const [c,p,confirm] of [[catalog,pending,false],[null,pending,true],[{...catalog,selected:id},pending,true],[catalog,{id:'../default',kind:'archive'},true],[catalog,{id,kind:'delete'},true],[{...catalog,entries:[]},pending,true]]) assert.throws(()=>instanceArchiveRequest(c,p,confirm));
});
test('restore never overwrites an existing active tree, trusts unknown archive entry or clears blocked selection',()=>{
  const id='a'.repeat(64),catalog={selected:null,entries:[],archived:[{id}],selection_error:null},pending={id,kind:'restore'};
  assert.deepEqual(instanceArchiveRequest(catalog,pending,true),{id,confirmed:true});
  for(const c of [{...catalog,entries:[{id}]},{...catalog,archived:[]},{...catalog,selection_error:'Corrupt pointer'}]) assert.throws(()=>instanceArchiveRequest(c,pending,true));
});

test('selected dependency requests bind an explicit current identity and do not turn bad pointers into default',async()=>{
  const {selectedDependencyRequest}=await import('../src/lib/instances.js');
  const id='a'.repeat(64),catalog={selected:id,entries:[{id}],selection_error:null};
  assert.deepEqual(selectedDependencyRequest(catalog),{expectedInstanceId:id});assert.deepEqual(selectedDependencyRequest({...catalog,selected:null}),{expectedInstanceId:null});
  for(const value of [null,{...catalog,selection_error:'Bad pointer'},{...catalog,entries:[]},{selected:'../bad',entries:[{id:'../bad'}]}]) assert.throws(()=>selectedDependencyRequest(value),/Fallback/);
});
test('selected dependency results must carry the same identity, selected scope and both pins',async()=>{
  const {selectedDependencyResult}=await import('../src/lib/instances.js');
  const id='a'.repeat(64),value={instance_id:id,context_sha256:'b'.repeat(64),report:{scope:'selected_game_selection',selection_sha256:'c'.repeat(64),mods:[],relations:[]}};
  assert.equal(selectedDependencyResult(value,id),value);
  for(const changed of [{...value,instance_id:null},{...value,context_sha256:'bad'},{...value,report:{...value.report,scope:'saved_standard_selection'}},{...value,report:{...value.report,relations:null}}]) assert.throws(()=>selectedDependencyResult(changed,id),/Spielinstanz/);
});
test('an explicit selected default remains distinct from an absent selected-context report',async()=>{
  const {selectedDependencyResult}=await import('../src/lib/instances.js');
  const value={instance_id:null,context_sha256:'b'.repeat(64),report:{scope:'selected_game_selection',selection_sha256:'c'.repeat(64),mods:[],relations:[]}};
  assert.equal(selectedDependencyResult(value,null),value);assert.throws(()=>selectedDependencyResult({...value,instance_id:undefined},null));
});
