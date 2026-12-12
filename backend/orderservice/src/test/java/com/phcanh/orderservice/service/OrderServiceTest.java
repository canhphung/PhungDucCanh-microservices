package com.phcanh.orderservice.service;

import com.phcanh.orderservice.dto.OrderReturnRequest.Line;
import com.phcanh.orderservice.dto.OrderStatsResponse.DailyRevenue;
import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderItem;
import com.phcanh.orderservice.entity.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderServiceTest {

    private static Order completedOrder() {
        Order order = new Order();
        order.setStatus(OrderStatus.COMPLETED);
        for (long id = 1; id <= 2; id++) {
            OrderItem item = new OrderItem();
            item.setId(id);
            item.setQuantity(2);
            item.setReturnedQuantity(null); // dòng cũ trước khi có cột
            order.getItems().add(item);
        }
        return order;
    }

    @Test
    void partialReturnKeepsCompleted() {
        Order order = completedOrder();
        OrderService.applyReturn(order, List.of(new Line(1L, 1)));
        assertEquals(1, order.getItems().get(0).getReturnedQuantity());
        assertEquals(OrderStatus.COMPLETED, order.getStatus());
    }

    @Test
    void returningEverythingMarksReturned() {
        Order order = completedOrder();
        OrderService.applyReturn(order, List.of(new Line(1L, 1), new Line(1L, 1), new Line(2L, 2)));
        assertEquals(OrderStatus.RETURNED, order.getStatus());
    }

    @Test
    void rejectsOverReturnForeignItemAndNotCompleted() {
        assertThrows(IllegalArgumentException.class,
                () -> OrderService.applyReturn(completedOrder(), List.of(new Line(1L, 3))));
        assertThrows(IllegalArgumentException.class,
                () -> OrderService.applyReturn(completedOrder(), List.of(new Line(9L, 1))));
        Order shipping = completedOrder();
        shipping.setStatus(OrderStatus.SHIPPING);
        assertThrows(IllegalArgumentException.class,
                () -> OrderService.applyReturn(shipping, List.of(new Line(1L, 1))));
    }

    @Test
    void groupsRevenueByDaySorted() {
        List<DailyRevenue> days = OrderService.revenueByDay(List.of(
                new Object[]{LocalDateTime.of(2026, 12, 2, 9, 0), new BigDecimal("100")},
                new Object[]{LocalDateTime.of(2026, 12, 1, 23, 0), new BigDecimal("50")},
                new Object[]{LocalDateTime.of(2026, 12, 2, 18, 0), new BigDecimal("30")}));
        assertEquals(List.of(
                new DailyRevenue(LocalDate.of(2026, 12, 1), new BigDecimal("50"), 1),
                new DailyRevenue(LocalDate.of(2026, 12, 2), new BigDecimal("130"), 2)), days);
    }
}
