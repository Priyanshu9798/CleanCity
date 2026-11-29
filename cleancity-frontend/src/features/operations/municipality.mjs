// Legacy demo records belong to Bhopal. Ward identifiers are local to a city.
export const cityId = x => String(x?.municipalityId ?? 1);
export const wardId = x => String(x?.ward ?? 48);
export const sameCity = (a,b) => cityId(a) === cityId(b);
export const sameWard = (a,b) => sameCity(a,b) && wardId(a) === wardId(b);
export function municipalRows(rows,user,wardScoped=true){
 if(user.role==='SUPER_ADMIN') return rows;
 return rows.filter(x=>sameCity(x,user)&&(!wardScoped||user.role!=='WARD_OFFICER'||sameWard(x,user)));
}
export const scopeFields = user => ({municipalityId:cityId(user),ward:Number(wardId(user))});
// Fixed sample cities; second city intentionally reuses ward 48 to test isolation.
export const demoCities=[{id:1,name:'Bhopal',status:'Active'},{id:2,name:'Indore',status:'Active'}];

// Shift state belongs to a worker account within a municipality, never the entire demo.
export const shiftKey = user => JSON.stringify([cityId(user),user.email]);
export const onShift = (db,user) => db.shifts?.[shiftKey(user)] === true;
export function toggleShift(db,user){
 if(user.role !== 'WORKER' || !user.email) throw Error('Worker account required');
 db.shifts ??= {}; db.shifts[shiftKey(user)] = !onShift(db,user);
}
