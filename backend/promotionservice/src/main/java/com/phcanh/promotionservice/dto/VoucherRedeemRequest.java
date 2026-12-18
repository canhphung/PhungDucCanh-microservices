package com.phcanh.promotionservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Order gọi sau khi lưu đơn PENDING; đơn giá trong items do Order lấy từ Product. */
public record VoucherRedeemRequest(
        @NotBlank(message = "Vui lòng nhập mã giảm giá") @Size(max = 30, message = "Mã tối đa 30 ký tự") String code,
        @NotNull(message = "customerId không được để trống") @Positive(message = "customerId phải lớn hơn 0") Long customerId,
        @NotNull(message = "orderId không được để trống") @Positive(message = "orderId phải lớn hơn 0") Long orderId,
        @NotEmpty(message = "Đơn hàng phải có sản phẩm") @Size(max = 100, message = "Đơn hàng tối đa 100 dòng") List<@NotNull @Valid VoucherLine> items
) {}
