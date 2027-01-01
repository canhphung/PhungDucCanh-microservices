import { api } from "./api";

export const brandService = {
  getAll: async () => (await api.get("/brands")).data,
  getById: async (id) => (await api.get(`/brands/${id}`)).data,
  create: async (data) => (await api.post("/brands", data)).data,
  update: async (id, data) => (await api.put(`/brands/${id}`, data)).data,
  remove: async (id) => api.delete(`/brands/${id}`),
};
