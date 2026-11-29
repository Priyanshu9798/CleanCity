import React, { useRef, useState } from 'react';
import { dispatchApi } from '../../api/staffApi';
import { EvidencePicker } from '../../components/media/Evidence';

export default function WorkerCollectionForm({ task, onCancel, onComplete }) {
  const [codeSent, setCodeSent] = useState(false);
  const [expiresAt, setExpiresAt] = useState('');
  const [step, setStep] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const formRef = useRef(null);

  async function sendCode() {
    setBusy(true);
    setError('');
    try {
      const response = await dispatchApi.requestCollectionCode(task.id);
      setExpiresAt(response.expiresAt);
      setCodeSent(true);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function submit(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    if (!form.getAll('before').some(file => file instanceof File && file.size > 0)
      || !form.getAll('after').some(file => file instanceof File && file.size > 0)) {
      setError('Add at least one before and one after collection photo.');
      setStep(form.getAll('before').some(file => file instanceof File && file.size > 0) ? 2 : 1);
      return;
    }
    const details = {
      code: String(form.get('code') || '').trim(),
      weightKg: Number(form.get('weightKg')),
      segregationStatus: form.get('segregationStatus')
    };
    const request = new FormData();
    request.append('details', new Blob([JSON.stringify(details)], { type: 'application/json' }));
    for (const file of form.getAll('before')) request.append('before', file);
    for (const file of form.getAll('after')) request.append('after', file);

    setBusy(true);
    setError('');
    try {
      const response = await dispatchApi.completeCollection(task.id, request);
      onComplete(response);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  function advance() {
    const form = new FormData(formRef.current);
    if (step === 0 && (!/^\d{6}$/.test(String(form.get('code') || ''))
      || !(Number(form.get('weightKg')) > 0))) {
      setError('Enter the six-digit citizen code and a positive collection weight.');
      return;
    }
    if (step === 1 && !form.getAll('before').some(file => file instanceof File && file.size > 0)) {
      setError('Add at least one before collection photo.');
      return;
    }
    setError('');
    setStep(current => current + 1);
  }

  return <section className="detail-card">
    <h3>Complete collection · {task.id}</h3>
    {!codeSent ? <>
      <p>A one-time code will be emailed to the citizen. Ask them to share it only after the pickup is complete.</p>
      <button type="button" disabled={busy} onClick={sendCode}>
        {busy ? 'Sending code...' : 'Email citizen verification code'}
      </button>
    </> : <>
      <p>Code expires {new Date(expiresAt).toLocaleTimeString()}.</p>
      <form ref={formRef} onSubmit={submit}>
        <div hidden={step !== 0}>
          <label>Citizen verification code
            <input name="code" inputMode="numeric" pattern="[0-9]{6}" minLength={6} maxLength={6}/>
          </label>
          <label>Weight collected (kg)
            <input name="weightKg" type="number" min="0.01" max="999999.99" step="0.01"/>
          </label>
          <label>Segregation
            <select name="segregationStatus">
              <option value="CORRECT">Correct</option>
              <option value="MIXED">Mixed</option>
            </select>
          </label>
        </div>
        <div hidden={step !== 1}>
          <EvidencePicker name="before" label="Before collection photos" required={false}/>
        </div>
        <div hidden={step !== 2}>
          <EvidencePicker name="after" label="After collection photos" required={false}/>
        </div>
        {step > 0 && <button type="button" className="secondary" disabled={busy} onClick={() => setStep(step - 1)}>Previous</button>}
        {step < 2
          ? <button type="button" disabled={busy} onClick={advance}>Next</button>
          : <button disabled={busy}>{busy ? 'Saving collection...' : 'Complete collection'}</button>}
      </form>
    </>}
    {error && <p role="alert" className="error">{error}</p>}
    <button className="secondary" type="button" disabled={busy} onClick={onCancel}>Back to tasks</button>
  </section>;
}
