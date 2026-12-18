package com.phcanh.paymentservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Số tiền và phương thức lấy từ đơn bên Order, client không gửi. */
public record PaymentRequest(
        @NotNull(message = "orderId không được để trống") @Positive(message = "orderId phải lớn hơn 0") Long orderId,
        @NotNull(message = "customerId không được để trống") @Positive(message = "customerId phải lớn hơn 0") Long customerId   // shortcut: JWT sau
) {}
