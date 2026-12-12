package com.phcanh.paymentservice.dto;

import com.phcanh.paymentservice.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Phần OrderResponse mà Payment cần. Field thừa trong JSON được bỏ qua. */
public record OrderSummary(Long id, Long customerId, String status, BigDecimal totalAmount,
                           PaymentMethod paymentMethod, LocalDateTime createdAt,
                           LocalDateTime paidAt) {}
