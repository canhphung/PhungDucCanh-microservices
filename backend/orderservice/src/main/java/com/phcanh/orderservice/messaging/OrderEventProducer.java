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
 * Báo Inventory xuất kho / trả kho qua RabbitMQ thay vì gọi REST và chờ; Customer nhận cùng sự kiện để thông báo khách.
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

    /** Đặt hàng: chỉ để Customer gửi thông báo, Inventory không nhận (đã giữ hàng qua REST). */
    public void created(Long orderId, Long customerId) {
        afterCommit(new OrderEvent(orderId, customerId, "CREATED", null, LocalDateTime.now()), RabbitMQConfig.RK_CREATED);
    }

    public void shipping(Long orderId, Long customerId) {
        afterCommit(new OrderEvent(orderId, customerId, "SHIPPING", null, LocalDateTime.now()), RabbitMQConfig.RK_SHIPPING);
    }

    public void cancelled(Long orderId, Long customerId, String reason) {
        afterCommit(new OrderEvent(orderId, customerId, "CANCELLED", reason, LocalDateTime.now()), RabbitMQConfig.RK_CANCELLED);
    }

    /**
     * Nhắc thanh toán: gửi ngay trong transaction (không chờ commit) để RabbitMQ lỗi thì ném AmqpException,
     * transaction rollback cờ đã nhắc và phút sau job thử lại. Commit lỗi sau khi gửi => Customer chống trùng.
     */
    public void paymentReminder(Long orderId, Long customerId) {
        OrderEvent event = new OrderEvent(orderId, customerId, "PAYMENT_REMINDER", null, LocalDateTime.now());
        rabbitTemplate.convertAndSend(RabbitMQConfig.ORDER_EXCHANGE, RabbitMQConfig.RK_PAYMENT_REMINDER, event);
        log.info("Đã gửi {} cho đơn #{}", RabbitMQConfig.RK_PAYMENT_REMINDER, orderId);
    }

    private void afterCommit(OrderEvent event, String routingKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            send(event, routingKey); // không có transaction: gửi luôn
            return;
        }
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
            if ("CREATED".equals(event.eventType())) {
                // Thông báo đặt hàng chỉ là best-effort, không có đường REST dự phòng
                log.warn("Không gửi được thông báo đặt hàng đơn #{} ({})", event.orderId(), brokerDown.getMessage());
                return;
            }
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
