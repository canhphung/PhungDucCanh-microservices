package com.phcanh.customerservice.config;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.rabbitmq.autoconfigure.RabbitListenerRetrySettingsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Order gửi sự kiện đơn lên topic exchange "order.exchange"; Customer nhận để thông báo cho khách:
 *   order.created / order.shipping / order.cancelled / order.payment-reminder -> "customer.notification.queue"
 * Message lỗi sang "customer.notification.dlq" qua "order.dlx".
 * Order khai báo giống hệt (tham số queue phải trùng, khác là RabbitMQ báo PRECONDITION_FAILED).
 */
@Configuration
public class RabbitMQConfig {

    public static final String ORDER_EXCHANGE = "order.exchange";
    public static final String NOTIFICATION_QUEUE = "customer.notification.queue";
    public static final String ORDER_DLX = "order.dlx";
    public static final String NOTIFICATION_DLQ = "customer.notification.dlq";
    public static final String RK_CREATED = "order.created";
    public static final String RK_SHIPPING = "order.shipping";
    public static final String RK_CANCELLED = "order.cancelled";
    public static final String RK_PAYMENT_REMINDER = "order.payment-reminder";

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE, true, false);
    }

    @Bean
    public Queue customerNotificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .deadLetterExchange(ORDER_DLX).deadLetterRoutingKey(NOTIFICATION_DLQ).build();
    }

    @Bean
    public Binding notificationCreatedBinding() {
        return BindingBuilder.bind(customerNotificationQueue()).to(orderExchange()).with(RK_CREATED);
    }

    @Bean
    public Binding notificationShippingBinding() {
        return BindingBuilder.bind(customerNotificationQueue()).to(orderExchange()).with(RK_SHIPPING);
    }

    @Bean
    public Binding notificationCancelledBinding() {
        return BindingBuilder.bind(customerNotificationQueue()).to(orderExchange()).with(RK_CANCELLED);
    }

    @Bean
    public Binding notificationPaymentReminderBinding() {
        return BindingBuilder.bind(customerNotificationQueue()).to(orderExchange()).with(RK_PAYMENT_REMINDER);
    }

    @Bean
    public DirectExchange orderDeadLetterExchange() {
        return new DirectExchange(ORDER_DLX, true, false);
    }

    @Bean
    public Queue customerNotificationDlq() {
        return QueueBuilder.durable(NOTIFICATION_DLQ).build();
    }

    @Bean
    public Binding notificationDlqBinding() {
        return BindingBuilder.bind(customerNotificationDlq()).to(orderDeadLetterExchange()).with(NOTIFICATION_DLQ);
    }

    /** Chỉ thử lại lỗi tạm thời. Message sai dữ liệu hoặc không đọc được JSON thì sang DLQ ngay. */
    @Bean
    public RabbitListenerRetrySettingsCustomizer skipRetryForBadMessages() {
        return settings -> settings.setExceptionPredicate(ex -> {
            for (Throwable t = ex; t != null; t = t.getCause()) {
                if (t instanceof AmqpRejectAndDontRequeueException || t instanceof MessageConversionException) return false;
            }
            return true;
        });
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
