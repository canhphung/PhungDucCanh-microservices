package com.phcanh.productservice.dto;

import jakarta.validation.constraints.Digits;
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

        @Size(max = 5000, message = "Mô tả tối đa 5000 ký tự")
        String description,

        @NotNull(message = "Giá không được để trống")
        @Positive(message = "Giá phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Giá tối đa 13 chữ số, 2 số lẻ")
        BigDecimal price,

        Boolean active,

        @Positive(message = "categoryId phải lớn hơn 0")
        Long categoryId,

        @Positive(message = "brandId phải lớn hơn 0")
        Long brandId
) {}
