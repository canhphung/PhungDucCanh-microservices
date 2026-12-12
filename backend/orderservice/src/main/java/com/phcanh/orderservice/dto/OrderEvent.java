package com.phcanh.orderservice.dto;

import java.time.LocalDateTime;

/** Message gửi Inventory qua RabbitMQ (JSON). eventType: SHIPPING = xuất kho, CANCELLED = trả hàng đang giữ. */
public record OrderEvent(Long orderId, String eventType, String reason, LocalDateTime occurredAt) {}
