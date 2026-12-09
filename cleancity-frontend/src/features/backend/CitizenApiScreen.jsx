import React, { lazy, useEffect, useMemo, useRef, useState } from 'react';
const MapView = lazy(() => import('../../components/map/MapView'));
import { addressApi } from '../../api/accountApi';
import { pickupApi } from '../../api/pickupApi';
import { Calendar } from '../enhancements/Tools';
import { RecordDetails, RecordList } from '../../components/common/Records';

const categories = ['Wet', 'Dry', 'Recyclable', 'Hazardous', 'E-waste', 'Garden', 'Construction', 'Others'];
const tabs = ['Active', 'Completed', 'Cancelled'];

function todayInIndia() {
  return new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Kolkata' }).format(new Date());
}

function normalizePickup(request, addresses) {
  const address = addresses.find(item => item.id === request.addressId);
  return {
    ...request,
    address: address ? `${address.label} — ${address.address}` : request.addressLine || request.addressLabel || request.addressId,
    slot: request.slot || request.slotId,
    ward: request.wardId,
    history: (request.statusHistory || []).map(event => ({
      from: event.previousStatus,
      to: event.status,
      at: event.occurredAt,
      actor: event.eventType,
      reason: event.reason
    }))
  };
}

export default function CitizenApiScreen({ page, recordId, go }) {
  const [requests, setRequests] = useState([]);
  const [addresses, setAddresses] = useState([]);
  const [record, setRecord] = useState(null);
  const [availability, setAvailability] = useState([]);
  const [rescheduleAvailability, setRescheduleAvailability] = useState([]);
  const pendingRequest = useRef(null);
  const [draft, setDraft] = useState({ addressId: '', category: 'Wet', date: '', slotId: '', notes: '' });
  const [step, setStep] = useState(0);
  const [tab, setTab] = useState('Active');
  const [reschedule, setReschedule] = useState({ date: '', slotId: '' });
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const activeAddress = addresses.find(address => address.id === draft.addressId);
  const visibleRequests = useMemo(() => requests.filter(request => {
    if (tab === 'Cancelled') return request.status === 'CANCELLED';
    if (tab === 'Completed') return ['COLLECTED', 'FAILED'].includes(request.status);
    return !['CANCELLED', 'COLLECTED', 'FAILED'].includes(request.status);
  }), [requests, tab]);

  async function loadRequests() {
    const [pageResponse, addressRows] = await Promise.all([
      pickupApi.list({ page: 0, size: 100 }),
      addressApi.list()
    ]);
    setAddresses(addressRows);
    setRequests(pageResponse.items.map(request => normalizePickup(request, addressRows)));
  }

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      setError('');
      try {
        const needsList = ['Dashboard', 'My Requests', 'Schedule'].includes(page);
        const needsDetail = page === 'Tracking' && Boolean(recordId);
        // Start independent requests together, avoiding an extra network round trip.
        const [addressRows, pageResponse, detailResponse] = await Promise.all([
          addressApi.list(),
          needsList ? pickupApi.list({ page: 0, size: 100 }) : Promise.resolve(null),
          needsDetail ? pickupApi.detail(recordId) : Promise.resolve(null)
        ]);
        if (!active) return;
        setAddresses(addressRows);
        if (pageResponse) setRequests(pageResponse.items.map(request => normalizePickup(request, addressRows)));
        if (detailResponse) setRecord(normalizePickup(detailResponse, addressRows));
      } catch (requestError) {
        if (active) setError(requestError.message);
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => { active = false; };
  }, [page, recordId]);

  useEffect(() => {
    let active = true;
    if (page !== 'Request Pickup' || !activeAddress || !draft.date) {
      setAvailability([]);
      return () => { active = false; };
    }
    pickupApi.slots({ wardId: activeAddress.wardId, date: draft.date })
      .then(rows => {
        if (active) {
          setAvailability(rows);
          if (!rows.some(slot => slot.slotId === draft.slotId && slot.available)) {
            setDraft(current => ({ ...current, slotId: rows.find(slot => slot.available)?.slotId || '' }));
          }
        }
      })
      .catch(requestError => {
        if (active) setError(requestError.message);
      });
    return () => { active = false; };
  }, [page, activeAddress?.id, activeAddress?.wardId, draft.date]);

  useEffect(() => {
    let active = true;
    const date = reschedule.date || record?.date;
    if (page !== 'Tracking' || !record?.wardId || !date) {
      setRescheduleAvailability([]);
      return () => { active = false; };
    }
    setRescheduleAvailability([]);
    pickupApi.slots({ wardId: record.wardId, date })
      .then(rows => {
        if (!active) return;
        setRescheduleAvailability(rows);
        if (!rows.some(slot => slot.slotId === reschedule.slotId && slot.available)) {
          setReschedule(current => ({ ...current, slotId: rows.find(slot => slot.available)?.slotId || '' }));
        }
      })
      .catch(requestError => {
        if (active) setError(requestError.message);
      });
    return () => { active = false; };
  }, [page, record?.wardId, record?.date, reschedule.date]);

  async function refresh() {
    setError('');
    setLoading(true);
    try {
      if (page === 'Tracking' && recordId) {
        const response = await pickupApi.detail(recordId);
        setRecord(normalizePickup(response, addresses));
      } else {
        await loadRequests();
      }
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }

  async function submitPickup(event) {
    event.preventDefault();
    setError('');
    setMessage('');
    setBusy(true);
    try {
      const body = {
        addressId: draft.addressId,
        category: draft.category,
        date: draft.date,
        slotId: draft.slotId,
        notes: draft.notes || null
      };
      if (!pendingRequest.current || JSON.stringify(pendingRequest.current.body) !== JSON.stringify(body)) {
        pendingRequest.current = { body, key: crypto.randomUUID() };
      }
      const created = await pickupApi.create(body, pendingRequest.current.key);
      pendingRequest.current = null;
      go('Tracking', created.id);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function cancelPickup() {
    if (!record || !window.confirm('Cancel this pickup request?')) return;
    setBusy(true);
    setError('');
    try {
      setRecord(normalizePickup(await pickupApi.cancel(record.id), addresses));
      setMessage('Pickup request cancelled.');
      await loadRequests();
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function reschedulePickup(event) {
    event.preventDefault();
    if (!record) return;
    setBusy(true);
    setError('');
    setMessage('');
    try {
      setRecord(normalizePickup(await pickupApi.reschedule(record.id, reschedule), addresses));
      setMessage('Pickup request rescheduled.');
      await loadRequests();
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  function updateDraft(name, value) {
    setDraft(current => ({ ...current, [name]: value }));
  }

  if (loading) return <section className="panel"><p>Loading your CleanCity data...</p></section>;

  return <section className="panel">
    {error && <p role="alert" className="error">{error}</p>}
    {message && <p role="status">{message}</p>}
    {page === 'Dashboard' && <>
      <small>LIVE FROM YOUR CLEAN CITY ACCOUNT</small>
      <h1>Your collections</h1>
      <div className="stats">
        {[
          [requests.filter(request => !['COLLECTED', 'CANCELLED', 'FAILED'].includes(request.status)).length, 'Active requests'],
          [requests.filter(request => request.status === 'COLLECTED').length, 'Completed pickups'],
          [requests.length, 'Total requests']
        ].map(([value, label]) => <section key={label}><h2>{value}</h2>{label}</section>)}
      </div>
      <div className="actions"><button onClick={() => go('Request Pickup')}>+ Request pickup</button></div>
      <h2>Recent pickup requests</h2>
      <RecordList items={requests} render={request => <article key={request.id}>
        <div><b>{request.id}</b><p>{request.category} · {request.date} · {request.slot}</p></div>
        <span className="badge">{request.status.replaceAll('_', ' ')}</span>
        <button className="secondary" onClick={() => go('Tracking', request.id)}>View details</button>
      </article>}/>
    </>}

    {page === 'Request Pickup' && <>
      <h1>Request a pickup</h1>
      <div className="steps">{['Address', 'Waste details', 'Schedule', 'Review'].map((label, index) =>
        <span key={label} className={index === step ? 'current' : ''}>{index + 1}. {label}</span>)}</div>
      {!addresses.length ? <div>
        <p>Add a saved address before booking a collection.</p>
        <button onClick={() => go('Profile')}>Manage addresses</button>
      </div> : <form onSubmit={step === 3 ? submitPickup : event => {
        event.preventDefault();
        setError('');
        if (step === 0 && !draft.addressId) return setError('Select a saved address.');
        if (step === 2 && (!draft.date || !draft.slotId)) return setError('Select a date and an available collection slot.');
        setStep(current => current + 1);
      }}>
        {step === 0 && <label>Collection address
          <select value={draft.addressId} onChange={event => updateDraft('addressId', event.target.value)} required>
            <option value="">Select saved address</option>
            {addresses.map(address => <option key={address.id} value={address.id}>{address.label} — {address.address}</option>)}
          </select>
        </label>}
        {step === 1 && <>
          <label>Waste category<select value={draft.category} onChange={event => updateDraft('category', event.target.value)}>
            {categories.map(category => <option key={category}>{category}</option>)}
          </select></label>
          <label>Notes<textarea maxLength={1000} value={draft.notes} onChange={event => updateDraft('notes', event.target.value)}/></label>
        </>}
        {step === 2 && <>
          <label>Date<input type="date" min={todayInIndia()} value={draft.date} onChange={event => {
            updateDraft('date', event.target.value);
            updateDraft('slotId', '');
          }} required/></label>
          <label>Available slot<select value={draft.slotId} onChange={event => updateDraft('slotId', event.target.value)} required>
            <option value="">Select an available slot</option>
            {availability.filter(slot => slot.available).map(slot =>
              <option key={slot.slotId} value={slot.slotId}>{slot.label} · {slot.remaining} remaining</option>)}
          </select></label>
          {draft.date && availability.length > 0 && !availability.some(slot => slot.configured) && <p>No collection capacity is configured for this date.</p>}
          {availability.some(slot => slot.configured) && !availability.some(slot => slot.available) && <p>No slots have remaining capacity on this date.</p>}
        </>}
        {step === 3 && <div className="detail-card">
          <h2>Review your collection</h2>
          <dl>
            <dt>Address</dt><dd>{activeAddress?.label} — {activeAddress?.address}</dd>
            <dt>Category</dt><dd>{draft.category}</dd>
            <dt>Date</dt><dd>{draft.date}</dd>
            <dt>Slot</dt><dd>{availability.find(slot => slot.slotId === draft.slotId)?.label || draft.slotId}</dd>
            <dt>Notes</dt><dd>{draft.notes || '—'}</dd>
          </dl>
        </div>}
        <div className="actions">
          {step > 0 && <button className="secondary" type="button" onClick={() => setStep(current => current - 1)}>Back</button>}
          {step < 3 ? <button type="submit">Continue</button> : <button disabled={busy}>{busy ? 'Submitting...' : 'Submit request'}</button>}
        </div>
      </form>}
    </>}

    {page === 'My Requests' && <>
      <h1>My requests</h1>
      <div className="actions">{tabs.map(value => <button key={value} className={tab === value ? '' : 'secondary'} onClick={() => setTab(value)}>{value}</button>)}</div>
      <RecordList items={visibleRequests} render={request => <article key={request.id}>
        <div><b>{request.id}</b><p>{request.category} · {request.date} · {request.slot}</p></div>
        <span className="badge">{request.status.replaceAll('_', ' ')}</span>
        <button className="secondary" onClick={() => go('Tracking', request.id)}>View details</button>
      </article>}/>
    </>}

    {page === 'Tracking' && <>
      <h1>Pickup details</h1>
      <button className="secondary" onClick={() => go('My Requests')}>Back to requests</button>
      <RecordDetails record={record}/>
      {record && <MapView mode="tracking"/>}
      {record && ['PENDING', 'APPROVED'].includes(record.status) && <>
        <button className="secondary" disabled={busy} onClick={cancelPickup}>Cancel request</button>
        <form onSubmit={reschedulePickup}>
          <h2>Reschedule pickup</h2>
          <label>New date<input type="date" min={todayInIndia()} value={reschedule.date || record.date}
            onChange={event => setReschedule(current => ({ ...current, date: event.target.value, slotId: '' }))} required/></label>
          <label>Slot<select value={reschedule.slotId}
            onChange={event => setReschedule(current => ({ ...current, slotId: event.target.value }))}>
            <option value="">Select an available slot</option>
            {rescheduleAvailability.filter(slot => slot.available).map(slot =>
              <option key={slot.slotId} value={slot.slotId}>{slot.label} · {slot.remaining} remaining</option>)}
          </select></label>
          {rescheduleAvailability.length > 0 && !rescheduleAvailability.some(slot => slot.configured) && <p>No collection capacity is configured for this date.</p>}
          {rescheduleAvailability.some(slot => slot.configured) && !rescheduleAvailability.some(slot => slot.available) && <p>No slots have remaining capacity on this date.</p>}
          <button disabled={busy || !reschedule.slotId}>Reschedule</button>
        </form>
      </>}
    </>}

    {page === 'Schedule' && <>
      <h1>Pickup schedule</h1>
      <Calendar records={requests} onOpen={request => go('Tracking', request.id)}/>
    </>}
    <button className="secondary" onClick={refresh} disabled={loading || busy}>Refresh from server</button>
  </section>;
}
