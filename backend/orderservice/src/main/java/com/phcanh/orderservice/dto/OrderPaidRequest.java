package com.phcanh.orderservice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Payment báo đơn đã thanh toán online. */
public record OrderPaidRequest(
        @NotNull(message = "paymentId không được để trống") @Positive(message = "paymentId không hợp lệ") Long paymentId,
        // Cột total_amount NUMERIC(15,2)
        @NotNull(message = "Số tiền không được để trống")
        @Positive(message = "Số tiền phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Số tiền không hợp lệ") BigDecimal amount
) {}
