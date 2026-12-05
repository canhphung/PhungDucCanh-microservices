package com.phcanh.orderservice.dto;

import com.phcanh.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        String shippingAddress,
        String note,
        LocalDateTime createdAt,
        List<Item> items
) {
    // Tên, size, màu, đơn giá là bản chụp tại thời điểm mua
    public record Item(
            Long id,
            Long productId,
            Long variantId,
            String productName,
            String size,
            String color,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal amount
    ) {}
}
