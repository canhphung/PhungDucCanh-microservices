package com.phcanh.orderservice.entity;

/**
 * Trạng thái đơn hàng.
 * PENDING   : chờ xác nhận
 * CONFIRMED : đã xác nhận
 * SHIPPING  : đang giao
 * COMPLETED : hoàn thành
 * CANCELLED : đã hủy
 * RETURNED  : khách đã trả lại toàn bộ sản phẩm (Return Service báo qua /returns)
 */
public enum OrderStatus {
    PENDING, CONFIRMED, SHIPPING, COMPLETED, CANCELLED, RETURNED
}
