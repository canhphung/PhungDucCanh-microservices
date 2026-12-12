package com.phcanh.promotionservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** 1 dòng hàng: lineTotal = đơn giá × số lượng. brandId/categoryId bên gọi lấy từ Product. */
public record VoucherLine(
        @NotNull(message = "Thiếu variantId") Long variantId,
        Long brandId,
        Long categoryId,
        @NotNull(message = "Thiếu thành tiền") @PositiveOrZero(message = "Thành tiền phải >= 0") BigDecimal lineTotal
) {}
