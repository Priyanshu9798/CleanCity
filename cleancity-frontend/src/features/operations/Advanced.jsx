import {municipalRows,cityId} from './municipality.mjs';
import React, { useState } from 'react';
import { slaState, proposeReassignment } from './policies.mjs';
/** Advanced municipal tools share the existing mock transaction boundary via mutate.
 * Scope is applied before rendering; this is a UI safeguard, not server authorization.
 */
export default function Advanced({ page, user, data, mutate }) {
    const [message, setMessage] = useState(''), [worker, setWorker] = useState(''), [plan, setPlan] = useState(null);
    const scope = rows => municipalRows(rows,user);
    const run = fn => { try {
        mutate(d => { fn(d); d.logs.unshift({ action: page, actor: user.email, time: new Date().toISOString() }); });
        setMessage('Changes saved locally.');
    }
    catch (e) {
        setMessage(e.message);
    } };
    return <section className="panel"><h1>{page}</h1><p role="status">{message}</p>{page === 'SLA monitoring' ? <div className="table">{scope(data.complaints).map(c => { const s = slaState(c); return <article key={c.id}><div><b>{c.id} · {c.category}</b><p>{s.label} · {s.hours}h target {s.remaining !== undefined && `· ${Math.round(s.remaining)}h remaining`}</p></div>{c.status !== 'RESOLVED' && <button onClick={() => run(d => { const x = d.complaints.find(r => r.id === c.id); x.escalated = true; d.notifications.unshift({ id: crypto.randomUUID(), owner: x.owner, text: x.id + ' escalated for review', read: false }); })}>Escalate</button>}</article>; })}{!data.complaints.length && <p>No complaints to monitor.</p>}</div> : page === 'Worker reassignment' ? <><label>Unavailable worker<select value={worker} onChange={e => { setWorker(e.target.value); setPlan(null); }}><option value="">Select worker</option>{scope(data.workers).filter(w => w.status === 'Active').map(w => <option key={w.id} value={w.email}>{w.name}</option>)}</select></label><button disabled={!worker} onClick={() => setPlan(proposeReassignment(data, worker))}>Preview reassignment</button>{plan && <><p>In-progress tasks require manual intervention.</p>{plan.map(p => <p key={p.id}>{p.id} → {p.worker || 'Unassigned'}</p>)}<button onClick={() => { run(d => { const fresh = proposeReassignment(d, worker); if (JSON.stringify(fresh) !== JSON.stringify(plan))
        throw Error('Assignments changed; preview again'); d.workers.find(w => w.email === worker).status = 'Absent'; fresh.forEach(p => Object.assign(d.requests.find(r => r.id === p.id), { worker: p.worker || '', status: p.worker ? 'ASSIGNED' : 'SCHEDULED' })); }); setPlan(null); }}>Confirm absence and reassignment</button></>}</> : <><form onSubmit={e => { e.preventDefault(); const f = Object.fromEntries(new FormData(e.currentTarget)); run(d => { d.holidays ??= []; if (d.holidays.some(h => cityId(h)===cityId(user)&&h.date === f.date))
        throw Error('Holiday already exists'); d.holidays.push({...f,municipalityId:cityId(user)}); }); }}><label>Holiday name<input name="name" required/></label><label>Date<input name="date" type="date" required/></label><button>Add holiday</button></form>{municipalRows(data.holidays || [],user,false).map(h => <article key={h.date}>{h.date} · {h.name}<button onClick={() => run(d => { d.holidays = d.holidays.filter(x => x.date !== h.date || cityId(x)!==cityId(user)); })}>Remove</button></article>)}</>}</section>;
}
