package com.phcanh.inventoryservice.messaging;

import com.phcanh.inventoryservice.config.RabbitMQConfig;
import com.phcanh.inventoryservice.dto.OrderEvent;
import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.exception.ConflictException;
import com.phcanh.inventoryservice.exception.ResourceNotFoundException;
import com.phcanh.inventoryservice.service.ReservationService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Nhận sự kiện đơn hàng từ Order và cập nhật tồn kho.
 * commit/release idempotent theo orderId nên message đến 2 lần (Order gửi lại, RabbitMQ giao lại) vẫn an toàn.
 */
@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final ReservationService reservationService;
    private final Validator validator;

    public OrderEventConsumer(ReservationService reservationService, Validator validator) {
        this.reservationService = reservationService;
        this.validator = validator;
    }

    @RabbitListener(queues = RabbitMQConfig.INVENTORY_QUEUE)
    public void receive(OrderEvent event) {
        log.info("Nhận sự kiện đơn hàng #{} {}", event.orderId(), event.eventType());
        Set<ConstraintViolation<OrderEvent>> errors = validator.validate(event);
        if (!errors.isEmpty()) {
            String message = errors.stream().map(ConstraintViolation::getMessage).sorted().collect(Collectors.joining("; "));
            log.warn("Message đơn hàng không hợp lệ, chuyển DLQ: {}", message);
            throw new AmqpRejectAndDontRequeueException("Message không hợp lệ: " + message); // -> DLQ, không xử lý
        }
        try {
            if ("SHIPPING".equals(event.eventType())) {
                reservationService.commit(ReferenceType.ORDER, event.orderId());
                log.info("Đã xuất kho cho đơn #{}", event.orderId());
            } else {
                reservationService.release(ReferenceType.ORDER, event.orderId());
                log.info("Đã trả hàng về kho cho đơn #{}", event.orderId());
            }
        } catch (ResourceNotFoundException noReservation) {
            // Đơn tạo trước khi có Inventory: không có hàng giữ, không có gì để làm
            log.info("Đơn #{} không có hàng đang giữ, bỏ qua", event.orderId());
        } catch (ConflictException conflict) {
            // Vd: xuất kho đơn đã trả hàng. Thử lại cũng không khác, chuyển DLQ để người kiểm tra
            log.warn("Đơn #{} {} xung đột trạng thái, chuyển DLQ: {}", event.orderId(), event.eventType(), conflict.getMessage());
            throw new AmqpRejectAndDontRequeueException("Đơn #" + event.orderId() + ": " + conflict.getMessage(), conflict);
        }
    }
}
