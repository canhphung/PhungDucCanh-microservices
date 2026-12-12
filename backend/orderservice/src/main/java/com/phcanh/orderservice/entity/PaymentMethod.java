package com.phcanh.orderservice.entity;

/** COD: trả tiền khi nhận hàng. BANK_TRANSFER: chuyển khoản (hạn 24h). E_WALLET: ví điện tử (hạn 15 phút). */
public enum PaymentMethod {
    COD, BANK_TRANSFER, E_WALLET
}
