package com.phcanh.orderservice.messaging;

import com.phcanh.orderservice.client.InventoryClient;
import com.phcanh.orderservice.config.RabbitMQConfig;
import com.phcanh.orderservice.dto.OrderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

/**
 * Báo Inventory xuất kho / trả kho qua RabbitMQ thay vì gọi REST và chờ.
 * Chỉ gửi SAU KHI transaction của đơn commit: đơn rollback thì không có message "ma".
 */
@Component
public class OrderEventProducer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventProducer.class);

    private final RabbitTemplate rabbitTemplate;
    private final InventoryClient inventoryClient;

    public OrderEventProducer(RabbitTemplate rabbitTemplate, InventoryClient inventoryClient) {
        this.rabbitTemplate = rabbitTemplate;
        this.inventoryClient = inventoryClient;
    }

    public void shipping(Long orderId) {
        afterCommit(new OrderEvent(orderId, "SHIPPING", null, LocalDateTime.now()), RabbitMQConfig.RK_SHIPPING);
    }

    public void cancelled(Long orderId, String reason) {
        afterCommit(new OrderEvent(orderId, "CANCELLED", reason, LocalDateTime.now()), RabbitMQConfig.RK_CANCELLED);
    }

    private void afterCommit(OrderEvent event, String routingKey) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                send(event, routingKey);
            }
        });
    }

    private void send(OrderEvent event, String routingKey) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.ORDER_EXCHANGE, routingKey, event);
            log.info("Đã gửi {} cho đơn #{}", routingKey, event.orderId());
        } catch (AmqpException brokerDown) {
            // RabbitMQ không kết nối được: gọi thẳng Inventory (đồng bộ) để hàng không bị giữ mãi.
            // shortcut: cả RabbitMQ và Inventory cùng lỗi thì đơn hủy: bấm hủy lại; đơn giao: gọi tay
            // POST /api/reservations/ORDER/{id}/commit bên Inventory. Dùng Outbox table nếu cần chắc chắn
            log.warn("Không gửi được RabbitMQ ({}), gọi Inventory qua REST", brokerDown.getMessage());
            try {
                if ("SHIPPING".equals(event.eventType())) inventoryClient.commit(event.orderId());
                else inventoryClient.release(event.orderId());
            } catch (RuntimeException e) {
                log.error("Inventory cũng lỗi, đơn #{} chưa {} được", event.orderId(), event.eventType(), e);
            }
        }
    }
}
