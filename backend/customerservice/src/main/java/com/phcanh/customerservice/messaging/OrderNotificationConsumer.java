package com.phcanh.customerservice.messaging;

import com.phcanh.customerservice.config.RabbitMQConfig;
import com.phcanh.customerservice.dto.OrderEvent;
import com.phcanh.customerservice.entity.Notification;
import com.phcanh.customerservice.entity.NotificationType;
import com.phcanh.customerservice.repository.CustomerRepository;
import com.phcanh.customerservice.repository.NotificationRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Nhận sự kiện đặt hàng / giao hàng / hủy đơn / nhắc thanh toán từ Order và gửi email thông báo cho khách.
 * Customer giữ thông tin liên hệ nên Order chỉ gửi customerId, không gửi email/SĐT qua RabbitMQ.
 */
@Component
public class OrderNotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderNotificationConsumer.class);

    private final CustomerRepository customerRepository;
    private final NotificationRepository notificationRepository;
    private final Validator validator;

    public OrderNotificationConsumer(CustomerRepository customerRepository,
                                     NotificationRepository notificationRepository, Validator validator) {
        this.customerRepository = customerRepository;
        this.notificationRepository = notificationRepository;
        this.validator = validator;
    }

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void receive(OrderEvent event) {
        log.info("Nhận sự kiện đơn hàng #{} {}", event.orderId(), event.eventType());
        Set<ConstraintViolation<OrderEvent>> errors = validator.validate(event);
        if (!errors.isEmpty()) {
            String message = errors.stream().map(ConstraintViolation::getMessage).sorted().collect(Collectors.joining("; "));
            log.warn("Message đơn hàng không hợp lệ, chuyển DLQ: {}", message);
            throw new AmqpRejectAndDontRequeueException("Message không hợp lệ: " + message); // -> DLQ
        }
        NotificationType type = NotificationType.valueOf(event.eventType());
        // Chống trùng: message đến lần 2 thì không gửi email lần nữa
        if (notificationRepository.existsByOrderIdAndType(event.orderId(), type)) {
            log.info("Thông báo {} đơn #{} trùng, bỏ qua", type, event.orderId());
            return;
        }
        if (!customerRepository.existsById(event.customerId())) {
            log.warn("Không tìm thấy khách #{} của đơn #{}, chuyển DLQ", event.customerId(), event.orderId());
            throw new AmqpRejectAndDontRequeueException("Không tìm thấy khách hàng id = " + event.customerId());
        }
        Notification notification = new Notification();
        notification.setOrderId(event.orderId());
        notification.setCustomerId(event.customerId());
        notification.setType(type);
        try {
            notificationRepository.save(notification);
        } catch (DataIntegrityViolationException duplicate) {
            // 2 message cùng lúc vượt qua bước kiểm tra trên: UNIQUE(order_id, type) chặn bản thứ 2
            log.info("Thông báo {} đơn #{} trùng, bỏ qua", type, event.orderId());
            return;
        }
        // Lưu trước rồi mới gửi: lưu được = giành quyền gửi, message lặp lại không gửi lần 2
        // shortcut: chưa có SMTP, chỉ ghi log thay cho gửi email thật; thêm spring-boot-starter-mail khi cần gửi thật
        log.info("Gửi email {} đơn #{} tới khách #{}", type, event.orderId(), event.customerId());
    }
}
