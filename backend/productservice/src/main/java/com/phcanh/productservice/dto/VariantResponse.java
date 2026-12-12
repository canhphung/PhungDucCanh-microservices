package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.ProductVariant;

import java.math.BigDecimal;

/**
 * Biến thể size/màu trả về cho client, Order và Inventory Service.
 * price: giá riêng (null = dùng giá mẫu giày); finalPrice: giá bán thực tế.
 * Tồn kho nằm ở Inventory Service, không có ở đây.
 */
public record VariantResponse(
        Long id,
        Long productId,
        String productName,
        Long brandId,
        Long categoryId,
        String size,
        String color,
        String sku,
        BigDecimal price,
        BigDecimal finalPrice,
        Boolean active,
        Boolean productActive
) {
    // Dùng chung cho ProductService và ProductVariantService
    public static VariantResponse from(ProductVariant v) {
        return new VariantResponse(
                v.getId(),
                v.getProduct().getId(),
                v.getProduct().getName(),
                v.getProduct().getBrand() != null ? v.getProduct().getBrand().getId() : null,
                v.getProduct().getCategory() != null ? v.getProduct().getCategory().getId() : null,
                v.getSize(),
                v.getColor(),
                v.getSku(),
                v.getPrice(),
                v.getFinalPrice(),
                v.getActive(),
                v.getProduct().getActive()
        );
    }
}
