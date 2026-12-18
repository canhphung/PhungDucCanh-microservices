package com.phcanh.customerservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

/** Message sự kiện đơn từ Order (JSON). Field thừa bị bỏ qua. */
public record OrderEvent(
        @NotNull(message = "Thiếu mã đơn hàng") @Positive(message = "Mã đơn hàng không hợp lệ") Long orderId,
        @NotNull(message = "Thiếu mã khách hàng") @Positive(message = "Mã khách hàng không hợp lệ") Long customerId,
        @NotNull(message = "Thiếu loại sự kiện")
        @Pattern(regexp = "CREATED|SHIPPING|CANCELLED|PAYMENT_REMINDER", message = "Loại sự kiện phải là CREATED, SHIPPING, CANCELLED hoặc PAYMENT_REMINDER") String eventType,
        String reason,
        LocalDateTime occurredAt
) {}
