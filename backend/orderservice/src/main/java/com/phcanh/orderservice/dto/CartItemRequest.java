package com.phcanh.orderservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CartItemRequest(

        @NotNull(message = "productId không được để trống")
        @Positive(message = "productId không hợp lệ")
        Long productId,

        @NotNull(message = "variantId không được để trống")
        @Positive(message = "variantId không hợp lệ")
        Long variantId,

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 1, message = "Số lượng phải lớn hơn 0")
        @Max(value = 100, message = "Số lượng tối đa 100")
        Integer quantity
) {}
