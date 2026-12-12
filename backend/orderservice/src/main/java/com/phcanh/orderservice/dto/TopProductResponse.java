package com.phcanh.orderservice.dto;

// sold = Σ (quantity - returnedQuantity) của đơn COMPLETED
public record TopProductResponse(Long productId, Long sold) {}
