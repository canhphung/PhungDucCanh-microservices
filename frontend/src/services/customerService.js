import { customerApi } from "./api";

export const customerService = {
  getAddresses: async (customerId) => (await customerApi.get(`/customers/${customerId}/addresses`)).data,
};
