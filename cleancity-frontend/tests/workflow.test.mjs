/**
 * Domain regression tests exercise valid and invalid pickup transitions and record visibility.
 */
import test from 'node:test';
import assert from 'node:assert/strict';
import { transition, visible } from '../src/features/operations/model.mjs';
const citizen = { role: 'CITIZEN', email: 'c' }, admin = { role: 'CITY_ADMIN', email: 'a' }, worker = { role: 'WORKER', email: 'w' };
const fixture = () => ({ requests: [{ id: '1', owner: 'c', ward: 48, status: 'PENDING' }], workers: [{ email: 'w', ward: 48, status: 'Active' }], shifts: {'["1","w"]': true}, points: 0, rules: { points: 10 }, ledger: [], notifications: [] });
test('full collection workflow awards once', () => { let d = fixture(); for (const s of ['APPROVED', 'SCHEDULED', 'ASSIGNED'])
    transition(d, '1', admin, s, s === 'ASSIGNED' ? { worker: 'w' } : {}); for (const s of ['ON_THE_WAY', 'ARRIVED', 'COLLECTED'])
    transition(d, '1', worker, s, s === 'COLLECTED' ? { kg: 4, proof: 'photo.png', segregated: true } : {}); assert.equal(d.points, 10); assert.throws(() => transition(d, '1', worker, 'COLLECTED')); assert.equal(d.points, 10); });
test('invalid transitions and assignment blocked', () => { let d = fixture(); assert.throws(() => transition(d, '1', citizen, 'COLLECTED')); transition(d, '1', admin, 'APPROVED'); transition(d, '1', admin, 'SCHEDULED'); assert.throws(() => transition(d, '1', admin, 'ASSIGNED', { worker: 'other' })); });
test('scope filters citizen and worker', () => { let d = fixture(); assert.equal(visible(d.requests, worker).length, 0); assert.equal(visible(d.requests, citizen).length, 1); assert.equal(visible(d.requests, { role: 'WARD_OFFICER' }).length, 1); });
