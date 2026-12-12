package com.phcanh.paymentservice.dto;

import com.phcanh.paymentservice.entity.PaymentMethod;

import java.math.BigDecimal;

/** paidAmount: tiền đã thu (theo paid_at); refundedAmount: tiền hoàn đã ghi nhận (theo ngày tạo yêu cầu hoàn). */
public record PaymentStatsResponse(PaymentMethod method, long paidCount, BigDecimal paidAmount, BigDecimal refundedAmount) {}
