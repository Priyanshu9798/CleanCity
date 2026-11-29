import React, { useEffect, useState } from 'react';
import { applicationApi } from '../../api/staffApi';

const statuses = ['ALL', 'PENDING', 'NEEDS_INFO', 'ACTIVE', 'REJECTED'];

export default function Approvals() {
  const [rows, setRows] = useState([]);
  const [filter, setFilter] = useState('ALL');
  const [reasons, setReasons] = useState({});
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState('');

  async function refresh() {
    setLoading(true);
    setError('');
    try {
      const response = await applicationApi.approvals({ page: 0, size: 100 });
      setRows(response.items);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { refresh(); }, []);

  async function review(application, decision) {
    const reason = (reasons[application.id] || '').trim();
    if (decision !== 'approve' && !reason) {
      setError('A reason is required for this decision.');
      return;
    }
    setBusyId(application.id);
    setError('');
    setMessage('');
    try {
      if (decision === 'approve') await applicationApi.approve(application.id);
      if (decision === 'reject') await applicationApi.reject(application.id, reason);
      if (decision === 'info') await applicationApi.requestInformation(application.id, reason);
      setMessage(`${application.name}'s application was updated.`);
      await refresh();
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusyId('');
    }
  }

  const visibleRows = rows.filter(application => filter === 'ALL' || application.status === filter);
  return <section className="panel">
    <h1>Registration approvals</h1>
    <p>Review email-verified worker applications within your municipality or ward scope.</p>
    {error && <p role="alert" className="error">{error}</p>}
    {message && <p role="status">{message}</p>}
    <label>Filter status<select value={filter} onChange={event => setFilter(event.target.value)}>
      {statuses.map(status => <option key={status}>{status}</option>)}
    </select></label>
    {loading ? <p>Loading applications...</p> : visibleRows.map(application =>
      <section className="panel" key={application.id}>
        <h3>{application.name}</h3>
        <p>{application.email} · {application.role} · Ward {application.wardId}</p>
        <p>{application.reference}</p>
        <span className="badge">{application.status.replaceAll('_', ' ')}</span>
        {application.reason && <p>Previous decision: {application.reason}</p>}
        {application.status === 'PENDING' && <>
          <label>Decision reason<input value={reasons[application.id] || ''}
            onChange={event => setReasons(current => ({ ...current, [application.id]: event.target.value }))}/></label>
          <div className="actions">
            <button disabled={busyId === application.id} onClick={() => review(application, 'approve')}>Approve</button>
            <button className="secondary" disabled={busyId === application.id} onClick={() => review(application, 'info')}>Request information</button>
            <button className="secondary" disabled={busyId === application.id} onClick={() => review(application, 'reject')}>Reject</button>
          </div>
        </>}
      </section>)}
    {!loading && !visibleRows.length && <p>No applications in this view.</p>}
    <button className="secondary" disabled={loading} onClick={refresh}>Refresh applications</button>
  </section>;
}
