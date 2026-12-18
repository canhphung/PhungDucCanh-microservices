package com.phcanh.orderservice.dto;

import java.time.LocalDateTime;

/**
 * Message sự kiện đơn qua RabbitMQ (JSON). eventType: CREATED = đặt hàng, SHIPPING = xuất kho, CANCELLED = trả hàng đang giữ,
 * PAYMENT_REMINDER = nhắc thanh toán. Inventory nhận SHIPPING/CANCELLED, Customer nhận tất cả để gửi thông báo cho khách (customerId).
 */
public record OrderEvent(Long orderId, Long customerId, String eventType, String reason, LocalDateTime occurredAt) {}
