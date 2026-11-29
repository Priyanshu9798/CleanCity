// Legacy addresses belong to the original seeded citizen, never to every account.
export const ownerOf = a => a.owner || 'citizen@cleancity.demo';
export const addressesFor = (db,email) => db.addresses.filter(a=>ownerOf(a)===email);
export function saveAddress(db,email,input,id=crypto.randomUUID()) {
 const label=String(input.label||'').trim(), address=String(input.address||'').trim();
 if(!email||!label||!address) throw Error('Address label and full address are required');
 if(addressesFor(db,email).some(a=>a.label.toLowerCase()===label.toLowerCase())) throw Error('Address label already exists');
 db.addresses.push({id,owner:email,label,address});
}
export function removeAddress(db,email,id){db.addresses=db.addresses.filter(a=>!(a.id===id&&ownerOf(a)===email));}
export function saveProfile(db,email,input){const name=String(input.name||'').trim(),phone=String(input.phone||'').trim();if(!name|| (phone&&!/^\d{10}$/.test(phone)))throw Error('Enter a name and valid 10-digit phone');db.profiles={...db.profiles,[email]:{name,phone}};}

/** Edit only an owned address; preserve its stable identifier. */
export function editAddress(db,email,id,input){
 const a=addressesFor(db,email).find(a=>a.id===id);if(!a)throw Error('Address not found');
 const label=String(input.label||'').trim(),address=String(input.address||'').trim();
 if(!label||!address)throw Error('Both fields are required');
 if(addressesFor(db,email).some(x=>x.id!==id&&x.label.toLowerCase()===label.toLowerCase()))throw Error('Address label already exists');
 Object.assign(a,{label,address});
}
