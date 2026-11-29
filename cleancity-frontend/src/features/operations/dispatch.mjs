import {sameWard,municipalRows} from './municipality.mjs';
import {transition,adminRoles,visible} from './model.mjs';
// Preview and commit use the same capacity-aware algorithm. No cross-ward dispatch.
export function dispatch(db,user,commit=false){
 if(!adminRoles.includes(user.role)) throw Error('Admin required');
 const load=new Map(), key=(w,r)=>JSON.stringify([w,String(r.municipalityId??1),r.date,r.slot]);
 for(const r of db.requests.filter(r=>['ASSIGNED','ON_THE_WAY','ARRIVED'].includes(r.status))){const k=key(r.worker,r);load.set(k,(load.get(k)||0)+1);}
 return visible(db.requests,user).filter(r=>r.status==='SCHEDULED').map(r=>{
 const candidates=db.workers.filter(w=>sameWard(w,r)&&w.status==='Active'&&w.email&&!db.leaves?.some(l=>l.worker===w.email&&sameWard(l,r)&&l.status==='Approved'&&l.from<=r.date&&l.to>=r.date)).sort((a,b)=>(load.get(key(a.email,r))||0)-(load.get(key(b.email,r))||0)||a.email.localeCompare(b.email));
 const w=candidates.find(w=>(load.get(key(w.email,r))||0)<db.rules.capacity);
 if(w){const k=key(w.email,r);load.set(k,(load.get(k)||0)+1);if(commit)transition(db,r.id,user,'ASSIGNED',{worker:w.email});}
 return {id:r.id,worker:w?.email??null};});
}
export function maintenance(db,user,id,reason){
 if(!adminRoles.includes(user.role))throw Error('Admin required');
 const v=municipalRows(db.vehicles,user).find(v=>v.id===id);if(!v)throw Error('Vehicle not accessible');
 if(v.status==='Maintenance'){v.status='Active';return;}
 if(!reason?.trim())throw Error('Maintenance reason required');v.status='Maintenance';v.maintenanceReason=reason.trim();v.maintenanceAt=new Date().toISOString();
}
export function performance(db,user){return visible(db.requests,user).filter(r=>r.worker===user.email).reduce((a,r)=>{if(r.status==='COLLECTED'){a.completed++;a.kg+=Number(r.kg)||0;}if(r.status==='FAILED')a.failed++;return a;},{completed:0,failed:0,kg:0});}
