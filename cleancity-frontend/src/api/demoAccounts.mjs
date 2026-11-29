import {municipalRows} from '../features/operations/municipality.mjs';
// Mock account lifecycle. Browser storage is not a security boundary.
const KEY='cc-demo-accounts-v1';
export const accounts=()=>JSON.parse(localStorage.getItem(KEY)||'[]');
const save=rows=>localStorage.setItem(KEY,JSON.stringify(rows));
export function register({name,email,password,role='CITIZEN',ward=48,municipalityId=1,reference=''}) {
 email=email.trim().toLowerCase();
 if(!['CITIZEN','WORKER','CENTER_OPERATOR'].includes(role))throw Error('Invalid registration role');
 if(email.endsWith('@cleancity.demo')||accounts().some(a=>a.email===email))throw Error('Email already registered');
 if(password.length<8||!name.trim())throw Error('Name and eight-character password required');
 if(role!=='CITIZEN'&&!reference.trim())throw Error('Application details required');
 const rows=accounts();rows.push({name,email,password,role,ward:Number(ward),municipalityId,reference,verified:false,status:'UNVERIFIED'});save(rows);return email;
}
export function verify(email,code){if(code!=='123456')throw Error('Incorrect demo code');const rows=accounts();const a=rows.find(a=>a.email===email);if(!a)throw Error('Account not found');if(a.verified)return;a.verified=true;a.status=a.role==='CITIZEN'?'ACTIVE':'PENDING';save(rows);}
export function reset(email,code,password){if(code!=='123456'||password.length<8)throw Error('Invalid code or password too short');const rows=accounts();const a=rows.find(a=>a.email===email);if(!a)throw Error('Account not found');a.password=password;save(rows);}
export function applications(actor){if(!['CITY_ADMIN','WARD_OFFICER'].includes(actor.role))throw Error('Not authorized');return municipalRows(accounts(),actor).filter(a=>a.role!=='CITIZEN'&&a.verified).map(({password,...a})=>a);}
export function decide(email,actor,status,reason=''){if(!['ACTIVE','REJECTED','NEEDS_INFO'].includes(status))throw Error('Invalid decision');if(!applications(actor).some(a=>a.email===email&&['PENDING','NEEDS_INFO'].includes(a.status)))throw Error('Application unavailable');if(status!=='ACTIVE'&&!reason.trim())throw Error('Reason required');const rows=accounts();Object.assign(rows.find(a=>a.email===email),{status,reason,reviewedBy:actor.email,reviewedAt:new Date().toISOString()});save(rows);}
export function localLogin(email,password){const a=accounts().find(a=>a.email===email.trim().toLowerCase()&&a.password===password);if(!a)return null;if(!a.verified)throw Error('Verify email first');if(a.status&&a.status!=='ACTIVE')throw Error('Application: '+a.status+(a.reason?' — '+a.reason:''));return {name:a.name,email:a.email,role:a.role,ward:a.ward,municipalityId:a.municipalityId??1};}

/** A verified applicant may revise requested information using their demo credentials. */
export function resubmit(email,password,reference){
 const rows=accounts();const a=rows.find(a=>a.email===email.trim().toLowerCase()&&a.password===password);
 if(!a||!a.verified||a.status!=='NEEDS_INFO')throw Error('No eligible application for these credentials');
 if(!reference.trim())throw Error('Updated information is required');
 Object.assign(a,{reference:reference.trim(),status:'PENDING',resubmittedAt:new Date().toISOString()});save(rows);
}

/** Provision a mock administrator using the same login registry as applicants. */
export function provisionAdmin(db,actor,f){if(actor.role!=='SUPER_ADMIN'||!['CITY_ADMIN','WARD_OFFICER'].includes(f.role))throw Error('Not authorized');const email=f.email.trim().toLowerCase();if(!email.includes('@')||email.endsWith('@cleancity.demo')||accounts().some(a=>a.email===email)||f.password.length<8||!f.name.trim())throw Error('Invalid or duplicate credentials');if(!db.cities.some(c=>String(c.id)===String(f.municipalityId))||!db.wards.some(w=>String(w.municipalityId??1)===String(f.municipalityId)&&Number(w.ward??w.id)===Number(f.ward)))throw Error('Select an existing municipality and ward');const rows=accounts();rows.push({name:f.name.trim(),email,password:f.password,role:f.role,municipalityId:f.municipalityId,ward:Number(f.ward),verified:true,status:'ACTIVE'});save(rows);}
