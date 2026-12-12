package com.phcanh.productservice.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dữ liệu trả về cho client: mẫu giày kèm tên loại, thương hiệu, ảnh, các biến thể size/màu và điểm đánh giá.
 */
public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Boolean active,
        Long categoryId,
        String categoryName,
        Long brandId,
        String brandName,
        List<Image> images,
        List<VariantResponse> variants,
        Double averageRating, // null = chưa có đánh giá
        Long reviewCount
) {
    public record Image(Long id, String imageUrl) {}
}
