package com.phcanh.orderservice.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Payment báo đơn đã thanh toán online. */
public record OrderPaidRequest(
        @NotNull(message = "paymentId không được để trống") Long paymentId,
        @NotNull(message = "Số tiền không được để trống") BigDecimal amount
) {}
