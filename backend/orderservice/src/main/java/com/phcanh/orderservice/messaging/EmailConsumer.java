package com.phcanh.orderservice.messaging;

import com.phcanh.orderservice.config.RabbitMQConfig;
import com.phcanh.orderservice.dto.EmailMessage;
import com.phcanh.orderservice.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EmailConsumer {

    private static final Logger log = LoggerFactory.getLogger(EmailConsumer.class);

    private final EmailService emailService;

    public EmailConsumer(EmailService emailService) {
        this.emailService = emailService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receiveMessage(EmailMessage message) throws InterruptedException {
        // Không log tên/email khách, chỉ orderId
        log.info("Consumer - Nhận message email cho đơn #{}, tổng {} đ", message.orderId(), message.totalAmount());
        log.info("Consumer Thread: {}", Thread.currentThread().getName());
        emailService.sendEmail();
    }
}
