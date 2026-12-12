import { promotionApi } from "./api";

export const promotionService = {
  // Mã đang chạy; có customerId thì ẩn mã khách đã dùng hết lượt
  available: async (customerId) => (await promotionApi.get("/vouchers/available", { params: { customerId } })).data,
  // Chỉ xem trước: { code, customerId, items: [{ variantId, brandId, categoryId, lineTotal }] }
  validate: async (data) => (await promotionApi.post("/vouchers/validate", data)).data,

  // Admin. params: { keyword, status }
  getAll: async (params) => (await promotionApi.get("/vouchers", { params })).data,
  create: async (data) => (await promotionApi.post("/vouchers", data)).data,
  update: async (id, data) => (await promotionApi.put(`/vouchers/${id}`, data)).data,
  setStatus: async (id, status) => (await promotionApi.patch(`/vouchers/${id}/status`, { status })).data,
  remove: async (id) => promotionApi.delete(`/vouchers/${id}`),
  usages: async (id) => (await promotionApi.get(`/vouchers/${id}/usages`)).data,
  stats: async () => (await promotionApi.get("/vouchers/stats")).data,
};
