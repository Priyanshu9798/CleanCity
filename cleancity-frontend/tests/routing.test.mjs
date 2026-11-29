import {test} from 'node:test';
import assert from 'node:assert/strict';
import {parseRoute,positionAt} from '../src/components/map/routing.mjs';
test('OSRM coordinates converted to Leaflet order',()=>assert.deepEqual(parseRoute({code:'Ok',routes:[{distance:100,duration:20,geometry:{coordinates:[[77,23],[78,24]]}}]}).points,[[23,77],[24,78]]));
test('reject missing road route',()=>assert.throws(()=>parseRoute({code:'NoRoute'})));
test('interpolation respects endpoints and segment lengths',()=>{const p=[[0,0],[0,1],[0,4]];assert.deepEqual(positionAt(p,0),[0,0]);assert.deepEqual(positionAt(p,.5),[0,2]);assert.deepEqual(positionAt(p,1),[0,4])});
