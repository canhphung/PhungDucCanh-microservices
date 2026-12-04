package com.phcanh.orderservice.entity;

/**
 * Trạng thái đơn hàng.
 * PENDING   : chờ xác nhận
 * CONFIRMED : đã xác nhận
 * SHIPPING  : đang giao
 * COMPLETED : hoàn thành
 * CANCELLED : đã hủy
 */
public enum OrderStatus {
    PENDING, CONFIRMED, SHIPPING, COMPLETED, CANCELLED
}
