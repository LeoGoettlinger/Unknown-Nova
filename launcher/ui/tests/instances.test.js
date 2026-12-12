import { test } from 'node:test';
import assert from 'node:assert/strict';
import { instanceSelectionBlocked } from '../src/lib/instances.js';

test('missing diagnostics and unresolved selection never masquerade as default', () => {
  for (const value of [null, {}, {entries:[],selected:'missing'}, {entries:[],selected:null,selection_error:'Corrupt pointer'}]) assert.equal(instanceSelectionBlocked(value),true);
});
test('healthy explicit selection or real default stays usable despite unrelated damaged entries', () => {
  const catalog={entries:[{id:'healthy'}],selected:'healthy',issues:[{id:'bad',message:'Incomplete'}],selection_error:null};
  assert.equal(instanceSelectionBlocked(catalog),false);
  assert.equal(instanceSelectionBlocked({...catalog,selected:null}),false);
  assert.equal(instanceSelectionBlocked({...catalog,selection_error:'Selected bytes changed'}),true);
});
