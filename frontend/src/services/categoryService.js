import { productApi } from "./api";

export const categoryService = {
  getAll: async () => (await productApi.get("/categories")).data,
  getById: async (id) => (await productApi.get(`/categories/${id}`)).data,
  create: async (data) => (await productApi.post("/categories", data)).data,
  update: async (id, data) => (await productApi.put(`/categories/${id}`, data)).data,
  remove: async (id) => productApi.delete(`/categories/${id}`),
};
