import {test} from 'node:test';import assert from 'node:assert/strict';import {distance,optimize,hotspots,nearest} from '../src/components/map/fleet.mjs';
test('nearest neighbour preserves source and visits all stops',()=>{const s=[{id:2,point:[0,2]},{id:1,point:[0,1]}];assert.deepEqual(optimize([0,0],s).map(x=>x.id),[1,2]);assert.equal(s[0].id,2)});
test('density rejects missing coordinates and aggregates valid points',()=>{assert.equal(hotspots([{lat:23.23,lng:77.43},{lat:23.23,lng:77.43},{lat:null,lng:1}])[0].count,2)});
test('nearest ignores unavailable vehicles',()=>{assert.equal(nearest([0,0],[{status:'Offline',point:[0,0]},{id:2,status:'Available',point:[0,1]}]).id,2);assert.equal(nearest([0,0],[]),null);assert.ok(distance([0,0],[0,1])>110000)});
