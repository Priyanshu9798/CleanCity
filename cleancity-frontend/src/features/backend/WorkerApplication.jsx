import React, { useEffect, useState } from 'react';
import { applicationApi } from '../../api/staffApi';

export default function WorkerApplication({ onStatusChange }) {
  const [application, setApplication] = useState(null);
  const [reference, setReference] = useState('');
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  async function refresh() {
    setLoading(true);
    setError('');
    try {
      const current = await applicationApi.mine();
      setApplication(current);
      onStatusChange?.(current.status);
      setReference(current.reference || '');
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { refresh(); }, []);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const updated = await applicationApi.resubmit(reference);
      setApplication(updated);
      onStatusChange?.(updated.status);
      setMessage('Your application was returned to the review queue.');
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return <section className="panel">
    <h1>My worker application</h1>
    {error && <p role="alert" className="error">{error}</p>}
    {message && <p role="status">{message}</p>}
    {loading ? <p>Loading application...</p> : application && <>
      <p><b>Status:</b> {application.status.replaceAll('_', ' ')}</p>
      {application.reason && <p><b>Requested update:</b> {application.reason}</p>}
      <p>{application.name} · {application.email} · Ward {application.wardId}</p>
      {application.status === 'NEEDS_INFO'
        ? <form onSubmit={submit}>
          <label>Updated application information<textarea value={reference} maxLength={1000}
            onChange={event => setReference(event.target.value)} required/></label>
          <button disabled={busy}>{busy ? 'Submitting...' : 'Resubmit application'}</button>
        </form>
        : <p>Application details can be changed here only when the municipality requests more information.</p>}
    </>}
    {!loading && <button className="secondary" disabled={busy} onClick={refresh}>Refresh application</button>}
  </section>;
}
