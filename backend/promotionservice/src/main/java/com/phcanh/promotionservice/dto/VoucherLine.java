package com.phcanh.promotionservice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** 1 dòng hàng: lineTotal = đơn giá × số lượng. brandId/categoryId bên gọi lấy từ Product. */
public record VoucherLine(
        @NotNull(message = "Thiếu variantId") @Positive(message = "variantId phải lớn hơn 0") Long variantId,
        @Positive(message = "brandId phải lớn hơn 0") Long brandId,
        @Positive(message = "categoryId phải lớn hơn 0") Long categoryId,
        @NotNull(message = "Thiếu thành tiền") @PositiveOrZero(message = "Thành tiền phải >= 0")
        @Digits(integer = 10, fraction = 2, message = "Thành tiền tối đa 10 chữ số phần nguyên, 2 chữ số thập phân") BigDecimal lineTotal
) {}
