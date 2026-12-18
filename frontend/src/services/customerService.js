import { customerApi } from "./api";

export const customerService = {
  // params: { keyword, status: ACTIVE|LOCKED, page, size } => PageResponse { content, page, size, totalElements, totalPages }
  search: async (params) => (await customerApi.get("/customers", { params })).data,
  updateStatus: async (id, status) => (await customerApi.patch(`/customers/${id}/status`, null, { params: { status } })).data,
  getAddresses: async (customerId) => (await customerApi.get(`/customers/${customerId}/addresses`)).data,
};
