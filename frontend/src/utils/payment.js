export const PAYMENT_METHOD = {
  COD: "Thanh toán khi nhận hàng",
  BANK_TRANSFER: "Chuyển khoản ngân hàng",
  E_WALLET: "Ví điện tử",
};

export const PAYMENT_STATUS = {
  PENDING: "Chờ thanh toán",
  PAID: "Đã thanh toán",
  FAILED: "Thất bại",
  EXPIRED: "Hết hạn",
  CANCELLED: "Đã hủy",
  REFUNDED: "Đã hoàn tiền",
};

// Đơn online còn chờ tiền thì khách vào trang thanh toán
export const needsPayment = (order) => order.status === "PENDING" && order.paymentMethod !== "COD";
