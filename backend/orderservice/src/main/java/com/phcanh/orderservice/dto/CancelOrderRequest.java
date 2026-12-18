package com.phcanh.orderservice.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Hủy đơn. customerId có giá trị = khách tự hủy (chỉ đơn PENDING của chính mình);
 * null = Admin hủy (PENDING hoặc CONFIRMED). shortcut: customerId thay bằng JWT sau.
 */
public record CancelOrderRequest(
        @Positive(message = "customerId không hợp lệ") Long customerId,
        @Size(max = 255, message = "Lý do tối đa 255 ký tự") String reason
) {}
