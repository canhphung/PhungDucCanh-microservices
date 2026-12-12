export const RETURN_TYPE = { EXCHANGE: "Đổi size", RETURN: "Trả hàng" };

export const RETURN_STATUS = {
  PENDING: "Chờ gửi hàng",
  RECEIVED: "Đã nhận hàng",
  APPROVED: "Đã duyệt",
  REJECTED: "Từ chối",
  CANCELLED: "Đã hủy",
};

/** Hạn đổi/trả 7 ngày kể từ khi giao thành công (Return Service kiểm tra lại). */
export const RETURN_DAYS = 7;
export const canRequestReturn = (order) =>
  order.status === "COMPLETED" && order.completedAt &&
  Date.now() - new Date(order.completedAt).getTime() <= RETURN_DAYS * 24 * 3600 * 1000;
