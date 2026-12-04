package com.phcanh.orderservice.repository;

import com.phcanh.orderservice.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    // Optional: có thể có hoặc không có giỏ
    Optional<Cart> findByCustomerId(Long customerId);
}
