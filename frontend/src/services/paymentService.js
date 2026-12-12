import { paymentApi } from "./api";

export const paymentService = {
  // Số tiền và phương thức Payment lấy từ đơn; khách chỉ gửi orderId + customerId
  create: async (orderId, customerId) => (await paymentApi.post("/payments", { orderId, customerId })).data,
  // params: { orderId, customerId, status, method } (không bắt buộc)
  getAll: async (params) => (await paymentApi.get("/payments", { params })).data,
  simulate: async (id, customerId, success) =>
    (await paymentApi.post(`/payments/${id}/simulate`, null, { params: { customerId, success } })).data,
  confirm: async (id, note) => (await paymentApi.patch(`/payments/${id}/confirm`, { note })).data,
  stats: async () => (await paymentApi.get("/payments/stats")).data,

  // params: { orderId, customerId, status }
  refunds: async (params) => (await paymentApi.get("/refunds", { params })).data,
  completeRefund: async (id) => (await paymentApi.patch(`/refunds/${id}/complete`)).data,
};
