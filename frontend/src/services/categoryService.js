import { api } from "./api";

export const categoryService = {
  getAll: async () => (await api.get("/categories")).data,
  getById: async (id) => (await api.get(`/categories/${id}`)).data,
  create: async (data) => (await api.post("/categories", data)).data,
  update: async (id, data) => (await api.put(`/categories/${id}`, data)).data,
  remove: async (id) => api.delete(`/categories/${id}`),
};
