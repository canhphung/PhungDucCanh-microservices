package com.phcanh.promotionservice.dto;

import java.math.BigDecimal;

/** appliedCount: số đơn đang dùng mã; releasedCount: số đơn đã hủy (trả lượt). */
public record VoucherStatsResponse(Long voucherId, String code, String name, Integer usageLimit,
                                   Long appliedCount, Long releasedCount,
                                   BigDecimal totalDiscount, BigDecimal totalOrderAmount) {}
