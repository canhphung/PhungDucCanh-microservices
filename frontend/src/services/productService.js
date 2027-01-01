import { api } from "./api";

export const productService = {
  // params: { keyword, categoryId, brandId, size, color, minPrice, maxPrice, sort: price_asc|price_desc|newest }
  getAll: async (params) => {
    const response = await api.get("/products", { params });
    return response.data;
  },

  // Nhiều biến thể 1 lần: [{ id, brandId, categoryId, finalPrice, ... }]
  getVariants: async (ids) => (await api.get("/variants", { params: { ids: ids.join(",") } })).data,

  getById: async (id) => {
    const response = await api.get(`/products/${id}`);
    return response.data;
  },

  create: async (data) => (await api.post("/products", data)).data,
  update: async (id, data) => (await api.put(`/products/${id}`, data)).data,
  remove: async (id) => api.delete(`/products/${id}`),

  // Biến thể size/màu
  addVariant: async (productId, data) =>
    (await api.post(`/products/${productId}/variants`, data)).data,
  updateVariant: async (productId, variantId, data) =>
    (await api.put(`/products/${productId}/variants/${variantId}`, data)).data,
  removeVariant: async (productId, variantId) =>
    api.delete(`/products/${productId}/variants/${variantId}`),

  // Ảnh
  addImage: async (productId, data) =>
    (await api.post(`/products/${productId}/images`, data)).data,
  removeImage: async (productId, imageId) =>
    api.delete(`/products/${productId}/images/${imageId}`),

  // Đánh giá: { averageRating, count, fitCounts: { TIGHT, FIT, LOOSE }, reviews }
  getReviews: async (productId) => (await api.get(`/products/${productId}/reviews`)).data,
  // data: { customerId, variantId, rating, fit, comment, displayName }
  addReview: async (productId, data) => (await api.post(`/products/${productId}/reviews`, data)).data,
  removeReview: async (id) => api.delete(`/reviews/${id}`),

  // Bảng quy đổi size theo thương hiệu
  getSizeCharts: async (brandId) => (await api.get(`/brands/${brandId}/size-charts`)).data,
  addSizeChart: async (brandId, data) => (await api.post(`/brands/${brandId}/size-charts`, data)).data,
  updateSizeChart: async (id, data) => (await api.put(`/size-charts/${id}`, data)).data,
  removeSizeChart: async (id) => api.delete(`/size-charts/${id}`),
};
