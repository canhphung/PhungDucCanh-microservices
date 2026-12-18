import { inventoryApi } from "./api";

// axios gửi mảng dạng variantIds=1&variantIds=2, Spring nhận được List<Long>
const repeat = { paramsSerializer: { indexes: null } };

export const inventoryService = {
  // [{ variantId, available, level }]; biến thể chưa nhập kho trả available = 0
  availability: async (variantIds) =>
    (await inventoryApi.get("/stocks/availability", { params: { variantIds }, ...repeat })).data,
  // params: { productId, lowStock } (không bắt buộc)
  getAll: async (params) => (await inventoryApi.get("/stocks", { params })).data,
  importStock: async (data) => (await inventoryApi.post("/stocks/import", data)).data,
  exportStock: async (data) => (await inventoryApi.post("/stocks/export", data)).data,
  setThreshold: async (variantId, value) =>
    (await inventoryApi.patch(`/stocks/${variantId}/threshold`, null, { params: { value } })).data,
  // params: { variantId, type, from, to, page, size } => PageResponse { content, page, size, totalElements, totalPages }
  transactions: async (params) => (await inventoryApi.get("/stocks/transactions", { params })).data,
};
