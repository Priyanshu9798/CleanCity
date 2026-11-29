import client from './axiosClient';

export const applicationApi = {
  async mine() {
    return (await client.get('/worker/application')).data;
  },
  async resubmit(reference) {
    return (await client.put('/worker/application', { reference })).data;
  },
  async approvals(params = {}) {
    return (await client.get('/admin/approvals', { params })).data;
  },
  async approve(id) {
    return (await client.post(`/admin/approvals/${encodeURIComponent(id)}/approve`, {})).data;
  },
  async reject(id, reason) {
    return (await client.post(`/admin/approvals/${encodeURIComponent(id)}/reject`, { reason })).data;
  },
  async requestInformation(id, reason) {
    return (await client.post(`/admin/approvals/${encodeURIComponent(id)}/info`, { reason })).data;
  }
};

export const dispatchApi = {
  async requests(params = {}) {
    return (await client.get('/admin/requests', { params })).data;
  },
  async workers(params = {}) {
    return (await client.get('/admin/workers', { params })).data;
  },
  async approve(id) {
    return (await client.patch(`/admin/requests/${encodeURIComponent(id)}/approve`)).data;
  },
  async schedule(id) {
    return (await client.patch(`/admin/requests/${encodeURIComponent(id)}/schedule`)).data;
  },
  async assign(id, workerId) {
    return (await client.patch(`/admin/requests/${encodeURIComponent(id)}/assign`, { workerId })).data;
  },
  async tasks(params = {}) {
    return (await client.get('/worker/tasks', { params })).data;
  },
  async collections(params = {}) {
    return (await client.get('/worker/collections', { params })).data;
  },
  async startRoute(id) {
    return (await client.patch(`/worker/tasks/${encodeURIComponent(id)}/on-the-way`)).data;
  },
  async arrive(id) {
    return (await client.patch(`/worker/tasks/${encodeURIComponent(id)}/arrived`)).data;
  },
  async fail(id, reason) {
    return (await client.patch(`/worker/tasks/${encodeURIComponent(id)}/fail`, { reason })).data;
  },
  async shift() {
    return (await client.get('/worker/shift')).data;
  },
  async startShift() {
    return (await client.post('/worker/shift/start')).data;
  },
  async endShift() {
    return (await client.post('/worker/shift/end')).data;
  },
  async requestCollectionCode(id) {
    return (await client.post(`/worker/tasks/${encodeURIComponent(id)}/collection-code`)).data;
  },
  async completeCollection(id, formData) {
    return (await client.post(`/worker/tasks/${encodeURIComponent(id)}/collection`, formData)).data;
  }
};

export const adminUsersApi = {
  async list(params = {}) {
    return (await client.get('/admin/admin-users', { params })).data;
  },
  async invite(body) {
    return (await client.post('/admin/admin-users', body)).data;
  },
  async resend(userId) {
    return (await client.post(`/admin/admin-users/${encodeURIComponent(userId)}/resend-invitation`)).data;
  }
};
