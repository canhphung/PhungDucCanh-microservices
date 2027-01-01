import { api } from "./api";

export const paymentService = {
  // Số tiền và phương thức Payment lấy từ đơn; khách chỉ gửi orderId + customerId
  create: async (orderId, customerId) => (await api.post("/payments", { orderId, customerId })).data,
  // params: { orderId, customerId, status, method, q (mã giao dịch), from, to, page, size } => PageResponse
  search: async (params) => (await api.get("/payments", { params })).data,
  // Trang khách cần mảng. shortcut: chỉ lấy 100 giao dịch mới nhất
  getAll: async (params) => (await api.get("/payments", { params: { ...params, size: 100 } })).data.content,
  simulate: async (id, customerId, success) =>
    (await api.post(`/payments/${id}/simulate`, null, { params: { customerId, success } })).data,
  confirm: async (id, note) => (await api.patch(`/payments/${id}/confirm`, { note })).data,
  stats: async () => (await api.get("/payments/stats")).data,

  // params: { orderId, customerId, status }
  refunds: async (params) => (await api.get("/refunds", { params })).data,
  completeRefund: async (id) => (await api.patch(`/refunds/${id}/complete`)).data,
};
