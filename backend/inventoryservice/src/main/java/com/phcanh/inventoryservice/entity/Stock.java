package com.phcanh.inventoryservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

/**
 * Bảng stocks - tồn kho của 1 biến thể (size/màu) bên Product Service.
 * available = onHand - reserved là số còn bán được; reserved là phần đang giữ cho đơn chưa giao.
 * sku, productName, size, color chỉ là bản sao để hiển thị, Product mới là nơi sở hữu.
 */
@Entity
@Table(name = "stocks", indexes = @Index(columnList = "product_id"))
@Check(constraints = "on_hand >= 0 AND reserved >= 0 AND reserved <= on_hand AND low_stock_threshold >= 0")
@Getter
@Setter
@NoArgsConstructor
public class Stock {

    // Lấy đúng id biến thể của Product, không tự tăng
    @Id
    @Column(name = "variant_id")
    private Long variantId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false, length = 50)
    private String sku;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(nullable = false, length = 10)
    private String size;

    @Column(nullable = false, length = 50)
    private String color;

    @Column(name = "on_hand", nullable = false)
    private int onHand = 0;

    @Column(nullable = false)
    private int reserved = 0;

    @Column(name = "low_stock_threshold", nullable = false)
    private int lowStockThreshold = 5;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public int getAvailable() {
        return onHand - reserved;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }
}
