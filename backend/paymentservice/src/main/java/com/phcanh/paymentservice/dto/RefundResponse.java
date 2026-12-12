package com.phcanh.paymentservice.dto;

import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.Refund;
import com.phcanh.paymentservice.entity.RefundSource;
import com.phcanh.paymentservice.entity.RefundStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RefundResponse(Long id, Long paymentId, Long orderId, Long customerId, PaymentMethod method,
                             Long returnRequestId, RefundSource source, BigDecimal amount, String reason,
                             RefundStatus status, LocalDateTime createdAt, LocalDateTime completedAt) {

    public static RefundResponse from(Refund r) {
        return new RefundResponse(r.getId(), r.getPayment().getId(), r.getOrderId(), r.getPayment().getCustomerId(),
                r.getPayment().getMethod(), r.getReturnRequestId(), r.getSource(), r.getAmount(), r.getReason(),
                r.getStatus(), r.getCreatedAt(), r.getCompletedAt());
    }
}
