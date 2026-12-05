package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.ProductVariant;

import java.math.BigDecimal;

/**
 * Biến thể size/màu trả về cho client và Order Service.
 * price: giá riêng (null = dùng giá mẫu giày); finalPrice: giá bán thực tế.
 */
public record VariantResponse(
        Long id,
        Long productId,
        String productName,
        String size,
        String color,
        String sku,
        BigDecimal price,
        BigDecimal finalPrice,
        Integer quantity,
        Boolean active
) {
    // Dùng chung cho ProductService và ProductVariantService
    public static VariantResponse from(ProductVariant v) {
        return new VariantResponse(
                v.getId(),
                v.getProduct().getId(),
                v.getProduct().getName(),
                v.getSize(),
                v.getColor(),
                v.getSku(),
                v.getPrice(),
                v.getFinalPrice(),
                v.getQuantity(),
                v.getActive()
        );
    }
}
