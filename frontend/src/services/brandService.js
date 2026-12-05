import { productApi } from "./api";

export const brandService = {
  getAll: async () => (await productApi.get("/brands")).data,
  getById: async (id) => (await productApi.get(`/brands/${id}`)).data,
  create: async (data) => (await productApi.post("/brands", data)).data,
  update: async (id, data) => (await productApi.put(`/brands/${id}`, data)).data,
  remove: async (id) => productApi.delete(`/brands/${id}`),
};
