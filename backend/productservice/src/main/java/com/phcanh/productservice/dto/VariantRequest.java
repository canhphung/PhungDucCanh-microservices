package com.phcanh.productservice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Thêm/sửa biến thể size/màu. price để trống = dùng giá của mẫu giày. */
public record VariantRequest(

        @NotBlank(message = "Size không được để trống")
        @Size(max = 10, message = "Size tối đa 10 ký tự")
        String size,

        @NotBlank(message = "Màu không được để trống")
        @Size(max = 50, message = "Màu tối đa 50 ký tự")
        String color,

        @NotBlank(message = "SKU không được để trống")
        @Size(max = 50, message = "SKU tối đa 50 ký tự")
        String sku,

        @Positive(message = "Giá phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Giá tối đa 13 chữ số, 2 số lẻ")
        BigDecimal price,

        Boolean active
) {}
