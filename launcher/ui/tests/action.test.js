import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
const source=await readFile(new URL('../src/App.svelte',import.meta.url),'utf8');
const body=source.slice(source.indexOf('  async function action('),source.indexOf('  async function check(')).trim();
// Execute the actual production action body with controlled asynchronous refresh.
const bind=new Function('state',`with(state) {return (${body});}`);
function state(refresh) {return {native:true,initialized:true,busy:false,running:false,code:null,speed:0,progress:0,max:1,failure:'',message:'',addLog(){},refresh};}
test('production UI action keeps its gate until post-command refresh finishes',async()=>{
  let finish;const s=state(()=>new Promise(resolve=>finish=resolve));const action=bind(s);let mutations=0;
  const first=action(async()=>{mutations++;});await Promise.resolve();
  assert.equal(s.busy,true);await action(async()=>{mutations++;});assert.equal(mutations,1);
  finish();await first;assert.equal(s.busy,false);
});
test('failed refresh releases UI gate while retaining original action error',async()=>{
  const s=state(async()=>{throw new Error('refresh failure');});const action=bind(s);
  await action(async()=>{throw new Error('original failure');});
  assert.equal(s.busy,false);assert.match(s.failure,/original failure/);
});
test('refresh-only failure is shown and still releases UI gate',async()=>{
  const s=state(async()=>{throw new Error('refresh failure');});await bind(s)(async()=>{});
  assert.equal(s.busy,false);assert.match(s.failure,/refresh failure/);
});
