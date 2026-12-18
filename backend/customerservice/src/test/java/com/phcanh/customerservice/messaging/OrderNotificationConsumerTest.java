package com.phcanh.customerservice.messaging;

import com.phcanh.customerservice.dto.OrderEvent;
import com.phcanh.customerservice.entity.Notification;
import com.phcanh.customerservice.entity.NotificationType;
import com.phcanh.customerservice.repository.CustomerRepository;
import com.phcanh.customerservice.repository.NotificationRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderNotificationConsumerTest {

    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final OrderNotificationConsumer consumer = new OrderNotificationConsumer(
            customers, notifications, Validation.buildDefaultValidatorFactory().getValidator());

    private static OrderEvent event(String type) {
        return new OrderEvent(10L, 5L, type, null, LocalDateTime.now());
    }

    @Test
    void newEventSavesOnce() {
        when(customers.existsById(5L)).thenReturn(true);
        consumer.receive(event("CREATED"));
        verify(notifications).save(any(Notification.class));
    }

    @Test
    void paymentReminderSavesOnce() {
        when(customers.existsById(5L)).thenReturn(true);
        consumer.receive(event("PAYMENT_REMINDER"));
        verify(notifications).save(argThat(n -> n.getType() == NotificationType.PAYMENT_REMINDER));
    }

    @Test
    void duplicatePaymentReminderIsSkipped() {
        when(notifications.existsByOrderIdAndType(10L, NotificationType.PAYMENT_REMINDER)).thenReturn(true);
        consumer.receive(event("PAYMENT_REMINDER"));
        verify(notifications, never()).save(any());
    }

    @Test
    void duplicateEventIsSkipped() {
        when(notifications.existsByOrderIdAndType(10L, NotificationType.CANCELLED)).thenReturn(true);
        consumer.receive(event("CANCELLED"));
        verify(customers, never()).existsById(any());
        verify(notifications, never()).save(any());
    }

    @Test
    void unknownCustomerGoesToDlq() {
        when(customers.existsById(5L)).thenReturn(false);
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.receive(event("SHIPPING")));
        verify(notifications, never()).save(any());
    }

    @Test
    void invalidEventGoesToDlq() {
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.receive(event("PAID")));
        verify(notifications, never()).save(any());
    }
}
