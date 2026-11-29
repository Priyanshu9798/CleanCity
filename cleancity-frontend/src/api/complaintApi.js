import client from './axiosClient';

export const complaintApi = {
  async list() {
    return (await client.get('/complaints/mine')).data;
  },
  async create(data) {
    return (await client.post('/complaints', data)).data;
  },
  async get(id) {
    return (await client.get(`/complaints/${encodeURIComponent(id)}`)).data;
  },
  async nearby(lat, lng, category) {
    return (await client.get('/complaints/nearby', { params: { lat, lng, category } })).data;
  },
  async upvote(id) {
    return (await client.post(`/complaints/${encodeURIComponent(id)}/upvote`)).data;
  },
  async reopen(id) {
    return (await client.post(`/complaints/${encodeURIComponent(id)}/reopen`)).data;
  },
  async remind(id) {
    return (await client.post(`/complaints/${encodeURIComponent(id)}/remind`)).data;
  },
  async rate(id, stars, comment) {
    return (await client.post(`/complaints/${encodeURIComponent(id)}/rating`, { stars, comment })).data;
  }
};
