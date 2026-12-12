package com.phcanh.orderservice.dto;

import java.math.BigDecimal;

/**
 * Biến thể size/màu nhận về từ Product Service (GET /api/variants?ids=, GET /api/variants/{id}).
 * Chỉ khai báo các field Order Service cần; field thừa trong JSON được bỏ qua.
 */
public record VariantResponse(
        Long id,
        Long productId,
        String productName,
        Long brandId,      // Promotion dùng để xét phạm vi mã
        Long categoryId,
        String size,
        String color,
        BigDecimal finalPrice,
        Boolean active,
        Boolean productActive // mẫu giày còn bán
) {}
