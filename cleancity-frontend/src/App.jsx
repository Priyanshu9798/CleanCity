import {CitizenActions,CommunityIssues,CenterDirectory,Preferences} from './features/citizen/Workflows.jsx';
import {scopeFields,municipalRows,cityId} from './features/operations/municipality.mjs';
import {Resubmit,SystemScreen} from './features/AccountSystem';
const Profile = React.lazy(() => import('./features/profile/Profile'));
import {addressesFor} from './features/profile/accounts.mjs';
import {parseRoute,routeHash} from './routes/detail.mjs';
import {RecordList,RecordDetails} from './components/common/Records';
import {EvidencePicker,EvidenceGallery} from './components/media/Evidence';
import {saveImages,removeImage} from './components/media/storage.mjs';
const Rewards = React.lazy(() => import('./features/rewards/Rewards'));
import {balance} from './features/rewards/ledger.mjs';
const AuthFlow = React.lazy(() => import('./features/authFlow'));
/**
 * Application shell: validates backend sessions, routes supported workflows to API screens, and retains local demo flows for unfinished features.
 */
import { visible } from './features/operations/model.mjs';
import { ConnectionStatus } from './features/enhancements/Reliability';
import { menus } from './features/operations/menus.mjs';
const Workspace = React.lazy(() => import('./features/operations/Workspace'));
import { Calendar, Charts, Badges, Search, Tour, Accessibility, Skeleton } from './features/enhancements/Tools';
import { useEffect } from 'react';
import React, { useState } from 'react';
import { useAuth } from './store/authStore';
import { currentUser, login, logout as serverLogout } from './api/authApi';
import { applicationApi } from './api/staffApi';
import { read, write } from './api/mock';
import { pickupApi } from './api/pickupApi';
import { complaintApi } from './api/complaintApi';
const MapView = React.lazy(() => import('./components/map/MapView'));
const CitizenApiScreen = React.lazy(() => import('./features/backend/CitizenApiScreen'));
const CitizenComplaintScreen = React.lazy(() => import('./features/backend/CitizenComplaintScreen'));
const StaffApiWorkspace = React.lazy(() => import('./features/backend/StaffApiWorkspace'));
const WorkerApplication = React.lazy(() => import('./features/backend/WorkerApplication'));
const Approvals = React.lazy(() => import('./features/operations/Approvals'));
const apiStaffPages = new Set(['Dashboard', 'Pickup management', 'Assignments', 'Workers', 'Slot capacity', 'Administrators', 'Assigned tasks', 'Collection history']);
const categories = ['Wet', 'Dry', 'Recyclable', 'Hazardous', 'E-waste', 'Garden', 'Construction', 'Others'];
const nav = ['Dashboard', 'Request Pickup', 'My Requests', 'Report Complaint', 'My Complaints', 'Schedule', 'Recycling Centers', 'Rewards', 'Waste Guide', 'Notifications', 'Profile', 'Analytics'];
export default function App() {
    const { user, login: setUser, logout: clearLocalSession } = useAuth();
    const [authReady, setAuthReady] = useState(false);
    const [workerApplicationStatus, setWorkerApplicationStatus] = useState(null);
    const [page, setPage] = useState(()=>location.hash ? parseRoute(location.hash).page : (user ? 'Dashboard' : 'Home')), [data, setData] = useState(read), [error, setError] = useState(''), [step, S] = useState(0), [draft, D] = useState({ address: '', category: 'Wet', date: '', slot: 'Morning', notes: '' }), [recordId, setRecordId] = useState(()=>parseRoute(location.hash).id), [tab, T] = useState('Active');
    const [search, SS] = useState(false), [tour, ST] = useState(false), [loading, SL] = useState(false), [nf, NF] = useState('All');
    const pages = user?.role === 'WORKER' && workerApplicationStatus !== 'ACTIVE'
        ? ['My application']
        : user?.role === 'CITIZEN' ? nav : ['Dashboard', ...(menus[user?.role] || []), 'Analytics', 'Notifications', 'Profile'];
    const go = (p,id=null) => { setRecordId(id); location.hash=routeHash(p,id); setPage(p); setError(''); S(0); SL(true); };
    const logout = () => {
        serverLogout()
            .catch(requestError => setError(`Signed out locally, but the server sign-out failed: ${requestError.message}`));
        clearLocalSession();
        setWorkerApplicationStatus(null);
    };
    // Hash navigation is only a UI convenience; backend authorization remains authoritative.
    useEffect(() => {
        let active = true;
        const hadPersistedUser = Boolean(user);
        currentUser()
            .then(async authenticatedUser => {
                if (!active) return;
                setUser(authenticatedUser);
                setWorkerApplicationStatus(null);
                let defaultPage = 'Dashboard';
                if (authenticatedUser.role === 'WORKER') {
                    try {
                        const application = await applicationApi.mine();
                        if (!active) return;
                        setWorkerApplicationStatus(application.status);
                        if (application.status !== 'ACTIVE') defaultPage = 'My application';
                    } catch (requestError) {
                        if (!active) return;
                        setWorkerApplicationStatus('UNAVAILABLE');
                        setError(requestError.message);
                        defaultPage = 'My application';
                    }
                }
                if (active && (!location.hash || ['Home', 'Login'].includes(parseRoute(location.hash).page)
                    || (authenticatedUser.role === 'WORKER' && defaultPage === 'My application'))) go(defaultPage);
            })
            .catch(() => {
                if (!active) return;
                clearLocalSession();
                setWorkerApplicationStatus(null);
                if (hadPersistedUser) go('Session Expired');
            })
            .finally(() => { if (active) setAuthReady(true); });
        return () => { active = false; };
    }, []);
    useEffect(() => {
        const handleUnauthorized = () => {
            if (!useAuth.getState().user) return;
            clearLocalSession();
            setWorkerApplicationStatus(null);
            go('Session Expired');
        };
        window.addEventListener('cleancity:unauthorized', handleUnauthorized);
        return () => window.removeEventListener('cleancity:unauthorized', handleUnauthorized);
    }, [clearLocalSession]);
    const selected=user?visible(page==='Complaint Detail'?data.complaints:data.requests,user).find(r=>r.id===recordId):null;
    const publicPages=['Home','Login','Register','Forgot','ResetPassword','Session Expired','Maintenance','Waste Guide','Recycling Centers'];
    const allowed=publicPages.includes(page)||(user&&(pages.includes(page)||(user.role==='CITIZEN'&&['Tracking','Complaint Detail'].includes(page))));
    useEffect(()=>{const handler=()=>{const r=parseRoute(location.hash);setPage(r.page);setRecordId(r.id);};window.addEventListener('hashchange',handler);return ()=>window.removeEventListener('hashchange',handler);},[]);
    useEffect(() => { if (!loading)
        return; const t = setTimeout(() => SL(false), 180); return () => clearTimeout(t); }, [loading, page]);
    useEffect(() => { const key = e => { if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        SS(true);
    } if (e.key === 'Escape') {
        SS(false);
        ST(false);
    } }; window.addEventListener('keydown', key); return () => window.removeEventListener('keydown', key); }, []);
    useEffect(() => { if (user && !localStorage.getItem('cc-tour-' + user.role))
        ST(true); }, [user]);
    const closeTour = () => { if (user)
        localStorage.setItem('cc-tour-' + user.role, '1'); ST(false); };
    const update = (k, v) => D(d => ({ ...d, [k]: v }));
    const refresh = () => setData(read());
    const btn = (label, p) => <button onClick={() => go(p)}>{label}</button>;
    const field = (label, name, type = 'text') => <label>{label}<input name={name} type={type} required/></label>;
    const table = (items, complaint = false) => <RecordList items={items} render={x=><article key={x.id}><div><b>{x.id}</b><p>{x.category} · {x.date || x.location}</p></div><span className="badge">{x.status.replaceAll('_',' ')}</span><button className="secondary" onClick={()=>{go(complaint?'Complaint Detail':'Tracking',x.id)}}>View →</button></article>}/>;

    if (!authReady) return <section className="panel"><p>Checking your CleanCity session...</p></section>;
    if (page === 'Login') return <section className="auth panel">
        <ConnectionStatus/>
        <h1>Welcome back</h1>
        <p>Sign in to your CleanCity account.</p>
        {error && <p role="alert" className="error">{error}</p>}
        <form onSubmit={async event => {
            event.preventDefault();
            const form = new FormData(event.currentTarget);
            try {
                const authenticatedUser = await login(form.get('email'), form.get('password'));
                setUser(authenticatedUser);
                setWorkerApplicationStatus(null);
                if (authenticatedUser.role === 'WORKER') {
                    try {
                        const application = await applicationApi.mine();
                        setWorkerApplicationStatus(application.status);
                        go(application.status === 'ACTIVE' ? 'Dashboard' : 'My application');
                    } catch (requestError) {
                        setWorkerApplicationStatus('UNAVAILABLE');
                        setError(requestError.message);
                        go('My application');
                    }
                } else {
                    go('Dashboard');
                }
            } catch (requestError) {
                setError(requestError.message);
            }
        }}>
            {field('Email', 'email', 'email')}
            {field('Password', 'password', 'password')}
            <button>Sign in</button>
        </form>
        <div className="actions">{btn('Create account', 'Register')} {btn('Forgot password', 'Forgot')} {btn('Back to home', 'Home')}</div>
    </section>;

    const renderApiShell = content => <><a className="skip-link" href="#main-content" onClick={event => {
        event.preventDefault();
        document.getElementById('main-content')?.focus();
    }}>Skip to content</a>
        <header><ConnectionStatus/><a className="brand" onClick={() => go('Dashboard')}>◉ CleanCity<span> / greener together</span></a>
            <nav><button onClick={() => { logout(); go('Home'); }}>Sign out</button></nav>
        </header>
        <div className="shell"><aside><small>WORKSPACE · {user.role.replaceAll('_', ' ')}</small>
            {pages.map(item => <button className={page === item ? 'active' : ''} onClick={() => go(item)} key={item}>{item}</button>)}
        </aside><main id="main-content" tabIndex={-1}>{content}</main></div>
    </>;

    if (user?.role === 'CITIZEN' && ['Dashboard', 'Request Pickup', 'My Requests', 'Tracking', 'Schedule'].includes(page)) {
        return renderApiShell(<CitizenApiScreen page={page} recordId={recordId} go={go}/>);
    }
    if (user?.role === 'CITIZEN' && ['Report Complaint', 'My Complaints', 'Complaint Detail'].includes(page)) {
        return renderApiShell(<CitizenComplaintScreen page={page} recordId={recordId} go={go}/>);
    }
    if (user && user.role !== 'CITIZEN' && pages.includes(page)) {
        if (page === 'My application') return renderApiShell(<WorkerApplication onStatusChange={setWorkerApplicationStatus}/>);
        if (page === 'Registration approvals') return renderApiShell(<Approvals/>);
        if (user.role !== 'CENTER_OPERATOR' && apiStaffPages.has(page)) {
            return renderApiShell(<StaffApiWorkspace page={page} user={user} go={go}/>);
        }
    }
    if (user && page === 'Profile') return renderApiShell(<Profile/>);

    return <>{search && <Search pages={user ? pages : ['Home', 'Login', 'Waste Guide', 'Recycling Centers']} data={user ? { ...data, requests: visible(data.requests, user), complaints: visible(data.complaints, user) } : { requests: [], complaints: [] }} go={go} open={(x, c) => { go(c ? 'Complaint Detail' : 'Tracking',x.id); }} close={() => SS(false)}/>}{tour && user && <Tour pages={pages.slice(0, 4)} go={go} close={closeTour}/>}<a className="skip-link" href="#main-content" onClick={e=>{e.preventDefault();document.getElementById('main-content')?.focus();}}>Skip to content</a><header><ConnectionStatus /><a className="brand" onClick={() => go(user ? 'Dashboard' : 'Home')}>◉ CleanCity<span> / greener together</span></a><nav><button onClick={() => SS(true)}>⌕ Search · Ctrl K</button>{user && <button onClick={() => ST(true)}>Tour</button>}<Accessibility />{btn('Waste Guide', 'Waste Guide')}{btn('Recycling Centers', 'Recycling Centers')}{user ? <button onClick={() => { logout(); go('Home'); }}>Sign out</button> : btn('Sign in', 'Login')}</nav></header><div className={user ? 'shell' : ''}>{user && <aside><small>WORKSPACE · {user.role.replaceAll('_', ' ')}</small>{pages.map(p => <button className={page === p ? 'active' : ''} onClick={() => go(p)} key={p}>{p}</button>)}</aside>}<main id="main-content" tabIndex={-1}>{loading && <Skeleton />}{error && <div className="error">{error}</div>}{loading ? null : !allowed ? <section className='panel'><small>REQUEST ERROR</small><h1>{!user?'Sign in required':([...publicPages,...nav,...Object.values(menus).flat(),'Tracking','Complaint Detail'].includes(page)?'403 — Access denied':'404 — Page not found')}</h1><p>This page is unavailable for your current workspace.</p>{btn('Continue',user?'Dashboard':'Login')}</section> : page === 'Home' ? <><section className="hero"><div><small>SMART WASTE MANAGEMENT / BHOPAL</small><h1>A cleaner city.<br />A better tomorrow.</h1><p>Schedule waste collection, report local issues and build a greener community — all in one place.</p>{btn('Request a pickup →', 'Login')} {btn('Explore waste guide', 'Waste Guide')}</div><div className="heroart">♻<span>Small actions.<br />Big impact.</span></div></section><div className="stats">{[['12,480', 'Pickups completed'], ['85', 'Wards covered'], ['42 t', 'Waste recycled']].map(([v, l]) => <section><h2>{v}</h2>{l}</section>)}</div><h2>How CleanCity works</h2><div className="stats">{['Schedule a pickup', 'Track your collection', 'Earn green rewards'].map((x, i) => <section><small>0{i + 1}</small><h3>{x}</h3></section>)}</div><p className="muted">Demonstration statistics · Not official municipal data</p></> : page === 'Login' ? <section className="auth panel"><h1>Welcome back</h1><p>Sign in to your CleanCity workspace.</p><form onSubmit={async (e) => { e.preventDefault(); const f = new FormData(e.target); try {
        setUser(await login(f.get('email'), f.get('password')));
        D({address:'',category:'Wet',date:'',slot:'Morning',notes:''});go('Dashboard');
    }
    catch (e) {
        setError(e.message);
    } }}>{field('Email', 'email', 'email')}{field('Password', 'password', 'password')}<button>Sign in</button></form><p>Demo password: <b>Demo@123</b></p><details><summary>Demo account emails</summary>{roles.map(r => <p key={r}>{r.toLowerCase()}@cleancity.demo</p>)}</details>{btn('Create account', 'Register')} {btn('Forgot password', 'Forgot')} {btn('Update application','Resubmit')}</section> : page==='Resubmit' ? <Resubmit go={go}/> : ['Session Expired','Maintenance'].includes(page) ? <SystemScreen page={page} go={go}/> : ['Register', 'Forgot', 'ResetPassword'].includes(page) ? <AuthFlow key={page} page={page} go={go}/> : user && user.role !== 'CITIZEN' && (['Dashboard', ...(menus[user.role] || [])].includes(page)) ? <Workspace key={page} page={page} user={user} data={data} mutate={fn => { write(fn); refresh(); }} go={go}/> : page === 'Dashboard' ? <><small>{cityId(user)==='2'?'INDORE':'BHOPAL'} / WARD {user?.ward??48}</small><h1>Welcome, {user?.name}</h1>{user?.role !== 'CITIZEN' ? <section className="panel">This role is reserved for a later development phase.</section> : <><div className="actions">{btn('+ Request pickup', 'Request Pickup')}{btn('Report an issue', 'Report Complaint')}</div><div className="stats">{[[balance(data,user.email), 'Reward points'], [visible(data.requests, user).filter(x => !['COLLECTED', 'CANCELLED'].includes(x.status)).length, 'Active requests'], [visible(data.complaints, user).length, 'Complaints'], ['6–10 AM', 'Morning slot']].map(([v, l]) => <section><h2>{v}</h2>{l}</section>)}</div><section className="panel"><small>YOUR COLLECTIONS</small><h2>Recent pickup requests</h2>{table(visible(data.requests, user))}</section></>}</> : page === 'Request Pickup' ? <section className="panel"><h1>Request a pickup</h1><div className="steps">{['Address', 'Waste details', 'Schedule', 'Review'].map((x, i) => <span className={i === step ? 'current' : ''}>{i + 1}. {x}</span>)}</div>{step === 0 ? <label>Collection address<select value={draft.address} onChange={e => update('address', e.target.value)}>{[<option key='empty' value=''>Select saved address</option>,...addressesFor(data,user.email).map(a => <option key={a.id} value={a.label}>{a.label} — {a.address}</option>)]}</select></label> : step === 1 ? <><label>Waste category<select value={draft.category} onChange={e => update('category', e.target.value)}>{categories.map(x => <option>{x}</option>)}</select></label><label>Notes<textarea value={draft.notes} onChange={e => update('notes', e.target.value)}/></label></> : step === 2 ? <><label>Date<input type="date" min={new Date().toLocaleDateString('en-CA')} value={draft.date} onChange={e => update('date', e.target.value)}/></label><label>Slot<select value={draft.slot} onChange={e => update('slot', e.target.value)}>{['Morning', 'Afternoon', 'Evening'].map(x => <option>{x}</option>)}</select></label></> : <div className="detail-card"><h2>Review your collection</h2><dl>{Object.entries(draft).map(([k,v])=><React.Fragment key={k}><dt>{k}</dt><dd>{v||"—"}</dd></React.Fragment>)}</dl></div>}<div className="actions">{step > 0 && <button className="secondary" onClick={() => S(step - 1)}>Back</button>}<button onClick={async () => { if (step === 2 && !draft.date) {
        setError('Select a date');
        return;
    } setError(''); if (step < 3)
        S(step + 1);
    else {
        if (!addressesFor(data,user.email).some(a=>a.label===draft.address)){setError('Select your own saved address in step one.');S(0);return;}
        if (data.requests.some(x => x.owner === user.email && x.address === draft.address && x.date === draft.date && x.status !== 'CANCELLED')) {
            setError('An active request already exists for this address and date.');
            return;
        }
        try {
            const created=await pickupApi.create({ ...draft, owner: user.email, ...scopeFields(user) });
            refresh();
            go('Tracking',created.id);
        }
        catch (e) {
            setError(e.message);
        }
    } }}>{step === 3 ? 'Submit request' : 'Continue →'}</button></div></section> : page === 'My Requests' ? <><h1>My requests</h1><div className="actions">{['Active', 'Completed', 'Cancelled'].map(x => <button className={tab === x ? '' : 'secondary'} onClick={() => T(x)}>{x}</button>)}</div>{table(visible(data.requests,user).filter(x => tab === 'Cancelled' ? x.status === 'CANCELLED' : tab === 'Completed' ? x.status === 'COLLECTED' : !['CANCELLED', 'COLLECTED'].includes(x.status)))}</> : page === 'Tracking' ? <section className="panel"><h1>Pickup details</h1>{btn('Back to requests','My Requests')}<RecordDetails record={visible(data.requests,user).find(r=>r.id===selected?.id)}/><MapView /><p>Demo location · Bhopal</p><EvidenceGallery ids={selected?.proofIds}/>{user.role==='CITIZEN' && ['PENDING', 'APPROVED'].includes(selected?.status) && <button onClick={async () => { if(!window.confirm('Cancel this pickup request?'))return; try{await pickupApi.cancel(selected.id); refresh(); go('My Requests');}catch(e){setError(e.message);} }}>Cancel request</button>}<CitizenActions key={selected?.id} record={selected} user={user} mutate={fn=>{write(fn);refresh();}}/></section> : page === 'Report Complaint' ? <section className="panel"><h1>Report a local issue</h1><CommunityIssues data={data} user={user} mutate={fn=>{write(fn);refresh();}}/><form onSubmit={async (e) => { e.preventDefault(); const fd=new FormData(e.currentTarget);const f=Object.fromEntries(fd);let ids=[];try{ids=await saveImages(fd.getAll('photo'));await complaintApi.create({...f,photo:f.photo.name,evidenceIds:ids,owner:user.email,...scopeFields(user)});refresh();go('My Complaints');}catch(err){await Promise.allSettled(ids.map(removeImage));setError(err.message);} }}><label>Category<select name="category">{['Overflowing bin', 'Illegal dumping', 'Missed pickup', 'Burning waste', 'Blocked drain', 'Dead animal', 'Others'].map(x => <option>{x}</option>)}</select></label>{field('Location', 'location')}<MapView mode="picker" /><label>Severity<select name="severity">{['Low', 'Medium', 'High', 'Critical'].map(x => <option>{x}</option>)}</select></label><EvidencePicker/><label>Description<textarea name="description" required/></label><button>Submit complaint</button></form></section> : page === 'My Complaints' ? <><h1>My complaints</h1>{table(visible(data.complaints,user), true)}</> : page === 'Complaint Detail' ? <section className="panel"><h1>Complaint details</h1>{btn('Back to complaints','My Complaints')}<RecordDetails complaint record={visible(data.complaints,user).find(r=>r.id===selected?.id)}/><EvidenceGallery ids={selected?.evidenceIds}/><EvidenceGallery ids={selected?.proofIds}/><CitizenActions complaint key={selected?.id} record={selected} user={user} mutate={fn=>{write(fn);refresh();}}/></section> : page === 'Waste Guide' ? <><h1>Waste segregation guide</h1><div className="stats">{categories.map((x, i) => <section><small>0{i + 1}</small><h2>{x}</h2><p>{['Food scraps and organic waste', 'Clean dry packaging', 'Paper, glass and metal', 'Chemicals and batteries — separate safely', 'Electronics and cables', 'Leaves and branches', 'Building debris', 'Ask your municipality'][i]}</p></section>)}</div></> : page === 'Recycling Centers' ? <><h1>Recycling centers</h1><MapView mode="centers" centers={municipalRows(data.centers,user||{role:"CITIZEN"},false)}/><CenterDirectory data={data} user={user} mutate={fn=>{write(fn);refresh();}}/></> : page === 'Schedule' ? <><h1>Pickup schedule</h1><Calendar records={visible(data.requests,user)} onOpen={x => { go('Tracking',x.id); }}/></> : page === 'Rewards' ? <Rewards data={data} user={user} mutate={fn=>{write(fn);refresh();}}/> : page === 'Notifications' ? <section className="panel"><Preferences data={data} user={user} mutate={fn=>{write(fn);refresh();}}/><h1>Notifications · {data.notifications.filter(n => !n.owner || n.owner === user?.email).filter(n => !n.read).length} unread</h1><div className='actions'>{['All', 'Unread', 'Read'].map(t => <button key={t} className={nf === t ? '' : 'secondary'} onClick={() => NF(t)}>{t}</button>)}</div><button onClick={() => { write(d => d.notifications.filter(n => !n.owner || n.owner === user?.email).forEach(n => n.read = true)); refresh(); }}>Mark all read</button>{data.notifications.filter(n => !n.owner || n.owner === user?.email).filter(n => nf === 'All' || (nf === 'Read' ? n.read : !n.read)).map(n => <p key={n.id}>{n.read ? '✓' : '●'} {n.text} <button className='secondary' onClick={() => { write(d => { d.notifications.find(x => x.id === n.id).read = !n.read; }); refresh(); }}>{n.read ? 'Mark unread' : 'Mark read'}</button></p>)}</section> : page === 'Analytics' ? <Charts records={user ? visible(data.requests,user) : []}/> : page === 'Profile' ? <Profile key={user.email} data={data} user={user} mutate={fn=>{write(fn);refresh();}}/> : null}</main></div><footer>CleanCity · Enhanced React development build · Built for a greener tomorrow</footer></>;
}
