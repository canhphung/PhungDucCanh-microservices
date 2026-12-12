package com.phcanh.promotionservice.dto;

import com.phcanh.promotionservice.entity.UsageStatus;
import com.phcanh.promotionservice.entity.VoucherUsage;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VoucherUsageResponse(Long id, Long voucherId, String code, Long customerId, Long orderId,
                                   BigDecimal orderAmount, BigDecimal discountAmount, UsageStatus status,
                                   LocalDateTime usedAt, LocalDateTime releasedAt) {

    public static VoucherUsageResponse from(VoucherUsage u) {
        return new VoucherUsageResponse(u.getId(), u.getVoucher().getId(), u.getVoucher().getCode(), u.getCustomerId(),
                u.getOrderId(), u.getOrderAmount(), u.getDiscountAmount(), u.getStatus(), u.getUsedAt(), u.getReleasedAt());
    }
}
