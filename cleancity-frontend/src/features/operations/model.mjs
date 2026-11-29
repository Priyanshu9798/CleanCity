import {rewardPoints} from './platform.mjs';
import {municipalRows,sameWard,onShift} from './municipality.mjs';
import {earn} from '../rewards/ledger.mjs';
/**
 * Pickup state machine and record visibility. Validate transitions before mutation to avoid duplicate rewards and invalid assignment. Client-side checks are not security boundaries.
 */
export const adminRoles = ['CITY_ADMIN', 'WARD_OFFICER'];
export function visible(rows, user) { return municipalRows(rows,user).filter(x => user.role === 'WORKER' ? x.worker === user.email : user.role === 'CITIZEN' ? x.owner === user.email : true); }
export function transition(db, id, user, next, extra = {}) { const x = visible(db.requests, user).find(r => r.id === id); if (!x)
    throw Error('Request not accessible'); const allowed = adminRoles.includes(user.role) ? { PENDING: ['APPROVED'], APPROVED: ['SCHEDULED'], SCHEDULED: ['ASSIGNED'] } : user.role === 'WORKER' ? { ASSIGNED: ['ON_THE_WAY'], ON_THE_WAY: ['ARRIVED'], ARRIVED: ['COLLECTED', 'FAILED'] } : user.role === 'CITIZEN' ? { PENDING: ['CANCELLED'], APPROVED: ['CANCELLED'] } : {}; if (!allowed[x.status]?.includes(next))
    throw Error('Invalid transition'); if (user.role === 'WORKER' && !onShift(db,user))
    throw Error('Start shift first'); if (next === 'ASSIGNED' && !db.workers.some(w => w.email === extra.worker && sameWard(w,x) && w.status === 'Active'))
    throw Error('Select an active worker in the same ward'); if (next === 'COLLECTED' && (!(Number(extra.kg) > 0) || !extra.proof))
    throw Error('Weight and evidence required'); Object.assign(x, extra, { status: next }); if (next === 'COLLECTED' && extra.segregated) {
    earn(db,x.owner,id,rewardPoints(db,x));
    db.points += rewardPoints(db,x);
    db.ledger.push({ title: id, amount: rewardPoints(db,x) });
} db.notifications.unshift({ id: crypto.randomUUID(), text: id + ' · ' + next, read: false, owner: x.owner }); return x; }
