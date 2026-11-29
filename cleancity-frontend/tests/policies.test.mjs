/**
 * Deterministic tests for booking constraints, SLA calculation and reassignment capacity.
 */
import test from 'node:test';
import assert from 'node:assert/strict';
import { validateBooking, slaState, proposeReassignment } from '../src/features/operations/policies.mjs';
const input = { owner: 'c', address: 'Home', date: '2027-01-02', slot: 'Morning', ward: 48 };
const now = new Date(2027, 0, 1);
const fixture = () => ({ requests: [], workers: [{ email: 'a', ward: 48, status: 'Active' }, { email: 'b', ward: 48, status: 'Active' }], rules: { capacity: 1 }, holidays: [] });
test('booking rejects past dates, invalid dates and holidays', () => { const d = fixture(); assert.throws(() => validateBooking(d, { ...input, date: '2026-01-01' }, now)); assert.throws(() => validateBooking(d, { ...input, date: '2027-02-30' }, now)); d.holidays.push({ date: input.date }); assert.throws(() => validateBooking(d, input, now)); });
test('booking rejects duplicate and full slots', () => { const d = fixture(); validateBooking(d, input, now); d.requests.push({ ...input, status: 'PENDING' }); assert.throws(() => validateBooking(d, input, now)); d.requests.push({ ...input, owner: 'd', status: 'PENDING' }); assert.throws(() => validateBooking(d, { ...input, owner: 'e' }, now)); });
test('SLA overdue and unknown timestamps', () => { assert.equal(slaState({ severity: 'High', createdAt: '2027-01-01T00:00:00Z' }, Date.parse('2027-01-02T01:00:00Z')).label, 'Overdue'); assert.equal(slaState({}).label, 'Unknown'); });
test('reassignment respects ward and capacity without mutation', () => { const d = fixture(); d.requests = [{ ...input, id: '1', worker: 'a', status: 'ASSIGNED' }, { ...input, id: '2', worker: 'a', status: 'ASSIGNED' }]; assert.deepEqual(proposeReassignment(d, 'a'), [{ id: '1', worker: 'b' }, { id: '2', worker: null }]); assert.equal(d.requests[0].worker, 'a'); });
