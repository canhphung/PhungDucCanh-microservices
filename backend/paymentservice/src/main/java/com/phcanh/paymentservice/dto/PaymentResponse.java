package com.phcanh.paymentservice.dto;

import com.phcanh.paymentservice.entity.Payment;
import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PaymentResponse(Long id, Long orderId, Long customerId, PaymentMethod method,
                              PaymentStatus status, BigDecimal amount, BigDecimal refundedAmount, String transactionCode,
                              LocalDateTime expiresAt, LocalDateTime paidAt, String note, LocalDateTime createdAt,
                              List<RefundResponse> refunds) {

    public static PaymentResponse from(Payment p, List<RefundResponse> refunds) {
        return new PaymentResponse(p.getId(), p.getOrderId(), p.getCustomerId(), p.getMethod(), p.getStatus(),
                p.getAmount(), p.getRefundedAmount(), p.getTransactionCode(), p.getExpiresAt(), p.getPaidAt(),
                p.getNote(), p.getCreatedAt(), refunds);
    }
}
