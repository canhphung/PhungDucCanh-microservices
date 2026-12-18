package com.phcanh.returnservice.dto;

import com.phcanh.returnservice.entity.ReturnItem;
import com.phcanh.returnservice.entity.ReturnRequest;
import com.phcanh.returnservice.entity.ReturnStatus;
import com.phcanh.returnservice.entity.ReturnType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReturnResponse(Long id, Long customerId, Long orderId, ReturnType type, ReturnStatus status,
                             String reason, String adminNote, BigDecimal refundAmount, LocalDateTime createdAt,
                             LocalDateTime receivedAt, LocalDateTime processedAt, boolean orderNotified, List<Item> items) {

    public record Item(Long id, Long orderItemId, Long productId, Long variantId, String productName,
                       String size, String color, BigDecimal unitPrice, Integer quantity,
                       Long newVariantId, String newSize) {

        static Item from(ReturnItem i) {
            return new Item(i.getId(), i.getOrderItemId(), i.getProductId(), i.getVariantId(), i.getProductName(),
                    i.getSize(), i.getColor(), i.getUnitPrice(), i.getQuantity(), i.getNewVariantId(), i.getNewSize());
        }
    }

    public static ReturnResponse from(ReturnRequest r) {
        return new ReturnResponse(r.getId(), r.getCustomerId(), r.getOrderId(), r.getType(), r.getStatus(),
                r.getReason(), r.getAdminNote(), r.getRefundAmount(), r.getCreatedAt(), r.getReceivedAt(),
                r.getProcessedAt(), r.isOrderNotified(), r.getItems().stream().map(Item::from).toList());
    }
}
