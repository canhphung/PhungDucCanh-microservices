package com.phcanh.inventoryservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

/** Message từ Order (JSON). Field thừa bị bỏ qua. */
public record OrderEvent(
        @NotNull(message = "Thiếu mã đơn hàng") @Positive(message = "Mã đơn hàng không hợp lệ") Long orderId,
        @NotNull(message = "Thiếu loại sự kiện")
        @Pattern(regexp = "SHIPPING|CANCELLED", message = "Loại sự kiện phải là SHIPPING hoặc CANCELLED") String eventType,
        String reason,
        LocalDateTime occurredAt
) {}
