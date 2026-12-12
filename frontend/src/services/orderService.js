import { orderApi } from "./api";

export const orderService = {
  create: async (data) => {
    const response = await orderApi.post("/orders", data);
    return response.data;
  },

  // params: { customerId, status } (không bắt buộc)
  getAll: async (params) => (await orderApi.get("/orders", { params })).data,
  getById: async (id) => (await orderApi.get(`/orders/${id}`)).data,
  updateStatus: async (id, status) =>
    (await orderApi.patch(`/orders/${id}/status`, null, { params: { status } })).data,
  // data: { customerId (khách tự hủy), reason }; Admin hủy thì bỏ customerId. Hàng giữ được trả về kho
  cancel: async (id, data) => (await orderApi.post(`/orders/${id}/cancel`, data ?? {})).data,
  remove: async (id) => orderApi.delete(`/orders/${id}`),
  // params: { from, to } dạng yyyy-MM-dd (không bắt buộc)
  stats: async (params) => (await orderApi.get("/orders/stats", { params })).data,
  // [{ productId, sold }] mẫu bán chạy, chỉ tính đơn đã giao
  topProducts: async (limit = 8) => (await orderApi.get("/orders/top-products", { params: { limit } })).data,
};
