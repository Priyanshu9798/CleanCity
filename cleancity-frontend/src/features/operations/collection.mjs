import {sameWard,municipalRows,cityId,wardId,onShift} from './municipality.mjs';
import {adminRoles} from './model.mjs';
export const scheduleKey = x => `${cityId(x)}:${wardId(x)}`;
export const slots = ['Morning','Afternoon','Evening'];
export const wardSlots = (db,x) => db.wardSchedules?.[scheduleKey(x)] ?? slots;
// Schedule changes apply to new bookings, not existing commitments.
export function configureSlots(db,user,ward,enabled){
 if(!adminRoles.includes(user.role)) throw Error('Admin required');
 const target={municipalityId:cityId(user),ward};
 if(user.role==='WARD_OFFICER'&&!sameWard(user,target))throw Error('Ward not accessible');
 if(!enabled.length||enabled.some(s=>!slots.includes(s)))throw Error('Select valid slots');
 db.wardSchedules??={};db.wardSchedules[scheduleKey(target)]=[...new Set(enabled)];
}
// A vehicle can be allocated to only one active worker at a time.
export function allocateVehicle(db,user,id,email){
 if(!adminRoles.includes(user.role))throw Error('Admin required');
 const v=municipalRows(db.vehicles,user).find(x=>String(x.id)===String(id));
 if(!v||v.status!=='Active')throw Error('Active vehicle required');
 const w=db.workers.find(x=>x.email===email&&sameWard(x,v)&&x.status==='Active');
 if(!w)throw Error('Active same-ward worker required');
 if(db.vehicles.some(x=>x!==v&&sameWard(x,v)&&x.worker===email))throw Error('Worker already has a vehicle');
 if(v.worker&&v.worker!==email&&onShift(db,{...v,email:v.worker}))throw Error('Vehicle in use');
 v.worker=email;
}
export const workerVehicle=(db,user)=>db.vehicles.find(v=>sameWard(v,user)&&v.worker===user.email);
