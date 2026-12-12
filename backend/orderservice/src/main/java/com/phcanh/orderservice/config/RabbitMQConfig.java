package com.phcanh.orderservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_NAME = "email.queue";

    /** durable = true: queue còn sau khi RabbitMQ khởi động lại. Dùng Default Exchange, routing key = tên queue. */
    @Bean
    public Queue emailQueue() {
        return new Queue(QUEUE_NAME, true);
    }

    // ===== Câu D: Order -> Inventory (xuất kho khi giao, trả kho khi hủy) =====
    // Khai báo giống hệt bên Inventory: queue có sẵn ngay cả khi Inventory chưa từng chạy, message không bị rơi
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

    /** Object Java <-> JSON. Spring Boot tự gắn bean này vào RabbitTemplate và các @RabbitListener. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
