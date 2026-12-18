package com.phcanh.orderservice.service;

import com.phcanh.orderservice.client.CustomerClient;
import com.phcanh.orderservice.client.InventoryClient;
import com.phcanh.orderservice.client.PaymentClient;
import com.phcanh.orderservice.client.ProductClient;
import com.phcanh.orderservice.client.PromotionClient;
import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.messaging.OrderEventProducer;
import com.phcanh.orderservice.repository.OrderRepository;
import com.phcanh.orderservice.repository.OrderReturnRepository;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentReminderTest {

    private final OrderRepository repository = mock(OrderRepository.class);
    private final OrderEventProducer producer = mock(OrderEventProducer.class);
    private final OrderService service = new OrderService(repository, mock(ProductClient.class), mock(CustomerClient.class),
            mock(InventoryClient.class), mock(PromotionClient.class), mock(PaymentClient.class), producer,
            mock(OrderReturnRepository.class));

    private Order pending() {
        Order order = new Order();
        order.setId(10L);
        order.setCustomerId(5L);
        when(repository.lockById(10L)).thenReturn(Optional.of(order));
        return order;
    }

    @Test
    void dueOrderIsRemindedOnceAndFlagged() {
        Order order = pending();
        service.remindPaymentIfDue(10L);
        verify(producer).paymentReminder(10L, 5L);
        assertNotNull(order.getPaymentRemindedAt());
    }

    @Test
    void paidRemindedOrCancelledOrderIsSkipped() {
        Order order = pending();
        order.setPaidAt(LocalDateTime.now());
        service.remindPaymentIfDue(10L);
        order.setPaidAt(null);
        order.setPaymentRemindedAt(LocalDateTime.now());
        service.remindPaymentIfDue(10L);
        order.setPaymentRemindedAt(null);
        order.setStatus(OrderStatus.CANCELLED);
        service.remindPaymentIfDue(10L);
        verify(producer, never()).paymentReminder(anyLong(), anyLong());
    }

    @Test
    void brokerDownThrowsSoFlagIsRolledBack() {
        pending();
        doThrow(new AmqpConnectException(new RuntimeException("down"))).when(producer).paymentReminder(10L, 5L);
        assertThrows(AmqpConnectException.class, () -> service.remindPaymentIfDue(10L));
        verify(repository, never()).save(any());
    }

    @Test
    void jobKeepsGoingWhenOneOrderFails() {
        OrderService mockService = mock(OrderService.class);
        when(repository.findPaymentReminderDue(any(), any(), any(), any())).thenReturn(List.of(1L, 2L));
        doThrow(new RuntimeException("down")).when(mockService).remindPaymentIfDue(1L);
        new OrderExpiryJob(repository, mockService).remindPayment();
        verify(mockService).remindPaymentIfDue(2L);
    }
}
