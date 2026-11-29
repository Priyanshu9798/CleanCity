import React, { useEffect, useState } from 'react';
import { directoryApi } from '../api/accountApi';
import { forgotPassword, registerCitizen, registerWorker, resendVerification, resetPassword } from '../api/authApi';

export default function AuthFlow({ page, go }) {
  const [role, setRole] = useState('CITIZEN');
  const [email, setEmail] = useState('');
  const [municipalityId, setMunicipalityId] = useState('');
  const [wardId, setWardId] = useState('');
  const [municipalities, setMunicipalities] = useState([]);
  const [wards, setWards] = useState([]);
  const [loadingDirectory, setLoadingDirectory] = useState(page === 'Register');
  const [busy, setBusy] = useState(false);
  const [registered, setRegistered] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (page !== 'Register') return;
    directoryApi.municipalities()
      .then(rows => {
        setMunicipalities(rows);
        if (rows.length) setMunicipalityId(String(rows[0].id));
      })
      .catch(requestError => setError(requestError.message))
      .finally(() => setLoadingDirectory(false));
  }, [page]);

  useEffect(() => {
    let active = true;
    if (page !== 'Register' || !municipalityId) {
      setWards([]);
      return () => { active = false; };
    }
    directoryApi.wards(municipalityId)
      .then(rows => {
        if (!active) return;
        setWards(rows);
        setWardId(rows.length ? String(rows[0].id) : '');
      })
      .catch(requestError => {
        if (active) setError(requestError.message);
      });
    return () => { active = false; };
  }, [page, municipalityId]);

  async function submitRegistration(event) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.currentTarget));
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const body = {
        name: form.name,
        email: form.email,
        password: form.password,
        municipalityId: Number(form.municipalityId)
      };
      const result = role === 'WORKER'
        ? await registerWorker({ ...body, wardId: Number(form.wardId), reference: form.reference })
        : await registerCitizen(body);
      setEmail(form.email);
      setRegistered(true);
      setMessage(result.message);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function resend() {
    setBusy(true);
    setError('');
    try {
      const result = await resendVerification(email);
      setMessage(result.message);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  if (page === 'Forgot') {
    return <section className="panel auth">
      <h1>Reset password</h1>
      <p>Enter your account email. If the account is eligible, a one-time reset link will be sent.</p>
      {error && <p role="alert" className="error">{error}</p>}
      {message && <p role="status">{message}</p>}
      <form onSubmit={async event => {
        event.preventDefault();
        const form = Object.fromEntries(new FormData(event.currentTarget));
        setBusy(true); setError(''); setMessage('');
        try {
          const result = await forgotPassword(form.email);
          setMessage(result.message);
        } catch (requestError) {
          setError(requestError.message);
        } finally {
          setBusy(false);
        }
      }}>
        <label>Email<input name="email" type="email" maxLength={254} required/></label>
        <button disabled={busy}>{busy ? 'Sending...' : 'Send reset link'}</button>
      </form>
      <button onClick={() => go('Login')}>Back to sign in</button>
    </section>;
  }

  if (page === 'ResetPassword') {
    const match = window.location.hash.match(/^#ResetPassword\/(.+)$/);
    const token = match ? decodeURIComponent(match[1]) : '';
    return <section className="panel auth">
      <h1>Choose a new password</h1>
      {error && <p role="alert" className="error">{error}</p>}
      {message && <p role="status">{message}</p>}
      <form onSubmit={async event => {
        event.preventDefault();
        const form = Object.fromEntries(new FormData(event.currentTarget));
        setError(''); setMessage('');
        if (form.newPassword !== form.confirmPassword) {
          setError('New passwords do not match.');
          return;
        }
        if (!token) {
          setError('Reset link is missing or invalid.');
          return;
        }
        setBusy(true);
        try {
          await resetPassword(token, form.newPassword);
          setMessage('Password reset successfully. Sign in with your new password.');
        } catch (requestError) {
          setError(requestError.message);
        } finally {
          setBusy(false);
        }
      }}>
        <label>New password<input name="newPassword" type="password" autoComplete="new-password" minLength={8} maxLength={72} required/></label>
        <label>Confirm new password<input name="confirmPassword" type="password" autoComplete="new-password" minLength={8} maxLength={72} required/></label>
        <button disabled={busy || !token}>{busy ? 'Resetting...' : 'Reset password'}</button>
      </form>
      <button className="secondary" onClick={() => go('Login')}>Back to sign in</button>
    </section>;
  }

  if (registered) {
    return <section className="panel auth">
      <h1>Check your email</h1>
      <p>{message || `If ${email} is eligible, an email verification link has been sent.`}</p>
      <p>Open the one-time verification link in your email, then sign in. Worker applications still require municipal approval.</p>
      <button disabled={busy} onClick={resend}>{busy ? 'Sending...' : 'Resend verification email'}</button>
      {error && <p role="alert" className="error">{error}</p>}
      <button className="secondary" onClick={() => go('Login')}>Back to sign in</button>
    </section>;
  }

  return <section className="panel auth">
    <h1>Create account</h1>
    <p>Register with your CleanCity municipality. A verification email is required before sign in.</p>
    {error && <p role="alert" className="error">{error}</p>}
    {loadingDirectory ? <p>Loading municipalities...</p> : <form onSubmit={submitRegistration}>
      <label>Account type
        <select value={role} onChange={event => setRole(event.target.value)}>
          <option value="CITIZEN">Citizen</option>
          <option value="WORKER">Collection worker applicant</option>
        </select>
      </label>
      <label>Municipality
        <select name="municipalityId" value={municipalityId} onChange={event => setMunicipalityId(event.target.value)} required>
          {municipalities.map(municipality => <option key={municipality.id} value={municipality.id}>{municipality.name}</option>)}
        </select>
      </label>
      {role === 'WORKER' && <label>Ward
        <select name="wardId" value={wardId} onChange={event => setWardId(event.target.value)} required>
          {wards.map(ward => <option key={ward.id} value={ward.id}>{ward.name}</option>)}
        </select>
      </label>}
      <label>Full name<input name="name" minLength={2} maxLength={120} required/></label>
      <label>Email<input name="email" type="email" maxLength={254} required/></label>
      <label>Password<input name="password" type="password" minLength={8} maxLength={72} autoComplete="new-password" required/></label>
      {role === 'WORKER' && <label>Experience or reference<textarea name="reference" maxLength={1000} required/></label>}
      <button disabled={busy || !municipalities.length || (role === 'WORKER' && !wards.length)}>
        {busy ? 'Submitting...' : 'Create account'}
      </button>
    </form>}
    <button className="secondary" onClick={() => go('Login')}>Back to sign in</button>
  </section>;
}
