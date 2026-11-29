/** HTTP contract helpers; no requests are sent until an adapter is invoked. */
export function createContracts(client) {
 const id = value => { if(value == null || String(value).trim()==='') throw Error('Missing resource ID'); return encodeURIComponent(String(value)); };
 const get=(path,params)=>client.get(path,{params});
 const post=(path,body)=>client.post(path,body);
 const patch=(path,body)=>client.patch(path,body);
 const put=(path,body)=>client.put(path,body);
 const crud=path=>({list:params=>get(path,params),detail:key=>get(`${path}/${id(key)}`),create:body=>post(path,body),update:(key,body)=>put(`${path}/${id(key)}`,body),remove:key=>client.delete(`${path}/${id(key)}`)});
 const action=(method,path,key,name,body)=>method(`${path}/${id(key)}/${name}`,body);
 return {
 public:{cities:()=>get('/public/municipalities'),wards:key=>get(`/public/municipalities/${id(key)}/wards`),categories:()=>get('/public/waste-categories'),guide:params=>get('/public/guide',params),centers:params=>get('/public/centers',params),center:key=>get(`/public/centers/${id(key)}`),stats:()=>get('/public/stats')},
 addresses:crud('/addresses'),
 pickup:{reschedule:(key,body)=>action(patch,'/pickup-requests',key,'reschedule',body),rating:(key,body)=>action(post,'/pickup-requests',key,'rating',body)},
 complaints:{nearby:params=>get('/complaints/nearby',params),mine:()=>get('/complaints/mine'),detail:key=>get(`/complaints/${id(key)}`),upvote:key=>action(post,'/complaints',key,'upvote'),reopen:(key,body)=>action(post,'/complaints',key,'reopen',body),remind:key=>action(post,'/complaints',key,'remind'),rating:(key,body)=>action(post,'/complaints',key,'rating',body)},
 rewards:{me:()=>get('/rewards/me'),history:params=>get('/rewards/history',params),leaderboard:params=>get('/rewards/leaderboard',params),vouchers:()=>get('/rewards/vouchers'),redeem:body=>post('/rewards/redeem',body)},
 worker:{endShift:body=>post('/worker/shift/end',body),onTheWay:key=>action(patch,'/worker/tasks',key,'on-the-way'),arrived:key=>action(patch,'/worker/tasks',key,'arrived'),fail:(key,body)=>action(post,'/worker/tasks',key,'fail',body),leave:body=>post('/worker/leave',body),performance:params=>get('/worker/performance',params)},
 admin:{workers:crud('/admin/workers'),vehicles:crud('/admin/vehicles'),wards:crud('/admin/wards'),holidays:crud('/admin/holidays'),vouchers:crud('/admin/vouchers'),audit:params=>get('/admin/audit-logs',params),schedule:key=>get(`/admin/schedules/${id(key)}`),updateSchedule:(key,body)=>put(`/admin/schedules/${id(key)}`,body)},
 operator:{timings:body=>put('/operator/center/timings',body),materials:body=>put('/operator/center/materials',body),logs:params=>get('/operator/materials-log',params),reviews:()=>get('/operator/reviews'),reply:(key,body)=>action(post,'/operator/reviews',key,'reply',body),report:(key,body)=>action(post,'/operator/reviews',key,'report',body)},
 platform:{cities:crud('/super/municipalities'),admins:crud('/super/admins'),flags:()=>get('/super/feature-flags'),updateFlags:body=>put('/super/feature-flags',body),settings:()=>get('/super/global-settings'),updateSettings:body=>put('/super/global-settings',body)}
 };
}
