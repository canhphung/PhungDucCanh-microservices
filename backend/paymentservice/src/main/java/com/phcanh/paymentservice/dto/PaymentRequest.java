package com.phcanh.paymentservice.dto;

import jakarta.validation.constraints.NotNull;

/** Số tiền và phương thức lấy từ đơn bên Order, client không gửi. */
public record PaymentRequest(
        @NotNull(message = "orderId không được để trống") Long orderId,
        @NotNull(message = "customerId không được để trống") Long customerId   // shortcut: JWT sau
) {}
