import {accounts,provisionAdmin} from '../../api/demoAccounts.mjs';
import {addWard,assignCenter,moderateReview,setFlag} from './platform.mjs';
import {operatorCenter,centerAction,centerRows,onboardCity,auditRows} from './platform.mjs';
import {TaskDetail} from './Collection.jsx';
import {configureSlots,allocateVehicle,workerVehicle,wardSlots,slots} from './collection.mjs';
import {dispatch,maintenance,performance} from './dispatch.mjs';
import {municipalRows,sameWard,scopeFields,cityId,onShift,toggleShift} from './municipality.mjs';
import {RecordList,RecordDetails} from '../../components/common/Records';
import {EvidencePicker,EvidenceGallery} from '../../components/media/Evidence';
import {saveImages,removeImage} from '../../components/media/storage.mjs';
import Rewards from '../rewards/Rewards';
import Approvals from './Approvals';
/**
 * Role-specific operational screens. Mutations pass through run() for error handling and audit history; domain transitions are delegated to model.mjs.
 */
import Advanced from './Advanced';
import React, { useState } from 'react';
import { visible, transition, adminRoles } from './model.mjs';
import { Charts } from '../enhancements/Tools';
import MapView from '../../components/map/MapView';
import FleetMap from '../../components/map/FleetMap';
import DeviceTracking from '../../components/map/DeviceTracking';
export const menus = { WORKER: ['Assigned tasks', 'My application', 'Daily route', 'Shift & vehicle', 'Worker complaints', 'Leave requests', 'Collection history', 'Worker performance'], CITY_ADMIN: ['Registration approvals', 'Pickup management', 'Assignments', 'Workers', 'Administrators', 'Slot capacity', 'Complaint management', 'Vehicles', 'Leave approvals', 'Operations map', 'Wards', 'Citizens', 'Recycling management', 'Reward rules', 'Announcements', 'Audit logs', 'Municipal settings', 'SLA monitoring', 'Worker reassignment', 'Holidays'], CENTER_OPERATOR: ['My center', 'Accepted materials', 'Materials log', 'Reviews'], SUPER_ADMIN: ['Municipalities', 'Administrators', 'Global settings', 'System health', 'Audit logs'] };
menus.WARD_OFFICER = menus.CITY_ADMIN.filter(x => !['Wards', 'Municipal settings', 'Reward rules', 'Citizens', 'Holidays'].includes(x));
export default function Workspace({ page, user, data, mutate, go }) {
    const [error, E] = useState('');
    const [selected, S] = useState('');
    const admin = adminRoles.includes(user.role), worker = user.role === 'WORKER';
    const scope = rows => visible(rows, user);
    const rows = scope(data.requests);
    const run = fn => { try {
        mutate(d => { fn(d); d.logs.unshift({ action: page, actor: user.email, ...scopeFields(user), time: new Date().toISOString() }); });
        E('');
    }
    catch (e) {
        E(e.message);
    } };
    const button = (t, fn) => <button type="button" onClick={() => run(fn)}>{t}</button>;
    const form = (fields, fn) => <form onSubmit={async e => { e.preventDefault(); const fd=new FormData(e.currentTarget);const f=Object.fromEntries(fd);let ids=[];try{if(fields.some(([n,t])=>t==='file')){for(const [name,type] of fields){if(type!=='file')continue;const saved=await saveImages(fd.getAll(name));ids.push(...saved);f[name+'Ids']=saved;}}mutate(d=>{fn(d,f);d.logs.unshift({action:page,actor:user.email,...scopeFields(user),time:new Date().toISOString()});});E('');}catch(err){await Promise.allSettled(ids.map(removeImage));E(err.message);}}}>{fields.map(([n, t, opts]) => t==='file'?<EvidencePicker key={n} name={n} label={n==='before'?'Before collection':n==='after'?'After collection':'Resolution evidence'}/>:<label key={n}>{n}{opts ? <select name={n} required>{opts.map(o => <option key={o}>{o}</option>)}</select> : <input name={n} type={t || 'text'} required min={t === 'number' ? '0.1' : undefined} step={t === 'number' ? 'any' : undefined}/>}</label>)}<button>Save</button></form>;
    const list = (items, actions) => <RecordList items={items} render={(x, i) => <article key={x.id || x.email || i}><div><b>{x.name || x.id || x.material || x.title}</b><p>{x.category || x.status || x.comment || x.address || x.text || ''} {x.ward ? '· Ward ' + x.ward : ''} {x.kg ? x.kg + ' kg' : ''}</p></div><EvidenceGallery ids={x.evidenceIds}/><EvidenceGallery ids={x.proofIds}/>{actions?.(x, i)}<button className="secondary" onClick={()=>S(selected===x.id?'':x.id)} disabled={!x.id}>Details</button>{selected&&selected===x.id&&<RecordDetails record={x} complaint={page.includes('complaint')||page.includes('Complaint')}/>}</article>}/>;
    if(page==='Reward rules' && user.role==='CITY_ADMIN') return <Rewards data={data} user={user} mutate={fn=>mutate(d=>{fn(d);d.logs.unshift({action:page,actor:user.email,...scopeFields(user),time:new Date().toISOString()})})} admin/>;
    if(page==='Registration approvals') return <Approvals user={user} mutate={mutate}/>;
    if(worker && page==='Assigned tasks' && selected) return <TaskDetail key={selected} id={selected} data={data} user={user} mutate={mutate} close={()=>S('')}/>;
    let body;
    if (page === 'Dashboard')
        body = <><div className="stats">{[[rows.length, 'Pickups'], [rows.filter(x => x.status === 'COLLECTED').length, 'Completed'], [scope(data.complaints).length, 'Complaints']].map(([v, l]) => <section key={l}><h2>{v}</h2>{l}</section>)}</div><div className="actions">{menus[user.role].slice(0, 4).map(p => <button key={p} onClick={() => go(p)}>{p}</button>)}</div><Charts records={rows}/></>;
    else if (['Assigned tasks', 'Pickup management', 'Collection history', 'Assignments'].includes(page))
        body = <>{page==='Assignments'&&admin&&<section><h2>Automatic assignment</h2><p>Preview: {dispatch(data,user).map(r=>r.id+' → '+(r.worker||'Unassigned')).join(' · ')||'No scheduled requests'}</p>{button('Apply automatic assignment',d=>dispatch(d,user,true))}</section>}<div className="table">{list(rows.filter(x => page !== 'Collection history' || ['COLLECTED', 'FAILED'].includes(x.status)), x => <div><span className="badge">{x.status}</span>{worker&&page==='Assigned tasks'&&<button onClick={()=>S(x.id)}>Open task wizard</button>}{admin && ['PENDING', 'APPROVED'].includes(x.status) && button(x.status === 'PENDING' ? 'Approve' : 'Schedule', d => transition(d, x.id, user, x.status === 'PENDING' ? 'APPROVED' : 'SCHEDULED'))}{admin && x.status === 'SCHEDULED' && form([['worker', 'text', data.workers.filter(w => sameWard(w,x) && w.status === 'Active').map(w => w.email)]], (d, f) => transition(d, x.id, user, 'ASSIGNED', f))}{worker && ['ASSIGNED', 'ON_THE_WAY'].includes(x.status) && button(x.status === 'ASSIGNED' ? 'Start collection' : 'Mark arrived', d => transition(d, x.id, user, x.status === 'ASSIGNED' ? 'ON_THE_WAY' : 'ARRIVED'))}{worker && x.status === 'ARRIVED' && <>{form([['kg', 'number'], ['before', 'file'], ['after', 'file'], ['segregation', 'text', ['Correct', 'Mixed']]], (d, f) => transition(d, x.id, user, 'COLLECTED', { kg: +f.kg, proof: f.after.name, beforeIds:f.beforeIds, afterIds:f.afterIds, segregated: f.segregation === 'Correct' }))}{form([['reason']], (d, f) => transition(d, x.id, user, 'FAILED', f))}</>}</div>)}</div></>;
    else if(page==='Worker performance'){const p=performance(data,user);body=<div className="stats">{Object.entries(p).map(([k,v])=><section key={k}><h2>{v}</h2>{k}</section>)}</div>;}
    else if (page === 'Daily route')
        body = cityId(user)==='1'?<FleetMap user={user} worker/>:<p>Indore route fixtures not configured.</p>;
    else if (page === 'Operations map')
        body = cityId(user)==='1'?<FleetMap user={user} records={scope(data.complaints)}/>:<p>Indore fleet coordinates not configured.</p>;
    else if (page === 'Shift & vehicle')
        body = <><p>{onShift(data,user) ? 'On duty' : 'Off duty'} · {workerVehicle(data,user)?.name||'No allocated vehicle'}</p>{button(onShift(data,user) ? 'End shift' : 'Start shift', d => {if(!onShift(d,user)&&workerVehicle(d,user)?.status!=='Active')throw Error('Active allocated vehicle required');toggleShift(d,user);})}<DeviceTracking enabled={onShift(data,user)}/></>;
    else if (['Worker complaints', 'Complaint management'].includes(page))
        body = <div className="table">{list(scope(data.complaints), x => <>{admin && x.status === 'OPEN' && form([['worker', 'text', data.workers.filter(w => sameWard(w,x) && w.status === 'Active').map(w => w.email)]], (d, f) => { if (!f.worker)
            throw Error('No worker'); Object.assign(d.complaints.find(c => c.id === x.id), { worker: f.worker, status: 'ASSIGNED' }); })}{worker && x.status === 'ASSIGNED' && button('Start resolution', d => d.complaints.find(c => c.id === x.id).status = 'IN_PROGRESS')}{worker && x.status === 'IN_PROGRESS' && form([['proof', 'file']], (d, f) => { if (!f.proof.name)
            throw Error('Evidence required'); Object.assign(d.complaints.find(c => c.id === x.id), { status: 'RESOLVED', proof: f.proof.name, proofIds:f.proofIds }); })}</>)}</div>;
    else if (['Leave requests', 'Leave approvals'].includes(page))
        body = <>{worker && form([['from', 'date'], ['to', 'date'], ['reason']], (d, f) => { if (f.to < f.from)
            throw Error('Invalid dates'); d.leaves.push({ ...f, id: crypto.randomUUID(), worker: user.email, ...scopeFields(user), status: 'Pending' }); })}<div className="table">{list(scope(data.leaves), x => admin && x.status === 'Pending' && <>{button('Approve', d => d.leaves.find(l => l.id === x.id).status = 'Approved')}{button('Reject', d => d.leaves.find(l => l.id === x.id).status = 'Rejected')}</>)}</div></>;
    else if (page === 'Slot capacity')
        body = <>{[48,52].filter(w=>user.role!=='WARD_OFFICER'||String(w)===String(user.ward??48)).map(w=><section key={w}><h3>Ward {w}</h3><p>{wardSlots(data,{...user,ward:w}).join(' · ')}</p>{form([['enabled','text',['Morning','Afternoon','Evening','Morning,Afternoon','Morning,Evening','Afternoon,Evening','Morning,Afternoon,Evening']]],(d,f)=>configureSlots(d,user,w,f.enabled.split(',')))}</section>)}</>;
    else if(page==='Vehicles'&&admin) body=<>{form([['name'],['ward','text',user.role==='WARD_OFFICER'?[String(user.ward??48)]:['48','52']]],(d,f)=>d.vehicles.push({...scopeFields(user),id:crypto.randomUUID(),name:f.name,ward:+f.ward,status:'Active'}))}{list(municipalRows(data.vehicles,user),v=><><p>{v.worker||'Unallocated'}</p>{v.status==='Active'&&form([['worker','text',data.workers.filter(w=>sameWard(w,v)&&w.status==='Active').map(w=>w.email)]],(d,f)=>allocateVehicle(d,user,v.id,f.worker))}{v.status==='Maintenance'?button('Return to service',d=>maintenance(d,user,v.id)):form([['reason']],(d,f)=>maintenance(d,user,v.id,f.reason))}</>)}</>;
    else if (page === 'My center') {
        const c=operatorCenter(data,user);body=c?<><h2>{c.name}</h2><p>{c.address} · {c.hours}</p>{form([['name'],['address'],['hours']],(d,f)=>centerAction(d,user,'profile',f))}</>:<p>No center assigned. Contact municipal administration.</p>;
    } else if (page === 'Accepted materials')
        body=<>{form([['name'],['rate','number']],(d,f)=>centerAction(d,user,'material',f))}{list(centerRows(data,user,'materials'),x=><b>₹{x.rate}/kg</b>)}</>;
    else if (page === 'Materials log')
        body=<>{form([['material','text',centerRows(data,user,'materials').map(m=>m.name)],['kg','number']],(d,f)=>centerAction(d,user,'receipt',f))}{list(centerRows(data,user,'receipts'))}</>;
    else if (page === 'Reviews')
        body=list(centerRows(data,user,'reviews'),x=><><p>{x.stars}/5 · {x.reply||'No reply'}</p>{form([['reply']],(d,f)=>centerAction(d,user,'reply',{...f,id:x.id}))}{button('Report review',d=>centerAction(d,user,'report',{id:x.id}))}</>);
    else if(page==='Municipalities') body=<>{form([['name']],(d,f)=>onboardCity(d,user,f.name))}{list(data.cities)}<h2>Add municipality ward</h2>{form([['city','text',data.cities.map(c=>String(c.id))],['number','number'],['name']],(d,f)=>addWard(d,user,f.city,f.number,f.name))}</>;
    else if(page==='Administrators') body=<>{form([['name'],['email','email'],['password','password'],['role','text',['CITY_ADMIN','WARD_OFFICER']],['municipalityId','text',data.cities.map(c=>String(c.id))],['ward','number']],(d,f)=>provisionAdmin(d,user,f))}{list(accounts().filter(a=>['CITY_ADMIN','WARD_OFFICER'].includes(a.role)).map(({password,...a})=>({...a,id:a.email})))}</>;
    else if(page==='Wards') body=<>{form([['number','number'],['name']],(d,f)=>addWard(d,user,cityId(user),f.number,f.name))}{list(municipalRows(data.wards,user))}</>;
    else if(page==='Recycling management'&&user.role==='CITY_ADMIN') body=<>{form([['name']],(d,f)=>d.centers.push({id:crypto.randomUUID(),...scopeFields(user),name:f.name,status:'Active'}))}{list(municipalRows(data.centers,user),c=><><p>{c.operator||'Unassigned'}</p>{form([['operator','text',accounts().filter(a=>a.role==='CENTER_OPERATOR'&&a.status==='ACTIVE'&&cityId(a)===cityId(user)).map(a=>a.email)]],(d,f)=>assignCenter(d,user,c.id,accounts().find(a=>a.email===f.operator)||{}))}</>)}<h2>Review moderation</h2>{list(municipalRows(data.reviews,user),r=>button(r.hidden?'Restore review':'Hide review',d=>moderateReview(d,user,r.id,!r.hidden)))}</>;
    else if(page==='Global settings') body=<><p>Stored configuration preview; flags are not enforced by runtime.</p>{['rewards','registration','tracking'].map(k=><section key={k}>{k}: {data.featureFlags?.[k]===false?'Disabled':'Enabled'} {button('Toggle',d=>setFlag(d,user,k,d.featureFlags?.[k]===false))}</section>)}</>;
    else if (['Reward rules', 'Municipal settings'].includes(page))
        body = <><p>Current reward: {data.rules.points} · capacity: {data.rules.capacity}</p>{form([['points', 'number'], ['capacity', 'number']], (d, f) => d.rules = { points: +f.points, capacity: +f.capacity })}</>;
    else if (page === 'System health')
        body = <p>This system-health screen is a local demo. The API status indicator checks the Spring Boot health endpoint.</p>;
    else if (page === 'Audit logs')
        body = <div className="table">{auditRows(data,user).map((l, i) => <article key={i}>{l.action} · {l.actor} · {l.time}</article>)}</div>;
    else {
        const key = { 'Workers': 'workers', 'Vehicles': 'vehicles', 'Wards': 'wards', 'Citizens': 'citizens', 'Recycling management': 'centers', 'Announcements': 'announcements', 'Municipalities': 'cities', 'Administrators': 'admins' }[page];
        if (key)
            body = <>{form([['name'], ...(['workers', 'vehicles'].includes(key) ? [['ward', 'text', user.role === 'WARD_OFFICER' ? ['48'] : ['48', '52']]] : []), ...(['workers', 'admins'].includes(key) ? [['email', 'email']] : [])], (d, f) => d[key].push({ ...scopeFields(user), ...f, ward: f.ward ? +f.ward : user.ward??48, status: 'Active', id: crypto.randomUUID() }))}<div className="table">{list(municipalRows(data[key],user), x => key==='vehicles' ? (x.status==='Maintenance'?button('Return to service',d=>maintenance(d,user,x.id)):form([['reason']],(d,f)=>maintenance(d,user,x.id,f.reason))) : button(x.status === 'Active' ? 'Deactivate' : 'Activate', d => { const r = d[key].find(r => r.id === x.id); r.status = r.status === 'Active' ? 'Inactive' : 'Active'; }))}</div></>;
    }
    if (['SLA monitoring', 'Worker reassignment', 'Holidays'].includes(page))
        return <Advanced page={page} user={user} data={data} mutate={mutate}/>;
    return <section className="panel"><h1>{page}</h1><p role="note">Demo mode: this workflow uses local browser data and is not connected to the backend.</p>{error && <p role="alert" className="error">{error}</p>}{body || <p>No records available.</p>}</section>;
}
