package com.phcanh.returnservice.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Tính tiền hoàn cho yêu cầu trả hàng. Giảm giá của voucher được chia theo tỷ lệ tiền hàng. */
public final class RefundCalculator {

    private RefundCalculator() {}

    /** returnedValue × totalAmount / orderItemsAmount, làm tròn HALF_UP tới đồng. */
    public static BigDecimal proportional(BigDecimal returnedValue, BigDecimal orderItemsAmount, BigDecimal totalAmount) {
        if (orderItemsAmount.signum() == 0) return BigDecimal.ZERO;
        return returnedValue.multiply(totalAmount).divide(orderItemsAmount, 0, RoundingMode.HALF_UP);
    }

    /** Lần trả cuối (trả hết đơn) hoàn phần còn lại, để tổng hoàn không lệch khỏi số tiền đã trả vì làm tròn. */
    public static BigDecimal atApprove(BigDecimal returnedValue, BigDecimal orderItemsAmount, BigDecimal totalAmount,
                                       boolean lastReturn, BigDecimal refundedBefore) {
        BigDecimal amount = lastReturn
                ? totalAmount.subtract(refundedBefore).setScale(0, RoundingMode.HALF_UP)
                : proportional(returnedValue, orderItemsAmount, totalAmount);
        return amount.max(BigDecimal.ZERO);
    }
}
