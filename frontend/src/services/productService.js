import { productApi } from "./api";

export const productService = {
  // params: { keyword, categoryId } (không bắt buộc)
  getAll: async (params) => {
    const response = await productApi.get("/products", { params });
    return response.data;
  },

  // Nhiều biến thể 1 lần: [{ id, brandId, categoryId, finalPrice, ... }]
  getVariants: async (ids) => (await productApi.get("/variants", { params: { ids: ids.join(",") } })).data,

  getById: async (id) => {
    const response = await productApi.get(`/products/${id}`);
    return response.data;
  },

  create: async (data) => (await productApi.post("/products", data)).data,
  update: async (id, data) => (await productApi.put(`/products/${id}`, data)).data,
  remove: async (id) => productApi.delete(`/products/${id}`),

  // Biến thể size/màu
  addVariant: async (productId, data) =>
    (await productApi.post(`/products/${productId}/variants`, data)).data,
  updateVariant: async (productId, variantId, data) =>
    (await productApi.put(`/products/${productId}/variants/${variantId}`, data)).data,
  removeVariant: async (productId, variantId) =>
    productApi.delete(`/products/${productId}/variants/${variantId}`),

  // Ảnh
  addImage: async (productId, data) =>
    (await productApi.post(`/products/${productId}/images`, data)).data,
  removeImage: async (productId, imageId) =>
    productApi.delete(`/products/${productId}/images/${imageId}`),
};
