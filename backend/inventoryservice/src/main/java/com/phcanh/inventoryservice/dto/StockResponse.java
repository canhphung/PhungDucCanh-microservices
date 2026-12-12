package com.phcanh.inventoryservice.dto;

import com.phcanh.inventoryservice.entity.Stock;
import com.phcanh.inventoryservice.entity.StockLevel;

public record StockResponse(Long variantId, Long productId, String sku, String productName, String size,
                            String color, Integer onHand, Integer reserved, Integer available,
                            Integer lowStockThreshold, StockLevel level) {

    public static StockResponse from(Stock s) {
        return new StockResponse(s.getVariantId(), s.getProductId(), s.getSku(), s.getProductName(),
                s.getSize(), s.getColor(), s.getOnHand(), s.getReserved(), s.getAvailable(),
                s.getLowStockThreshold(), StockLevel.of(s.getAvailable(), s.getLowStockThreshold()));
    }
}
