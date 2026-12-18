import { returnApi } from "./api";

export const returnService = {
  // data: { customerId, orderId, type: EXCHANGE|RETURN, reason, items: [{ orderItemId, quantity, newVariantId }] }
  create: async (data) => (await returnApi.post("/return-requests", data)).data,
  // params: { customerId, orderId, status, type, from, to, page, size } => PageResponse
  search: async (params) => (await returnApi.get("/return-requests", { params })).data,
  // Trang khách cần mảng. shortcut: chỉ lấy 100 yêu cầu mới nhất
  getAll: async (params) => (await returnApi.get("/return-requests", { params: { ...params, size: 100 } })).data.content,
  getById: async (id, customerId) => (await returnApi.get(`/return-requests/${id}`, { params: { customerId } })).data,
  stats: async (params) => (await returnApi.get("/return-requests/stats", { params })).data,
  cancel: async (id, customerId) => (await returnApi.patch(`/return-requests/${id}/cancel`, null, { params: { customerId } })).data,
  receive: async (id) => (await returnApi.patch(`/return-requests/${id}/receive`)).data,
  approve: async (id, adminNote) => (await returnApi.patch(`/return-requests/${id}/approve`, { adminNote })).data,
  reject: async (id, adminNote) => (await returnApi.patch(`/return-requests/${id}/reject`, { adminNote })).data,
};
