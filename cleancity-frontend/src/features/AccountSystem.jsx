import React,{useState} from 'react';
/** Applicant edits are available after authentication in the worker workspace. */
export function Resubmit({go}){return <section className="panel auth"><h1>Update application</h1><p>Sign in with the verified worker account. If the municipality requested more information, use <b>My application</b> in the worker workspace to resubmit it.</p><button onClick={()=>go('Login')}>Sign in</button></section>}
/** Explicit maintenance and server-session expiry screens. */
export function SystemScreen({page,go}){return <section className="panel auth"><small>SYSTEM STATUS</small><h1>{page==='Maintenance'?'Maintenance preview':'Session expired'}</h1><p>{page==='Maintenance'?'This is a demo maintenance screen. No server status is being checked.':'Your demo session has ended. Sign in again to continue.'}</p><button onClick={()=>go('Login')}>Sign in</button><button className="secondary" onClick={()=>go('Home')}>Home</button></section>}
