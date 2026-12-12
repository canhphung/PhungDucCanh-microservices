package com.phcanh.inventoryservice.dto;

import java.util.List;

/**
 * Dữ liệu nhận từ Product Service (chỉ khai báo field cần, field thừa bị bỏ qua).
 * quantity chỉ có ở Product bản cũ, dùng một lần khi chuyển tồn kho sang Inventory.
 */
public record ProductVariantInfo(Long id, Long productId, String productName, String sku,
                                 String size, String color, Integer quantity) {

    public record Product(Long id, String name, List<ProductVariantInfo> variants) {}
}
