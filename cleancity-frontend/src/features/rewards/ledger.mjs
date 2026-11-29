/** Demo ledger: credits are consumed oldest-first; expiry never removes already spent points. */
export const demo='citizen@cleancity.demo';
const day=86400000;
export function initRewards(d,now=Date.now()) {
 if(d.rewardLedger) return;
 d.rewardLedger=[{id:'opening',owner:demo,amount:Math.max(0,d.points||0),kind:'Opening balance',at:now,expires:now+365*day}];
 d.vouchers=[{id:'eco1',title:'Eco store discount',partner:'Demo partner',cost:100,stock:20,active:true},{id:'eco2',title:'Reusable bag',partner:'Demo partner',cost:200,stock:10,active:true}]; d.redemptions=[];d.flags=[];
}
/** Reconstruct remaining credit lots from immutable ledger entries. */
export function lots(d,owner,now=Date.now()) {const out=[];for(const x of (d.rewardLedger||[]).filter(x=>x.owner===owner&&x.at<=now)){if(x.amount>0)out.push({...x,left:x.amount});else {let n=-x.amount;for(const l of out){if(l.expires<=x.at || (x.target&&x.target!==l.id))continue;const used=Math.min(n,l.left);l.left-=used;n-=used;}}}return out.filter(l=>l.expires>now&&l.left>0);}
export const balance=(d,owner,now)=>lots(d,owner,now).reduce((s,l)=>s+l.left,0);
export const tier=n=>n>=1000?'Gold':n>=200?'Silver':'Bronze';
export function earn(d,owner,ref,amount,now=Date.now()){initRewards(d,now);if(!owner||!Number.isSafeInteger(amount)||amount<=0)return;if(d.rewardLedger.some(x=>x.id===ref))return;const prior=d.rewardLedger.filter(x=>x.owner===owner&&x.kind==='Collection'&&new Date(x.at).toISOString().slice(0,10)===new Date(now).toISOString().slice(0,10));if(prior.length){d.flags.push({id:crypto.randomUUID(),owner,ref:prior[0].id,reason:'Repeated collection reward attempt: '+ref,status:'Pending'});return;}d.rewardLedger.push({id:ref,owner,amount,kind:'Collection',at:now,expires:now+365*day});}
export function redeem(d,owner,id,now=Date.now()){initRewards(d,now);const v=d.vouchers.find(x=>x.id===id);if(!v?.active||v.stock<1||!Number.isSafeInteger(v.cost)||v.cost<1)throw Error('Voucher unavailable');if(balance(d,owner,now)<v.cost)throw Error('Insufficient points');const code=crypto.randomUUID();v.stock--;d.rewardLedger.push({id:code,owner,amount:-v.cost,kind:'Redemption',at:now});d.redemptions.push({id:code,owner,title:v.title,cost:v.cost,at:now,expires:now+30*day});}
export function review(d,id,reverse,now=Date.now()){const f=d.flags.find(x=>x.id===id&&x.status==='Pending');if(!f)throw Error('Flag already reviewed');if(reverse){const l=lots(d,f.owner,now).find(x=>x.id===f.ref);if(!l)throw Error('No unspent credit to reverse');d.rewardLedger.push({id:crypto.randomUUID(),owner:f.owner,amount:-l.left,target:l.id,kind:'Reversal',at:now});}f.status=reverse?'Reversed':'Dismissed';}
