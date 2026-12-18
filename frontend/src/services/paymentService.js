import { paymentApi } from "./api";

export const paymentService = {
  // Số tiền và phương thức Payment lấy từ đơn; khách chỉ gửi orderId + customerId
  create: async (orderId, customerId) => (await paymentApi.post("/payments", { orderId, customerId })).data,
  // params: { orderId, customerId, status, method, q (mã giao dịch), from, to, page, size } => PageResponse
  search: async (params) => (await paymentApi.get("/payments", { params })).data,
  // Trang khách cần mảng. shortcut: chỉ lấy 100 giao dịch mới nhất
  getAll: async (params) => (await paymentApi.get("/payments", { params: { ...params, size: 100 } })).data.content,
  simulate: async (id, customerId, success) =>
    (await paymentApi.post(`/payments/${id}/simulate`, null, { params: { customerId, success } })).data,
  confirm: async (id, note) => (await paymentApi.patch(`/payments/${id}/confirm`, { note })).data,
  stats: async () => (await paymentApi.get("/payments/stats")).data,

  // params: { orderId, customerId, status }
  refunds: async (params) => (await paymentApi.get("/refunds", { params })).data,
  completeRefund: async (id) => (await paymentApi.patch(`/refunds/${id}/complete`)).data,
};
