package com.phcanh.productservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Dữ liệu client gửi lên khi thêm/sửa mẫu giày.
 * Category và Brand chỉ gửi id; Service tự tìm lại trong DB.
 */
public record ProductRequest(

        @NotBlank(message = "Tên mẫu giày không được để trống")
        @Size(max = 200, message = "Tên mẫu giày tối đa 200 ký tự")
        String name,

        String description,

        @NotNull(message = "Giá không được để trống")
        @Positive(message = "Giá phải lớn hơn 0")
        BigDecimal price,

        Boolean active,

        Long categoryId,

        Long brandId
) {}
