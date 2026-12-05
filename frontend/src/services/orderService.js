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
  remove: async (id) => orderApi.delete(`/orders/${id}`),
};
