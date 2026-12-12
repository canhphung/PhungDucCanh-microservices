package com.phcanh.inventoryservice.config;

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
 * Order gửi sự kiện đơn lên topic exchange "order.exchange":
 *   order.shipping  -> xuất kho phần đang giữ
 *   order.cancelled -> trả hàng đang giữ về kho
 * Message lỗi (dữ liệu sai, vi phạm nghiệp vụ, thử lại 3 lần vẫn lỗi) sang "inventory.order.dlq" qua "order.dlx".
 * Order khai báo giống hệt (tham số queue phải trùng, khác là RabbitMQ báo PRECONDITION_FAILED).
 */
@Configuration
public class RabbitMQConfig {

    public static final String ORDER_EXCHANGE = "order.exchange";
    public static final String INVENTORY_QUEUE = "inventory.order.queue";
    public static final String ORDER_DLX = "order.dlx";
    public static final String INVENTORY_DLQ = "inventory.order.dlq";
    public static final String RK_SHIPPING = "order.shipping";
    public static final String RK_CANCELLED = "order.cancelled";

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE, true, false);
    }

    @Bean
    public Queue inventoryOrderQueue() {
        return QueueBuilder.durable(INVENTORY_QUEUE)
                .deadLetterExchange(ORDER_DLX).deadLetterRoutingKey(INVENTORY_DLQ).build();
    }

    @Bean
    public Binding inventoryShippingBinding() {
        return BindingBuilder.bind(inventoryOrderQueue()).to(orderExchange()).with(RK_SHIPPING);
    }

    @Bean
    public Binding inventoryCancelledBinding() {
        return BindingBuilder.bind(inventoryOrderQueue()).to(orderExchange()).with(RK_CANCELLED);
    }

    @Bean
    public DirectExchange orderDeadLetterExchange() {
        return new DirectExchange(ORDER_DLX, true, false);
    }

    @Bean
    public Queue inventoryOrderDlq() {
        return QueueBuilder.durable(INVENTORY_DLQ).build();
    }

    @Bean
    public Binding inventoryDlqBinding() {
        return BindingBuilder.bind(inventoryOrderDlq()).to(orderDeadLetterExchange()).with(INVENTORY_DLQ);
    }

    /** Chỉ thử lại lỗi tạm thời. Message sai dữ liệu/nghiệp vụ hoặc không đọc được JSON thì sang DLQ ngay. */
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
