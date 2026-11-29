import client, { clearCsrfToken } from './axiosClient';

export const registrationRoles = ['CITIZEN', 'WORKER'];

export function normalizeSessionUser(user) {
  return {
    ...user,
    role: String(user.role),
    ward: user.wardId ?? user.ward ?? null,
    municipalityId: user.municipalityId ?? null
  };
}

export async function login(email, password) {
  const { data } = await client.post('/auth/login', { email, password });
  clearCsrfToken();
  return normalizeSessionUser(data);
}

export async function currentUser() {
  const { data } = await client.get('/users/me');
  return normalizeSessionUser(data);
}

export async function logout() {
  try {
    await client.post('/auth/logout');
  } finally {
    clearCsrfToken();
  }
}

export async function registerCitizen(body) {
  return (await client.post('/auth/register', body)).data;
}

export async function registerWorker(body) {
  return (await client.post('/auth/register-worker', body)).data;
}

export async function resendVerification(email) {
  return (await client.post('/auth/resend-verification', { email })).data;
}

export async function updateProfile(body) {
  return normalizeSessionUser((await client.put('/users/me', body)).data);
}

export async function changePassword(body) {
  try {
    await client.post('/users/me/change-password', body);
  } finally {
    clearCsrfToken();
  }
}

export async function forgotPassword(email) {
  return (await client.post('/auth/forgot-password', { email })).data;
}

export async function resetPassword(token, newPassword) {
  await client.post('/auth/reset-password', { token, newPassword });
}

export async function requestAccountDeletion(reason) {
  await client.post('/users/me/delete-request', { reason });
}
