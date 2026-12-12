package com.phcanh.promotionservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Order gọi sau khi lưu đơn PENDING; đơn giá trong items do Order lấy từ Product. */
public record VoucherRedeemRequest(
        @NotBlank(message = "Vui lòng nhập mã giảm giá") String code,
        @NotNull(message = "customerId không được để trống") Long customerId,
        @NotNull(message = "orderId không được để trống") Long orderId,
        @NotEmpty(message = "Đơn hàng phải có sản phẩm") List<@NotNull @Valid VoucherLine> items
) {}
