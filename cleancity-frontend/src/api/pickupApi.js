import client from './axiosClient';

export const pickupApi = {
  async list(params = { page: 0, size: 100 }) {
    return (await client.get('/pickup-requests', { params })).data;
  },
  async detail(id) {
    return (await client.get(`/pickup-requests/${encodeURIComponent(id)}`)).data;
  },
  async create(body, idempotencyKey = crypto.randomUUID()) {
    return (await client.post('/pickup-requests', body, {
      headers: { 'Idempotency-Key': idempotencyKey }
    })).data;
  },
  async cancel(id) {
    return (await client.patch(`/pickup-requests/${encodeURIComponent(id)}/cancel`)).data;
  },
  async reschedule(id, body) {
    return (await client.patch(`/pickup-requests/${encodeURIComponent(id)}/reschedule`, body)).data;
  },
  async slots(params) {
    return (await client.get('/slots/availability', { params })).data;
  }
};
