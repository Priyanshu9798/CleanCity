import axios from 'axios';

const baseURL = (import.meta.env.VITE_API_URL || (import.meta.env.PROD
  ? 'https://cleancity-5tcl.onrender.com/api'
  : 'http://localhost:9090/api')).replace(/\/$/, '');
const csrfClient = axios.create({ baseURL, withCredentials: true });
const client = axios.create({ baseURL, withCredentials: true });
let csrfToken;
let csrfRequest;

async function getCsrfToken() {
  if (csrfToken) return csrfToken;
  if (!csrfRequest) {
    csrfRequest = csrfClient.get('/auth/csrf')
      .then(({ data }) => {
        csrfToken = data.token;
        return csrfToken;
      })
      .finally(() => {
        csrfRequest = null;
      });
  }
  return csrfRequest;
}

export function clearCsrfToken() {
  csrfToken = undefined;
  csrfRequest = null;
}

client.interceptors.request.use(async config => {
  config.withCredentials = true;
  if (['post', 'put', 'patch', 'delete'].includes(config.method?.toLowerCase())) {
    const token = await getCsrfToken();
    config.headers ??= {};
    if (typeof config.headers.set === 'function') {
      config.headers.set('X-CSRF-TOKEN', token);
    } else {
      config.headers['X-CSRF-TOKEN'] = token;
    }
  }
  return config;
});

client.interceptors.response.use(
  response => response,
  error => {
    const data = error.response?.data;
    if (typeof data?.message === 'string') error.message = data.message;
    if (error.response?.status === 401 && typeof window !== 'undefined') {
      const requestUrl = error.config?.url || '';
      const publicAuthRoute = /\/auth\/(login|register|register-worker|resend-verification|verify-email|accept-admin-invitation|csrf)$/.test(requestUrl);
      if (!publicAuthRoute && requestUrl !== '/users/me') {
        window.dispatchEvent(new Event('cleancity:unauthorized'));
      }
    }
    return Promise.reject(error);
  }
);

export default client;
