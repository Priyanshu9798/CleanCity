import React, { useEffect, useState } from 'react';
import { capacityApi, directoryApi } from '../../api/accountApi';
import { adminUsersApi, dispatchApi } from '../../api/staffApi';
import { RecordDetails, RecordList } from '../../components/common/Records';
import WorkerCollectionForm from './WorkerCollectionForm';

const slots = ['MORNING', 'AFTERNOON', 'EVENING'];

function todayInIndia() {
  return new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Kolkata' }).format(new Date());
}

function normalizeDispatchRequest(request, workers = []) {
  const worker = workers.find(item => item.id === request.assignedWorkerId);
  return {
    ...request,
    address: `${request.addressLabel || ''} — ${request.addressLine || ''}`.trim(),
    slot: request.slot || request.slotId,
    ward: request.wardId,
    worker: worker?.name || request.assignedWorkerId || ''
  };
}

export default function StaffApiWorkspace({ page, user, go }) {
  const [requests, setRequests] = useState([]);
  const [workers, setWorkers] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [collections, setCollections] = useState([]);
  const [adminUsers, setAdminUsers] = useState([]);
  const [municipalities, setMunicipalities] = useState([]);
  const [wards, setWards] = useState([]);
  const [capacity, setCapacity] = useState([]);
  const [shift, setShift] = useState(null);
  const [collectionTaskId, setCollectionTaskId] = useState('');
  const [date, setDate] = useState(todayInIndia());
  const [filterDate, setFilterDate] = useState('');
  const [filterStatus, setFilterStatus] = useState('');
  const [filterWard, setFilterWard] = useState(user.role === 'WARD_OFFICER' ? String(user.ward) : '');
  const [selectedWorkers, setSelectedWorkers] = useState({});
  const [failureReasons, setFailureReasons] = useState({});
  const [municipalityId, setMunicipalityId] = useState(String(user.municipalityId || ''));
  const [inviteRole, setInviteRole] = useState(user.role === 'CITY_ADMIN' ? 'WARD_OFFICER' : 'CITY_ADMIN');
  const [invitation, setInvitation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  async function load() {
    setLoading(true);
    setError('');
    try {
      if (['Dashboard', 'Pickup management', 'Assignments'].includes(page) && user.role !== 'WORKER') {
        const [requestPage, workerPage] = await Promise.all([
          dispatchApi.requests({
            page: 0,
            size: 100,
            ...(filterStatus ? { status: filterStatus } : {}),
            ...(filterDate ? { date: filterDate } : {}),
            ...(filterWard ? { wardId: filterWard } : {})
          }),
          dispatchApi.workers({ page: 0, size: 100, ...(filterWard ? { wardId: filterWard } : {}) })
        ]);
        if (user.municipalityId) setWards(await directoryApi.wards(user.municipalityId));
        setWorkers(workerPage.items);
        setRequests(requestPage.items.map(request => normalizeDispatchRequest(request, workerPage.items)));
      } else if (['Assigned tasks', 'Dashboard'].includes(page) && user.role === 'WORKER') {
        const [taskPage, currentShift] = await Promise.all([
          dispatchApi.tasks({ date, page: 0, size: 100 }),
          dispatchApi.shift()
        ]);
        setTasks(taskPage.items.map(request => normalizeDispatchRequest(request)));
        setShift(currentShift);
      } else if (page === 'Collection history' && user.role === 'WORKER') {
        const collectionPage = await dispatchApi.collections({ date, page: 0, size: 100 });
        setCollections(collectionPage.items);
      } else if (page === 'Workers') {
        const [workerPage, wardRows] = await Promise.all([
          dispatchApi.workers({ page: 0, size: 100, ...(filterWard ? { wardId: filterWard } : {}) }),
          user.municipalityId ? directoryApi.wards(user.municipalityId) : Promise.resolve([])
        ]);
        setWorkers(workerPage.items);
        setWards(wardRows);
      } else if (page === 'Administrators') {
        const [adminPage, municipalityRows] = await Promise.all([
          adminUsersApi.list({ page: 0, size: 100 }),
          directoryApi.municipalities()
        ]);
        setAdminUsers(adminPage.items);
        setMunicipalities(municipalityRows);
        if (user.role === 'CITY_ADMIN') setMunicipalityId(String(user.municipalityId));
        else if (!municipalityId && municipalityRows.length) setMunicipalityId(String(municipalityRows[0].id));
      } else if (page === 'Slot capacity') {
        const wardRows = await directoryApi.wards(user.municipalityId);
        setWards(wardRows);
        const wardId = user.role === 'WARD_OFFICER' ? user.ward : (filterWard || wardRows[0]?.id);
        if (wardId) {
          setFilterWard(String(wardId));
          const availability = await capacityApi.managerAvailability({ wardId, date });
          setCapacity(availability);
        } else {
          setCapacity([]);
        }
      }
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, [page, user.id, date, filterDate, filterStatus, filterWard]);

  useEffect(() => {
    if (page !== 'Administrators') return;
    const targetMunicipality = user.role === 'CITY_ADMIN' ? user.municipalityId : municipalityId;
    if (!targetMunicipality) {
      setWards([]);
      return;
    }
    directoryApi.wards(targetMunicipality)
      .then(setWards)
      .catch(requestError => setError(requestError.message));
  }, [page, user.role, user.municipalityId, municipalityId]);

  async function perform(action, successMessage) {
    setBusy(true);
    setError('');
    setMessage('');
    try {
      await action();
      setMessage(successMessage);
      await load();
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function saveCapacity(event, slot) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.currentTarget));
    const capacityValue = Number(form.capacity);
    const body = { wardId: Number(filterWard), date, slotId: slot.slotId, capacity: capacityValue };
    await perform(async () => {
      const updated = await capacityApi.configure(body);
      setCapacity(current => current.map(item => item.slotId === updated.slotId ? { ...item, ...updated, configured: true, available: updated.remaining > 0 } : item));
    }, `${slot.label} capacity saved.`);
  }

  async function inviteAdmin(event) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.currentTarget));
    const body = {
      name: form.name,
      email: form.email,
      role: inviteRole,
      municipalityId: Number(user.role === 'CITY_ADMIN' ? user.municipalityId : form.municipalityId),
      wardId: inviteRole === 'WARD_OFFICER' ? Number(form.wardId) : null
    };
    await perform(async () => {
      const result = await adminUsersApi.invite(body);
      setInvitation(result);
    }, `Invitation sent to ${body.email}.`);
  }

  async function failTask(task) {
    const reason = (failureReasons[task.id] || '').trim();
    if (!reason) {
      setError('Enter a reason before reporting a failed pickup.');
      return;
    }
    await perform(() => dispatchApi.fail(task.id, reason), `Pickup ${task.id} marked failed.`);
  }

  async function endShift() {
    await perform(async () => {
      setShift(await dispatchApi.endShift());
    }, 'Shift ended.');
  }

  async function startShift() {
    await perform(async () => {
      setShift(await dispatchApi.startShift());
    }, 'Shift started.');
  }

  async function completeTask(task, response) {
    setCollectionTaskId('');
    setMessage(`Pickup ${task.id} collected · ${response.weightKg} kg.`);
    await load();
  }

  const renderRequest = request => <article key={request.id}>
    <div><b>{request.id}</b><p>{request.citizenName} · {request.category} · {request.date} · {request.slot}</p>
      <p>{request.address} · Ward {request.wardId}</p></div>
    <span className="badge">{request.status.replaceAll('_', ' ')}</span>
    {request.status === 'PENDING' && <button disabled={busy} onClick={() =>
      perform(() => dispatchApi.approve(request.id), `Pickup ${request.id} approved.`)}>Approve</button>}
    {request.status === 'APPROVED' && <button disabled={busy} onClick={() =>
      perform(() => dispatchApi.schedule(request.id), `Pickup ${request.id} scheduled.`)}>Schedule</button>}
    {['SCHEDULED', 'ASSIGNED'].includes(request.status) && <>
      <label>{request.status === 'ASSIGNED' ? 'Reassign worker' : 'Assign worker'}
        <select value={selectedWorkers[request.id] ?? request.assignedWorkerId ?? ''}
          onChange={event => setSelectedWorkers(current => ({ ...current, [request.id]: event.target.value }))}>
          <option value="">Select eligible worker</option>
          {workers.filter(worker => worker.municipalityId === request.municipalityId && worker.wardId === request.wardId).map(worker =>
            <option key={worker.id} value={worker.id}>{worker.name} · {worker.email}</option>)}
        </select>
      </label>
      <button disabled={busy || !(selectedWorkers[request.id] || request.assignedWorkerId)}
        onClick={() => perform(
          () => dispatchApi.assign(request.id, selectedWorkers[request.id] || request.assignedWorkerId),
          `Pickup ${request.id} assigned.`)}>Save assignment</button>
    </>}
    <button className="secondary" onClick={() => setSelectedWorkers(current =>
      ({ ...current, [`detail:${request.id}`]: current[`detail:${request.id}`] ? '' : request.id }))}>Details</button>
    {selectedWorkers[`detail:${request.id}`] === request.id && <RecordDetails record={request}/>}
  </article>;

  const renderTask = task => <article key={task.id}>
    <div><b>{task.id}</b><p>{task.citizenName} · {task.category} · {task.date} · {task.slot}</p>
      <p>{task.address} · Ward {task.wardId}</p></div>
    <span className="badge">{task.status.replaceAll('_', ' ')}</span>
    {task.status === 'ASSIGNED' && <button disabled={busy || !shift?.onShift} onClick={() =>
      perform(() => dispatchApi.startRoute(task.id), 'Task marked on the way.')}>Start route</button>}
    {task.status === 'ON_THE_WAY' && <button disabled={busy || !shift?.onShift} onClick={() =>
      perform(() => dispatchApi.arrive(task.id), 'Arrival recorded.')}>Mark arrived</button>}
    <label>Failure reason<input value={failureReasons[task.id] || ''}
      onChange={event => setFailureReasons(current => ({ ...current, [task.id]: event.target.value }))}/></label>
    <button className="secondary" disabled={busy || !shift?.onShift} onClick={() => failTask(task)}>Report pickup failure</button>
    {task.status === 'ARRIVED' && <button disabled={busy || !shift?.onShift}
      onClick={() => setCollectionTaskId(task.id)}>Complete collection</button>}
    {collectionTaskId === task.id && <WorkerCollectionForm
      task={task}
      onCancel={() => setCollectionTaskId('')}
      onComplete={response => completeTask(task, response)}/>}
    <button className="secondary" onClick={() => setSelectedWorkers(current =>
      ({ ...current, [`detail:${task.id}`]: current[`detail:${task.id}`] ? '' : task.id }))}>Details</button>
    {selectedWorkers[`detail:${task.id}`] === task.id && <RecordDetails record={task}/>}
  </article>;

  return <section className="panel">
    <h1>{page}</h1>
    {error && <p role="alert" className="error">{error}</p>}
    {message && <p role="status">{message}</p>}
    {invitation && <p role="status">Invite expires {new Date(invitation.expiresAt).toLocaleString()}.</p>}

    {loading ? <p>Loading from CleanCity...</p> : <>
      {page === 'Dashboard' && user.role === 'WORKER' && <>
        <p>Tasks assigned to your account for {date}.</p>
        <section className="detail-card">
          <h2>Work shift</h2>
          {shift?.onShift
            ? <><p>Started {new Date(shift.startedAt).toLocaleTimeString()} · {shift.openTaskCount} open tasks</p>
              <button className="secondary" disabled={busy || shift.openTaskCount > 0} onClick={endShift}>End shift</button>
              {shift.openTaskCount > 0 && <p>Complete, report, or have an administrator reassign open tasks before ending this shift.</p>}
            </>
            : <><p>No active shift.</p><button disabled={busy} onClick={startShift}>Start shift</button></>}
        </section>
        <label>Task date<input type="date" value={date} onChange={event => setDate(event.target.value)}/></label>
        <div className="stats"><section><h2>{tasks.length}</h2>Active tasks today</section></div>
        <RecordList items={tasks} render={renderTask}/>
        <button onClick={() => go('My application')}>View worker application</button>
      </>}

      {page === 'Dashboard' && user.role !== 'WORKER' && <>
        <p>Pickup queue for your authorized scope.</p>
        <div className="stats">{['PENDING', 'APPROVED', 'SCHEDULED', 'ASSIGNED'].map(status =>
          <section key={status}><h2>{requests.filter(request => request.status === status).length}</h2>{status}</section>)}</div>
        <button onClick={() => go('Pickup management')}>Manage pickups</button>
        <button className="secondary" onClick={() => go('Registration approvals')}>Review worker applications</button>
        <RecordList items={requests} render={renderRequest}/>
      </>}

      {['Pickup management', 'Assignments'].includes(page) && <>
        <p>Dispatch actions are enforced by the backend within your role and ward scope.</p>
        <div className="record-toolbar">
          <label>Status<select value={filterStatus} onChange={event => setFilterStatus(event.target.value)}>
            <option value="">All statuses</option>
            {['PENDING', 'APPROVED', 'SCHEDULED', 'ASSIGNED', 'ON_THE_WAY', 'ARRIVED', 'COLLECTED', 'FAILED', 'CANCELLED'].map(status =>
              <option key={status}>{status}</option>)}
          </select></label>
          <label>Collection date<input type="date" value={filterDate} onChange={event => setFilterDate(event.target.value)}/></label>
          {user.role !== 'WARD_OFFICER' && <label>Ward<select value={filterWard} onChange={event => setFilterWard(event.target.value)}>
            <option value="">All wards in my scope</option>
            {wards.map(ward => <option key={ward.id} value={ward.id}>{ward.name}</option>)}
          </select></label>}
        </div>
        <RecordList items={requests} render={renderRequest}/>
      </>}

      {page === 'Workers' && <RecordList items={workers} render={worker =>
        <article key={worker.id}><div><b>{worker.name}</b><p>{worker.email} · Ward {worker.wardId}</p></div><span className="badge">Active and verified</span></article>}/>}

      {page === 'Assigned tasks' && <>
        <section className="detail-card">
          <h2>Work shift</h2>
          {shift?.onShift
            ? <><p>Started {new Date(shift.startedAt).toLocaleTimeString()} · {shift.openTaskCount} open tasks</p>
              <button className="secondary" disabled={busy || shift.openTaskCount > 0} onClick={endShift}>End shift</button>
              {shift.openTaskCount > 0 && <p>Complete, report, or have an administrator reassign open tasks before ending this shift.</p>}
            </>
            : <><p>No active shift.</p><button disabled={busy} onClick={startShift}>Start shift</button></>}
        </section>
        <label>Task date<input type="date" value={date} onChange={event => setDate(event.target.value)}/></label>
        <RecordList items={tasks} render={renderTask}/>
      </>}

      {page === 'Collection history' && <>
        <p>Completed collection records for your worker account.</p>
        <label>Collection date<input type="date" value={date} onChange={event => setDate(event.target.value)}/></label>
        {collections.length
          ? <RecordList items={collections} render={collection => <article key={collection.pickupId}>
            <div><b>{collection.pickupId}</b><p>{collection.category} · {collection.collectionDate}</p>
              <p>{collection.weightKg} kg · Segregation: {collection.segregationStatus.toLowerCase()}</p></div>
              <span className="badge">{new Date(collection.collectedAt).toLocaleString()}</span>
          </article>}/>
          : <p>No completed collections for this date.</p>}
      </>}

      {page === 'Administrators' && <>
        <p>Administrator accounts are scoped by the server. Invitations are delivered by email; passwords are set through the one-time link.</p>
        <form onSubmit={inviteAdmin}>
          <label>Full name<input name="name" minLength={2} maxLength={120} required/></label>
          <label>Email<input name="email" type="email" maxLength={254} required/></label>
          {user.role === 'SUPER_ADMIN' && <label>Municipality
            <select name="municipalityId" value={municipalityId} onChange={event => setMunicipalityId(event.target.value)} required>
              <option value="">Select municipality</option>
              {municipalities.map(municipality => <option key={municipality.id} value={municipality.id}>{municipality.name}</option>)}
            </select>
          </label>}
          <label>Administrator role<select value={inviteRole} onChange={event => setInviteRole(event.target.value)}>
            {user.role === 'SUPER_ADMIN' && <option value="CITY_ADMIN">CITY_ADMIN</option>}
            <option value="WARD_OFFICER">WARD_OFFICER</option>
          </select></label>
          {inviteRole === 'WARD_OFFICER' && <label>Ward
            <select name="wardId" required><option value="">Select ward</option>
              {wards.filter(ward => String(ward.municipalityId) === String(municipalityId))
                .map(ward => <option key={ward.id} value={ward.id}>{ward.name}</option>)}
            </select>
          </label>}
          <button disabled={busy}>{busy ? 'Sending invitation...' : 'Invite administrator'}</button>
        </form>
        <RecordList items={adminUsers} render={account => <article key={account.id}>
          <div><b>{account.name}</b><p>{account.email} · {account.role}</p><p>{account.accountStatus} · {account.emailVerified ? 'Verified' : 'Not verified'}</p></div>
          {!account.emailVerified && account.accountStatus === 'PENDING_VERIFICATION' &&
            <button disabled={busy} onClick={() => perform(
              () => adminUsersApi.resend(account.id),
              `Invitation resent to ${account.email}.`)}>Resend invitation</button>}
        </article>}/>
      </>}

      {page === 'Slot capacity' && <>
        <div className="record-toolbar">
          <label>Date<input type="date" value={date} onChange={event => setDate(event.target.value)}/></label>
          {user.role !== 'WARD_OFFICER' && <label>Ward<select value={filterWard} onChange={event => setFilterWard(event.target.value)}>
            {wards.map(ward => <option key={ward.id} value={ward.id}>{ward.name}</option>)}
          </select></label>}
        </div>
        {capacity.map(slot => <form key={slot.slotId} onSubmit={event => saveCapacity(event, slot)}>
          <h3>{slot.label}</h3>
          <p>Reserved: {slot.reservedCount} · Remaining: {slot.remaining}</p>
          <label>Maximum capacity<input name="capacity" type="number" min={slot.reservedCount} max="10000"
            defaultValue={slot.capacity} required/></label>
          <button disabled={busy}>Save {slot.label} capacity</button>
        </form>)}
      </>}
    </>}
    <button className="secondary" disabled={loading || busy} onClick={load}>Refresh from server</button>
  </section>;
}
