package com.phcanh.orderservice.dto;

import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long customerId,
        OrderStatus status,
        PaymentMethod paymentMethod,
        BigDecimal subtotal,       // tiền hàng
        String voucherCode,
        BigDecimal discountAmount,
        BigDecimal totalAmount,    // = subtotal - discountAmount
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        String note,
        String cancelReason,
        LocalDateTime createdAt,
        LocalDateTime paidAt,      // null = chưa thu tiền
        LocalDateTime completedAt, // thời điểm giao thành công, đơn cũ có thể null
        List<Item> items
) {
    // Tên, size, màu, đơn giá là bản chụp tại thời điểm mua
    public record Item(
            Long id,
            Long productId,
            Long variantId,
            String productName,
            String size,
            String color,
            BigDecimal unitPrice,
            Integer quantity,
            Integer returnedQuantity,
            BigDecimal amount
    ) {}
}
