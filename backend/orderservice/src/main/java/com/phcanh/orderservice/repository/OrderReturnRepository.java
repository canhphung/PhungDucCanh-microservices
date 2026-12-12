package com.phcanh.orderservice.repository;

import com.phcanh.orderservice.entity.OrderReturn;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderReturnRepository extends JpaRepository<OrderReturn, Long> {

    boolean existsByReturnRequestId(Long returnRequestId);
}
