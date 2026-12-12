package com.phcanh.orderservice.dto;

import com.phcanh.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * revenue, revenueByDay, topVariants: đơn COMPLETED theo ngày giao thành công.
 * countByStatus: mọi đơn theo ngày tạo, đủ các trạng thái (0 nếu không có).
 */
public record OrderStatsResponse(BigDecimal revenue, List<DailyRevenue> revenueByDay,
                                 Map<OrderStatus, Long> countByStatus, List<TopVariant> topVariants) {

    public record DailyRevenue(LocalDate date, BigDecimal revenue, long orders) {}

    public record TopVariant(Long variantId, String productName, String size, String color, Long sold) {}
}
