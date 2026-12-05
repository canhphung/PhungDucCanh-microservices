const vnd = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

export const formatPrice = (value) => vnd.format(Number(value));
