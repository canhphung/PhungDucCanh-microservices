package com.phcanh.orderservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Lab 04 mục 14: nội dung Email xác nhận, gửi qua RabbitMQ dạng JSON. */
public record EmailMessage(
        @NotNull(message = "Thiếu mã đơn hàng") Long orderId,
        @NotBlank(message = "Thiếu tên khách hàng") String customerName,
        @NotBlank(message = "Thiếu email") @Email(message = "Email không hợp lệ") String email,
        @NotNull(message = "Thiếu tổng tiền") @Positive(message = "Tổng tiền phải lớn hơn 0") BigDecimal totalAmount
) {}
