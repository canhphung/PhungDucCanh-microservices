package com.phcanh.orderservice.service;

import com.phcanh.orderservice.client.CustomerClient;
import com.phcanh.orderservice.client.InventoryClient;
import com.phcanh.orderservice.client.PaymentClient;
import com.phcanh.orderservice.client.ProductClient;
import com.phcanh.orderservice.client.PromotionClient;
import com.phcanh.orderservice.dto.OrderReturnRequest;
import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderItem;
import com.phcanh.orderservice.entity.OrderReturn;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.entity.PaymentMethod;
import com.phcanh.orderservice.messaging.OrderEventProducer;
import com.phcanh.orderservice.repository.OrderRepository;
import com.phcanh.orderservice.repository.OrderReturnRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderFlowTest {

    private final OrderRepository repository = mock(OrderRepository.class);
    private final InventoryClient inventoryClient = mock(InventoryClient.class);
    private final OrderReturnRepository returnRepository = mock(OrderReturnRepository.class);
    private final OrderService service = new OrderService(repository, mock(ProductClient.class), mock(CustomerClient.class),
            inventoryClient, mock(PromotionClient.class), mock(PaymentClient.class), mock(OrderEventProducer.class),
            returnRepository);

    private Order order(OrderStatus status) {
        Order order = new Order();
        order.setId(10L);
        order.setCustomerId(5L);
        order.setStatus(status);
        order.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        order.setTotalAmount(BigDecimal.valueOf(1000));
        OrderItem item = new OrderItem();
        item.setId(1L);
        item.setQuantity(2);
        item.setUnitPrice(BigDecimal.valueOf(500));
        order.getItems().add(item);
        when(repository.lockById(10L)).thenReturn(Optional.of(order));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        return order;
    }

    @Test
    void completingResendsInventoryCommit() {
        Order order = order(OrderStatus.SHIPPING);
        service.updateStatus(10L, OrderStatus.COMPLETED);
        verify(inventoryClient).commit(10L); // order.shipping có thể đã vào DLQ
        assertEquals(OrderStatus.COMPLETED, order.getStatus());
    }

    @Test
    void inventoryDownKeepsShipping() {
        Order order = order(OrderStatus.SHIPPING);
        when(inventoryClient.commit(10L)).thenThrow(new ResourceAccessException("down"));
        assertThrows(ResourceAccessException.class, () -> service.updateStatus(10L, OrderStatus.COMPLETED));
        assertEquals(OrderStatus.SHIPPING, order.getStatus());
    }

    @Test
    void returnStoresRefundedAmountForRevenue() {
        order(OrderStatus.COMPLETED);
        service.addReturn(10L, new OrderReturnRequest(7L, List.of(new OrderReturnRequest.Line(1L, 1)), BigDecimal.valueOf(500)));
        ArgumentCaptor<OrderReturn> saved = ArgumentCaptor.forClass(OrderReturn.class);
        verify(returnRepository).save(saved.capture());
        assertEquals(BigDecimal.valueOf(500), saved.getValue().getRefundAmount());
    }
}
