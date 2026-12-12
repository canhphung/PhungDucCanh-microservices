package com.phcanh.inventoryservice.dto;

import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.entity.StockTransaction;
import com.phcanh.inventoryservice.entity.TransactionType;

import java.time.LocalDateTime;

public record TransactionResponse(Long id, Long variantId, TransactionType type, Integer quantity,
                                  Integer balanceAfter, ReferenceType referenceType, Long referenceId,
                                  String note, LocalDateTime createdAt) {

    public static TransactionResponse from(StockTransaction t) {
        return new TransactionResponse(t.getId(), t.getVariantId(), t.getType(), t.getQuantity(),
                t.getBalanceAfter(), t.getReferenceType(), t.getReferenceId(), t.getNote(), t.getCreatedAt());
    }
}
