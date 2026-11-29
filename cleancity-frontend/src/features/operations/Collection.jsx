import React,{useState} from 'react';
import {EvidencePicker} from '../../components/media/Evidence';
import {saveImages,removeImage} from '../../components/media/storage.mjs';
import {RecordDetails} from '../../components/common/Records';
import {transition,visible} from './model.mjs';
// Keep the selected files mounted until commit; rollback stored images if mutation fails.
export function TaskDetail({id,data,user,mutate,close}){
 const [step,S]=useState(0),[error,E]=useState(''),[busy,B]=useState(false);
 const r=visible(data.requests,user).find(x=>x.id===id);
 if(!r)return <p>Task unavailable.</p>;
 async function submit(e){e.preventDefault();const fd=new FormData(e.currentTarget);let ids=[];B(true);try{
 const beforeIds=await saveImages(fd.getAll('before'));ids.push(...beforeIds);const afterIds=await saveImages(fd.getAll('after'));ids.push(...afterIds);
 if(!beforeIds.length||!afterIds.length)throw Error('Both evidence categories required');
 mutate(d=>transition(d,id,user,'COLLECTED',{kg:Number(fd.get('kg')),segregated:fd.get('segregation')==='Correct',proof:'Collection evidence',beforeIds,afterIds}));close();
 }catch(err){await Promise.allSettled(ids.map(removeImage));E(err.message);}finally{B(false);}}
 function advance(next){try{mutate(d=>transition(d,id,user,next));E('');}catch(err){E(err.message);}}
 return <section className="panel"><button onClick={close}>Back to tasks</button><h2>{r.id}</h2><RecordDetails record={r}/>{error&&<p role="alert">{error}</p>}{r.status==='ASSIGNED'&&<button onClick={()=>advance('ON_THE_WAY')}>Start collection</button>}{r.status==='ON_THE_WAY'&&<button onClick={()=>advance('ARRIVED')}>Mark arrived</button>}{r.status==='ARRIVED'&&<form onSubmit={submit}><h3>Collection · Step {step+1} of 3</h3><div hidden={step!==0}><label>Weight (kg)<input name="kg" type="number" min="0.01" step="0.01" required/></label><label>Segregation<select name="segregation"><option>Correct</option><option>Mixed</option></select></label></div><div hidden={step!==1}><h4>Before collection</h4><EvidencePicker name="before" required/></div><div hidden={step!==2}><h4>After collection</h4><EvidencePicker name="after" required/></div>{step>0&&<button type="button" onClick={()=>S(step-1)}>Previous</button>}{step<2?<button type="button" onClick={()=>S(step+1)}>Next</button>:<button disabled={busy}>Complete collection</button>}</form>}</section>;
}
