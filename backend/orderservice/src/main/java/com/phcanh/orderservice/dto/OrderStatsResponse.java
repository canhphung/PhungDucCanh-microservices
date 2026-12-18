package com.phcanh.orderservice.dto;

import com.phcanh.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * revenue, revenueByDay, topVariants: đơn COMPLETED theo ngày giao thành công.
 * countByStatus: mọi đơn theo ngày tạo, đủ các trạng thái (0 nếu không có).
 * pairsSold: tổng số đôi của mọi đơn đã giao từ trước tới nay (không theo from/to), dùng tính tỉ lệ đổi/trả.
 */
public record OrderStatsResponse(BigDecimal revenue, List<DailyRevenue> revenueByDay,
                                 Map<OrderStatus, Long> countByStatus, List<TopVariant> topVariants,
                                 long pairsSold) {

    public record DailyRevenue(LocalDate date, BigDecimal revenue, long orders) {}

    public record TopVariant(Long variantId, String productName, String size, String color, Long sold) {}
}
