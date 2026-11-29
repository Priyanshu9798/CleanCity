import test from 'node:test';import assert from 'node:assert/strict';import {parseRoute,routeHash} from '../src/routes/detail.mjs';
test('detail route round trips record identity',()=>assert.deepEqual(parseRoute(routeHash('Complaint Detail','C/123')),{page:'Complaint Detail',id:'C/123'}));
test('malformed hash is handled',()=>assert.equal(parseRoute('#%ZZ').page,'Not Found'));
