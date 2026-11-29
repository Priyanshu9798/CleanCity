import test from 'node:test';
import assert from 'node:assert/strict';
import {transition} from '../src/features/operations/model.mjs';
// Non-operational roles must not acquire citizen cancellation privileges.
test('operator and super administrator cannot cancel a pickup',()=>{
 for(const role of ['CENTER_OPERATOR','SUPER_ADMIN']){
  const db={requests:[{id:'x',status:'PENDING'}]};
  assert.throws(()=>transition(db,'x',{role,email:'demo'},'CANCELLED'),/Invalid transition/);
  assert.equal(db.requests[0].status,'PENDING');
 }
});
