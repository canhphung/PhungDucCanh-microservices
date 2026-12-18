package com.phcanh.inventoryservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

/**
 * Bảng stock_transactions - lịch sử thay đổi on_hand, chỉ ghi thêm.
 * Unique (type, reference_type, reference_id, variant_id): ORDER_OUT/RETURN_IN gọi lặp không ghi 2 lần.
 * Nhập/xuất thủ công có reference NULL nên không bị ràng buộc này (Postgres coi NULL là khác nhau).
 */
@Entity
@Table(name = "stock_transactions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"type", "reference_type", "reference_id", "variant_id"}),
        indexes = {@Index(columnList = "variant_id"), @Index(columnList = "created_at")})
@Check(constraints = "quantity > 0")
@Getter
@Setter
@NoArgsConstructor
public class StockTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "variant_id", nullable = false)
    private Long variantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "balance_after", nullable = false)
    private int balanceAfter;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", length = 20)
    private ReferenceType referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
