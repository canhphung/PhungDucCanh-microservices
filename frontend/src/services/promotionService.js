import { api } from "./api";

export const promotionService = {
  // Mã đang chạy; có customerId thì ẩn mã khách đã dùng hết lượt
  available: async (customerId) => (await api.get("/vouchers/available", { params: { customerId } })).data,
  // Chỉ xem trước: { code, customerId, items: [{ variantId, brandId, categoryId, lineTotal }] }
  validate: async (data) => (await api.post("/vouchers/validate", data)).data,

  // Admin. params: { keyword, status }
  getAll: async (params) => (await api.get("/vouchers", { params })).data,
  create: async (data) => (await api.post("/vouchers", data)).data,
  update: async (id, data) => (await api.put(`/vouchers/${id}`, data)).data,
  setStatus: async (id, status) => (await api.patch(`/vouchers/${id}/status`, { status })).data,
  remove: async (id) => api.delete(`/vouchers/${id}`),
  usages: async (id) => (await api.get(`/vouchers/${id}/usages`)).data,
  stats: async () => (await api.get("/vouchers/stats")).data,
};
