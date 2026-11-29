import test from 'node:test';
import assert from 'node:assert/strict';
import {createContracts} from '../src/api/contracts.mjs';
const client=Object.fromEntries(['get','post','patch','put','delete'].map(method=>[method,(...args)=>[method,...args]]));
test('contract methods preserve HTTP verb, encoded resource ID and body',()=>{const api=createContracts(client);assert.deepEqual(api.pickup.reschedule('A/B',{date:'2026-12-01'}),['patch','/pickup-requests/A%2FB/reschedule',{date:'2026-12-01'}]);assert.deepEqual(api.admin.vehicles.remove(2),['delete','/admin/vehicles/2']);assert.throws(()=>api.complaints.detail(''));});
test('contract query parameters and platform settings use documented routes',()=>{const api=createContracts(client);assert.deepEqual(api.public.centers({material:'paper'}),['get','/public/centers',{params:{material:'paper'}}]);assert.deepEqual(api.platform.updateFlags({tracking:false}),['put','/super/feature-flags',{tracking:false}]);});
