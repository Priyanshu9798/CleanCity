import test from 'node:test';
import assert from 'node:assert/strict';
import {municipalRows,sameWard} from '../src/features/operations/municipality.mjs';
import {visible,transition} from '../src/features/operations/model.mjs';
const rows=[{id:'a',ward:48},{id:'b',municipalityId:2,ward:48},{id:'c',municipalityId:2,ward:52}];
test('same ward number does not cross municipality boundaries',()=>{assert.equal(sameWard(rows[0],rows[1]),false);assert.deepEqual(municipalRows(rows,{role:'WARD_OFFICER',municipalityId:2,ward:48}).map(x=>x.id),['b']);});
test('city admin and super admin have distinct record scopes',()=>{assert.equal(visible(rows,{role:'CITY_ADMIN',municipalityId:2}).length,2);assert.equal(visible(rows,{role:'SUPER_ADMIN'}).length,3);});
test('cross-city pickup transition is rejected',()=>{assert.throws(()=>transition({requests:rows},'a',{role:'CITY_ADMIN',municipalityId:2},'APPROVED'),/not accessible/);});

import {onShift,toggleShift} from '../src/features/operations/municipality.mjs';
test('worker shifts do not leak across accounts or municipalities',()=>{const db={shift:true};const a={role:'WORKER',email:'a'},b={role:'WORKER',email:'b'},c={...a,municipalityId:2};assert.equal(onShift(db,a),false);toggleShift(db,a);assert.equal(onShift(db,a),true);assert.equal(onShift(db,b),false);assert.equal(onShift(db,c),false);toggleShift(db,a);assert.equal(onShift(db,a),false);});
test('another worker shift cannot authorize pickup transition',()=>{const a={role:'WORKER',email:'a'},b={role:'WORKER',email:'b'};const db={requests:[{id:'x',worker:'b',status:'ASSIGNED'}]};toggleShift(db,a);assert.throws(()=>transition(db,'x',b,'ON_THE_WAY'),/Start shift/);});
