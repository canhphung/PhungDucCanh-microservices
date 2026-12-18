package com.phcanh.orderservice.dto;

import java.time.LocalDateTime;

/**
 * Message sự kiện đơn qua RabbitMQ (JSON). eventType: CREATED = đặt hàng, SHIPPING = xuất kho, CANCELLED = trả hàng đang giữ.
 * Inventory nhận SHIPPING/CANCELLED, Customer nhận cả 3 để gửi thông báo cho khách (customerId).
 */
public record OrderEvent(Long orderId, Long customerId, String eventType, String reason, LocalDateTime occurredAt) {}
