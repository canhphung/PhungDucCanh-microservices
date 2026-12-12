package com.phcanh.returnservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Bản rút gọn OrderResponse của Order Service (chỉ khai báo các field cần dùng). */
public record OrderSummary(Long id, Long customerId, String status, BigDecimal totalAmount,
                           LocalDateTime completedAt, List<Item> items) {

    public record Item(Long id, Long productId, Long variantId, String productName, String size, String color,
                       BigDecimal unitPrice, Integer quantity) {}
}
