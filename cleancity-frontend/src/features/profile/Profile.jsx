import React, { useEffect, useState } from 'react';
import { addressApi, directoryApi } from '../../api/accountApi';
import { changePassword, currentUser, requestAccountDeletion, updateProfile } from '../../api/authApi';
import { useAuth } from '../../store/authStore';

export default function Profile() {
  const setUser = useAuth(state => state.login);
  const [profile, setProfile] = useState(null);
  const [addresses, setAddresses] = useState([]);
  const [wards, setWards] = useState([]);
  const [editing, setEditing] = useState(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  async function refresh() {
    setError('');
    try {
      const current = await currentUser();
      setProfile(current);
      setUser(current);
      if (current.role === 'CITIZEN') {
        const [savedAddresses, availableWards] = await Promise.all([
          addressApi.list(),
          directoryApi.wards(current.municipalityId)
        ]);
        setAddresses(savedAddresses);
        setWards(availableWards);
      }
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    refresh();
  }, []);

  async function saveProfile(event) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.currentTarget));
    setMessage('');
    setError('');
    try {
      const updated = await updateProfile({ name: form.name, phone: form.phone || null });
      setProfile(updated);
      setUser(updated);
      setMessage('Profile updated.');
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function saveAddress(event, address = null) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.currentTarget));
    const body = { label: form.label, address: form.address, wardId: Number(form.wardId) };
    setMessage('');
    setError('');
    try {
      if (address) await addressApi.update(address.id, body);
      else await addressApi.create(body);
      setEditing(null);
      setMessage(address ? 'Address updated.' : 'Address added.');
      setAddresses(await addressApi.list());
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function removeAddress(address) {
    if (!window.confirm(`Remove "${address.label}"?`)) return;
    setMessage('');
    setError('');
    try {
      await addressApi.remove(address.id);
      setAddresses(await addressApi.list());
      setMessage('Address removed.');
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function savePassword(event) {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = Object.fromEntries(new FormData(formElement));
    setMessage('');
    setError('');
    if (form.newPassword !== form.confirmPassword) {
      setError('New passwords do not match.');
      return;
    }

    async function requestDeletion() {
      const reason = window.prompt('Optional reason for account deletion');
      if (reason === null) return;
      setMessage('');
      setError('');
      try {
        await requestAccountDeletion(reason);
        setMessage('Account deletion request submitted. A CleanCity administrator will review it.');
      } catch (requestError) {
        setError(requestError.message);
      }
    }
    try {
      await changePassword({ currentPassword: form.currentPassword, newPassword: form.newPassword });
      formElement.reset();
      setMessage('Password changed. Other active sessions have been signed out.');
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  const wardSelect = value => <label>Ward
    <select name="wardId" defaultValue={value || ''} required>
      <option value="" disabled>Select ward</option>
      {wards.map(ward => <option key={ward.id} value={ward.id}>{ward.name}</option>)}
    </select>
  </label>;

  if (loading) return <section className="panel"><p>Loading your account...</p></section>;
  if (!profile) return <section className="panel"><h1>My profile</h1><p role="alert">{error || 'Account details are unavailable.'}</p></section>;

  return <section className="panel">
    <h1>My profile</h1>
    <p>{profile.email} · {profile.role}</p>
    {error && <p role="alert" className="error">{error}</p>}
    <p role="status">{message}</p>
    <form onSubmit={saveProfile}>
      <label>Full name<input name="name" defaultValue={profile.name} minLength={2} maxLength={120} required/></label>
      <label>Phone<input name="phone" defaultValue={profile.phone || ''} inputMode="numeric" pattern="[0-9]{10}"/></label>
      <button>Save profile</button>
    </form>

    <h2>Change password</h2>
    <form onSubmit={savePassword}>
      <label>Current password<input name="currentPassword" type="password" autoComplete="current-password" required/></label>
      <label>New password<input name="newPassword" type="password" autoComplete="new-password" minLength={8} maxLength={72} required/></label>
      <label>Confirm new password<input name="confirmPassword" type="password" autoComplete="new-password" minLength={8} maxLength={72} required/></label>
      <button>Change password</button>
    </form>

    <h2>Request account deletion</h2>
    <p>This submits a privacy/deletion review request. It does not immediately erase your account.</p>
    <button className="secondary" onClick={requestDeletion}>Request deletion</button>

    {profile.role === 'CITIZEN' && <>
      <h2>Saved addresses</h2>
      {addresses.map(address => <article key={address.id}>
        <p><b>{address.label}</b> — {address.address} · {wards.find(ward => ward.id === address.wardId)?.name || `Ward ${address.wardId}`}</p>
        <button className="secondary" onClick={() => setEditing(editing === address.id ? null : address.id)}>Edit</button>
        <button className="secondary" onClick={() => removeAddress(address)}>Remove</button>
        {editing === address.id && <form onSubmit={event => saveAddress(event, address)}>
          <label>Address label<input name="label" defaultValue={address.label} maxLength={80} required/></label>
          <label>Full address<input name="address" defaultValue={address.address} maxLength={500} required/></label>
          {wardSelect(address.wardId)}
          <button>Save address</button>
          <button type="button" className="secondary" onClick={() => setEditing(null)}>Cancel</button>
        </form>}
      </article>)}
      {!addresses.length && <p>No saved addresses yet.</p>}
      <h3>Add address</h3>
      <form onSubmit={event => saveAddress(event)}>
        <label>Address label<input name="label" maxLength={80} required/></label>
        <label>Full address<input name="address" maxLength={500} required/></label>
        {wardSelect(null)}
        <button>Add address</button>
      </form>
    </>}
  </section>;
}
