package com.phcanh.promotionservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record VoucherValidateRequest(
        @NotBlank(message = "Vui lòng nhập mã giảm giá") String code,
        @NotNull(message = "customerId không được để trống") Long customerId,   // shortcut: JWT sau
        @NotEmpty(message = "Đơn hàng phải có sản phẩm") List<@NotNull @Valid VoucherLine> items
) {}
