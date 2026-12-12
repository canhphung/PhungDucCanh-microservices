package com.phcanh.paymentservice.entity;

/** FAILED, EXPIRED, CANCELLED, REFUNDED là trạng thái cuối (riêng EXPIRED -> PAID cho chuyển khoản về muộn). */
public enum PaymentStatus {
    PENDING, PAID, FAILED, EXPIRED, CANCELLED, REFUNDED
}
