package com.phcanh.inventoryservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockItem(
        @NotNull(message = "Thiếu variantId") @Positive(message = "variantId phải > 0") Long variantId,
        @NotNull(message = "Thiếu số lượng") @Min(value = 1, message = "Số lượng phải >= 1")
        @Max(value = 10000, message = "Số lượng tối đa 10000") Integer quantity
) {}
