import {sameCity,sameWard,cityId,wardId} from './municipality.mjs';
/** Pure domain rules: shared by UI and automated tests. The server must independently enforce these rules. */
export function validateBooking(db, input, now = new Date()) {
    // Compare local calendar dates, not UTC timestamps, to avoid midnight timezone errors.
    const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
    if (!/^\d{4}-\d{2}-\d{2}$/.test(input.date) || input.date < today)
        throw Error('Choose a valid future collection date');
    const parsed = new Date(input.date + 'T00:00:00Z');
    if (!Number.isFinite(+parsed) || parsed.toISOString().slice(0, 10) !== input.date)
        throw Error('Invalid calendar date');
    if (!['Morning', 'Afternoon', 'Evening'].includes(input.slot))
        throw Error('Invalid collection slot');
    if (db.wardSchedules?.[`${cityId(input)}:${wardId(input)}`] && !db.wardSchedules[`${cityId(input)}:${wardId(input)}`].includes(input.slot)) throw Error('Slot disabled for this ward');
    if (!input.address || !input.owner)
        throw Error('Address and account required');
    const active = db.requests.filter(r => !['COLLECTED', 'CANCELLED', 'FAILED'].includes(r.status));
    if (active.some(r => r.owner === input.owner && r.address === input.address && r.date === input.date))
        throw Error('Duplicate active pickup');
    if ((db.holidays || []).some(h => sameCity(h,input) && h.date === input.date))
        throw Error('Collection unavailable on this holiday');
    const capacity = db.workers.filter(w => sameWard(w,input) && w.status === 'Active').length * db.rules.capacity;
    if (active.filter(r => sameWard(r,input) && r.date === input.date && r.slot === input.slot).length >= capacity)
        throw Error('Collection slot is full');
}
/** Calculate an SLA from the recorded creation time; legacy records without timestamps are unknown. */
export function slaState(complaint, now = Date.now()) {
    const hours = { Critical: 12, High: 24, Medium: 48, Low: 72 }[complaint.severity] || 72;
    if (complaint.status === 'RESOLVED')
        return { label: 'Resolved', hours };
    const created = Date.parse(complaint.createdAt);
    if (!Number.isFinite(created))
        return { label: 'Unknown', hours };
    const remaining = hours - (now - created) / 3600000;
    return { label: remaining <= 0 ? 'Overdue' : remaining <= hours * .2 ? 'At risk' : 'On track', hours, remaining };
}
/** Preview a same-ward reassignment without changing the database. Never silently drop a task. */
export function proposeReassignment(db, email) {
    const affected = db.requests.filter(r => r.worker === email && r.status === 'ASSIGNED');
    const load = new Map();
    for (const r of db.requests.filter(r => ['ASSIGNED', 'ON_THE_WAY', 'ARRIVED'].includes(r.status))) {
        const k = JSON.stringify([r.worker, r.date, r.slot]);
        load.set(k, (load.get(k) || 0) + 1);
    }
    return affected.map(r => { const key = w => JSON.stringify([w.email, r.date, r.slot]); const candidates = db.workers.filter(w => w.email !== email && sameWard(w,r) && w.status === 'Active' && (load.get(key(w)) || 0) < db.rules.capacity).sort((a, b) => (load.get(key(a)) || 0) - (load.get(key(b)) || 0)); const w = candidates[0]; if (w)
        load.set(key(w), (load.get(key(w)) || 0) + 1); return { id: r.id, worker: w?.email || null }; });
}
