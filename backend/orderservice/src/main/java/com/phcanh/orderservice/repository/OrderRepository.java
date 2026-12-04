package com.phcanh.orderservice.repository;

import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // SELECT * FROM orders WHERE customer_id = ?
    List<Order> findByCustomerId(Long customerId);

    // SELECT * FROM orders WHERE status = ?
    List<Order> findByStatus(OrderStatus status);
}
