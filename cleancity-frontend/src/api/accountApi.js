import client from './axiosClient';

export const directoryApi = {
  async municipalities() {
    return (await client.get('/public/municipalities')).data;
  },
  async wards(municipalityId) {
    return (await client.get(`/public/municipalities/${encodeURIComponent(municipalityId)}/wards`)).data;
  }
};

export const addressApi = {
  async list() {
    return (await client.get('/addresses')).data;
  },
  async create(body) {
    return (await client.post('/addresses', body)).data;
  },
  async update(id, body) {
    return (await client.put(`/addresses/${encodeURIComponent(id)}`, body)).data;
  },
  async remove(id) {
    await client.delete(`/addresses/${encodeURIComponent(id)}`);
  }
};

export const capacityApi = {
  async citizenAvailability(params) {
    return (await client.get('/slots/availability', { params })).data;
  },
  async managerAvailability(params) {
    return (await client.get('/admin/slot-capacity', { params })).data;
  },
  async configure(body) {
    return (await client.put('/admin/slot-capacity', body)).data;
  }
};
