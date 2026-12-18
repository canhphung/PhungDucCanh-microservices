import { customerApi } from "./api";

export const customerService = {
  // params: { keyword, status: ACTIVE|LOCKED, page, size } => PageResponse { content, page, size, totalElements, totalPages }
  search: async (params) => (await customerApi.get("/customers", { params })).data,
  updateStatus: async (id, status) => (await customerApi.patch(`/customers/${id}/status`, null, { params: { status } })).data,
  getById: async (id) => (await customerApi.get(`/customers/${id}`)).data,
  // data: { fullName, phone, gender, dateOfBirth, preferredSize, footLengthCm }
  update: async (id, data) => (await customerApi.put(`/customers/${id}`, data)).data,

  // Sổ địa chỉ (mặc định đứng đầu). data: { receiverName, receiverPhone, addressLine, ward, district, province, isDefault }
  getAddresses: async (customerId) => (await customerApi.get(`/customers/${customerId}/addresses`)).data,
  addAddress: async (customerId, data) => (await customerApi.post(`/customers/${customerId}/addresses`, data)).data,
  updateAddress: async (customerId, id, data) => (await customerApi.put(`/customers/${customerId}/addresses/${id}`, data)).data,
  setDefaultAddress: async (customerId, id) => (await customerApi.patch(`/customers/${customerId}/addresses/${id}/default`)).data,
  removeAddress: async (customerId, id) => customerApi.delete(`/customers/${customerId}/addresses/${id}`),
};
