import { productApi } from "./api";

export const productService = {
  // params: { keyword, categoryId, brandId, size, color, minPrice, maxPrice, sort: price_asc|price_desc|newest }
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

  // Đánh giá: { averageRating, count, fitCounts: { TIGHT, FIT, LOOSE }, reviews }
  getReviews: async (productId) => (await productApi.get(`/products/${productId}/reviews`)).data,
  // data: { customerId, variantId, rating, fit, comment, displayName }
  addReview: async (productId, data) => (await productApi.post(`/products/${productId}/reviews`, data)).data,
  removeReview: async (id) => productApi.delete(`/reviews/${id}`),

  // Bảng quy đổi size theo thương hiệu
  getSizeCharts: async (brandId) => (await productApi.get(`/brands/${brandId}/size-charts`)).data,
  addSizeChart: async (brandId, data) => (await productApi.post(`/brands/${brandId}/size-charts`, data)).data,
  updateSizeChart: async (id, data) => (await productApi.put(`/size-charts/${id}`, data)).data,
  removeSizeChart: async (id) => productApi.delete(`/size-charts/${id}`),
};
