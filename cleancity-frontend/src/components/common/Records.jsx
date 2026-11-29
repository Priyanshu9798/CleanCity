import {EvidenceGallery} from '../media/Evidence';
import React,{useState} from 'react';
// Shared client-side search, status filter and pagination. Input rows must already be role-scoped.
export function RecordList({items,render}){
 const [query,Q]=useState(''),[status,S]=useState('All'),[page,P]=useState(0);
 const statuses=[...new Set(items.map(x=>x.status).filter(Boolean))];
 const filtered=items.filter(x=>(status==='All'||x.status===status)&&[x.id,x.name,x.email,x.category,x.address,x.location,x.status].some(v=>String(v??'').toLowerCase().includes(query.toLowerCase())));
 const size=6,last=Math.max(0,Math.ceil(filtered.length/size)-1),current=Math.min(page,last);
 return <div className="records"><div className="record-toolbar"><label>Search records<input value={query} onChange={e=>{Q(e.target.value);P(0)}} placeholder="Search by ID, name or category"/></label><label>Status<select value={status} onChange={e=>{S(e.target.value);P(0)}}>{['All',...statuses].map(s=><option key={s}>{s}</option>)}</select></label></div><div className="table">{filtered.length?filtered.slice(current*size,(current+1)*size).map(render):<p className="empty">No matching records.</p>}</div><div className="record-pagination"><small>{filtered.length} records · Page {current+1} of {last+1}</small><button className="secondary" disabled={!current} onClick={()=>P(current-1)}>Previous</button><button className="secondary" disabled={current===last} onClick={()=>P(current+1)}>Next</button></div></div>
}
// A status-derived progress view, not a fabricated timestamped event history.
export function Timeline({status,complaint=false}){
 const stages=complaint?['OPEN','ASSIGNED','IN_PROGRESS','RESOLVED']:['PENDING','APPROVED','SCHEDULED','ASSIGNED','ON_THE_WAY','ARRIVED','COLLECTED'];
 const index=stages.indexOf(status);
 return <section className="detail-card"><h2>Progress</h2>{index<0&&<p className="badge">{status}</p>}<ol className="timeline">{stages.map((s,i)=><li key={s} className={i===index?'now':i<index?'done':''}><span>{i<index?'✓':i+1}</span>{s.replaceAll('_',' ')}</li>)}</ol><small>Current status overview · not an event history</small></section>
}
export function RecordDetails({record,complaint=false}){
 if(!record)return <p className="empty">Record unavailable. Return to the list and select a record.</p>;
 return <div className="detail-grid"><section className="detail-card"><small>RECORD SUMMARY</small><h2>{record.id}</h2><span className="badge">{record.status}</span><dl>{['category','address','location','date','slot','severity','description','notes','worker','ward','kg','reason'].filter(k=>record[k]!=null&&record[k]!=='').map(k=><React.Fragment key={k}><dt>{k}</dt><dd>{String(record[k])}</dd></React.Fragment>)}</dl></section><Timeline status={record.status} complaint={complaint}/><section className="detail-card"><h2>Recorded activity</h2>{record.history?.length ? <ol className="timeline">{record.history.map((e,i)=><li key={i}><div><b>{e.from ? e.from+' → '+e.to : e.to}</b><p>{new Date(e.at).toLocaleString()} · {e.actor}</p>{e.previousWorker!==e.worker&&<small>Assignment: {e.worker||'Unassigned'}</small>}</div></li>)}</ol>:<p>No recorded events yet. Earlier history is unavailable.</p>}</section>{(record.beforeIds?.length||record.afterIds?.length)?<section className="detail-card"><h2>Before collection</h2><EvidenceGallery ids={record.beforeIds}/><h2>After collection</h2><EvidenceGallery ids={record.afterIds}/></section>:null}</div>
}
