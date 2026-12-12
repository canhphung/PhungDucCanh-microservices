package com.phcanh.orderservice.messaging;

import com.phcanh.orderservice.config.RabbitMQConfig;
import com.phcanh.orderservice.dto.EmailMessage;
import com.phcanh.orderservice.service.EmailService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EmailConsumer {

    private final EmailService emailService;

    public EmailConsumer(EmailService emailService) {
        this.emailService = emailService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receiveMessage(EmailMessage message) throws InterruptedException {
        System.out.println("Consumer - Nhận Message: " + message);
        System.out.printf("Gửi tới %s <%s>: đơn #%d, tổng %s đ%n",
                message.customerName(), message.email(), message.orderId(), message.totalAmount());
        System.out.println("Consumer Thread: " + Thread.currentThread().getName());
        emailService.sendEmail();
    }
}
