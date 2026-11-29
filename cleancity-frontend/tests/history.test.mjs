import {test} from 'node:test';
import assert from 'node:assert/strict';
import {recordChanges} from '../src/features/operations/history.mjs';
test('records creation and status changes without inventing old events',()=>{const before={requests:[],complaints:[]};const after={requests:[{id:'1',status:'PENDING'}],complaints:[]};recordChanges(before,after,'citizen','2026-11-29T00:00:00Z');const next=structuredClone(after);next.requests[0].status='APPROVED';recordChanges(after,next,'admin','2026-11-29T01:00:00Z');assert.equal(next.requests[0].history.length,2);assert.equal(next.requests[0].history[1].actor,'admin');assert.equal(next.requests[0].history[1].from,'PENDING');});
test('unchanged legacy record does not acquire fabricated history',()=>{const a={requests:[],complaints:[{id:'c',status:'OPEN'}]};const b=structuredClone(a);recordChanges(a,b,'admin');assert.equal(b.complaints[0].history,undefined);});
