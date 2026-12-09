import React, { lazy, useEffect, useState } from 'react';
const MapView = lazy(() => import('../../components/map/MapView'));
import { complaintApi } from '../../api/complaintApi';

export default function CitizenComplaintScreen({ page, recordId, go }) {
  const [items, setItems] = useState([]);
  const [selected, setSelected] = useState(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [selectedLocation, setSelectedLocation] = useState(null);

  async function refresh() {
    setError('');
    try {
      const rows = await complaintApi.list();
      setItems(rows);
      if (recordId) setSelected(rows.find(item => item.id === recordId) || await complaintApi.get(recordId));
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  useEffect(() => { refresh(); }, [page, recordId]);

  if (page === 'Report Complaint') {
    return <section className="panel">
      <h1>Report a local issue</h1>
      {error && <p role="alert" className="error">{error}</p>}
      {message && <p role="status">{message}</p>}
      <form onSubmit={async event => {
        event.preventDefault();
        const form = Object.fromEntries(new FormData(event.currentTarget));
        setBusy(true); setError(''); setMessage('');
        try {
          const result = await complaintApi.create({
            category: form.category,
            location: form.location,
            description: form.description,
            severity: form.severity,
            latitude: selectedLocation?.latitude ?? null,
            longitude: selectedLocation?.longitude ?? null
          });
          setMessage(`Complaint ${result.id} submitted.`);
          go('My Complaints');
        } catch (requestError) {
          setError(requestError.message);
        } finally {
          setBusy(false);
        }
      }}>
        <label>Category<select name="category" required>
          {['Overflowing bin','Illegal dumping','Missed pickup','Burning waste','Blocked drain','Dead animal','Others'].map(value => <option key={value}>{value}</option>)}
        </select></label>
        <label>Location<input name="location" maxLength={500} required/></label>
        <label>Severity<select name="severity" required>
          {['Low','Medium','High','Critical'].map(value => <option key={value}>{value}</option>)}
        </select></label>
        <p>Select the complaint location on the map (or use device GPS). This point is sent with the complaint.</p>
        <MapView mode="picker" onSelect={setSelectedLocation}/>
        <p role="status">{selectedLocation
          ? `Selected coordinates: ${selectedLocation.latitude.toFixed(6)}, ${selectedLocation.longitude.toFixed(6)}`
          : 'No map location selected yet.'}</p>
        <label>Description<textarea name="description" maxLength={2000} required/></label>
        <button disabled={busy}>{busy ? 'Submitting...' : 'Submit complaint'}</button>
      </form>
    </section>;
  }

  if (page === 'Complaint Detail') {
    return <section className="panel">
      <button className="secondary" onClick={() => go('My Complaints')}>Back to complaints</button>
      <h1>Complaint details</h1>
      {error && <p role="alert" className="error">{error}</p>}
      {message && <p role="status">{message}</p>}
      {selected ? <>
        <p><b>{selected.id}</b></p>
        <p>{selected.category} · {selected.location} · {selected.status}</p>
        <p>{selected.description}</p>
        <p>Severity: {selected.severity} · Upvotes: {selected.upvoteCount}</p>
        {selected.status === 'RESOLVED' ? <button onClick={async () => {
          try { setSelected(await complaintApi.reopen(selected.id)); setMessage('Complaint reopened.'); } catch (e) { setError(e.message); }
        }}>Reopen complaint</button> : <button onClick={async () => {
          try { setSelected(await complaintApi.remind(selected.id)); setMessage('Reminder sent.'); } catch (e) { setError(e.message); }
        }}>Send reminder</button>}
        {selected.status === 'RESOLVED' && selected.rating == null && <form onSubmit={async event => {
          event.preventDefault();
          const form = Object.fromEntries(new FormData(event.currentTarget));
          try { setSelected(await complaintApi.rate(selected.id, Number(form.stars), form.comment)); setMessage('Rating submitted.'); } catch (e) { setError(e.message); }
        }}>
          <label>Rating<select name="stars">{[5,4,3,2,1].map(stars => <option key={stars}>{stars}</option>)}</select></label>
          <label>Feedback<textarea name="comment" maxLength={500}/></label>
          <button>Submit rating</button>
        </form>}
      </> : <p>Loading complaint...</p>}
    </section>;
  }

  return <section className="panel">
    <h1>My complaints</h1>
    {error && <p role="alert" className="error">{error}</p>}
    <div className="actions"><button onClick={() => go('Report Complaint')}>Report an issue</button></div>
    {!items.length && <p>No complaints reported yet.</p>}
    {items.map(item => <article key={item.id}>
      <p><b>{item.id}</b> · {item.category} · {item.location}</p>
      <p>{item.status} · {item.upvoteCount} upvotes</p>
      <button className="secondary" onClick={() => go('Complaint Detail', item.id)}>View</button>
    </article>)}
  </section>;
}
