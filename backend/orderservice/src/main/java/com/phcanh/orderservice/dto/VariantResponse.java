package com.phcanh.orderservice.dto;

import java.math.BigDecimal;

/**
 * Biến thể size/màu nhận về từ Product Service (GET /api/variants/{id}).
 * Chỉ khai báo các field Order Service cần; field thừa trong JSON được bỏ qua.
 */
public record VariantResponse(
        Long id,
        Long productId,
        String productName,
        String size,
        String color,
        BigDecimal finalPrice,
        Integer quantity,
        Boolean active
) {}
