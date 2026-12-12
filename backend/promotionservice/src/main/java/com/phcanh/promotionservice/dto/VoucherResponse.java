package com.phcanh.promotionservice.dto;

import com.phcanh.promotionservice.entity.DiscountType;
import com.phcanh.promotionservice.entity.Voucher;
import com.phcanh.promotionservice.entity.VoucherStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** state: UPCOMING / RUNNING / EXPIRED / EXHAUSTED / INACTIVE, tính lúc trả về. */
public record VoucherResponse(Long id, String code, String name, String description,
                              DiscountType discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount,
                              BigDecimal minOrderAmount, Long brandId, Long categoryId,
                              LocalDateTime startAt, LocalDateTime endAt, Integer usageLimit,
                              Integer usageLimitPerCustomer, Integer usedCount, VoucherStatus status, String state) {

    public static VoucherResponse from(Voucher v, LocalDateTime now) {
        return new VoucherResponse(v.getId(), v.getCode(), v.getName(), v.getDescription(), v.getDiscountType(),
                v.getDiscountValue(), v.getMaxDiscountAmount(), v.getMinOrderAmount(), v.getBrandId(), v.getCategoryId(),
                v.getStartAt(), v.getEndAt(), v.getUsageLimit(), v.getUsageLimitPerCustomer(), v.getUsedCount(),
                v.getStatus(), v.getState(now));
    }
}
