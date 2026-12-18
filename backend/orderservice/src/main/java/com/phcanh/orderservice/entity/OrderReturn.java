package com.phcanh.orderservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Bảng order_returns - Các lần Return Service báo trả hàng đã được cộng vào đơn.
 * Return gọi lại /returns cùng returnRequestId thì không cộng lần hai.
 */
@Entity
@Table(name = "order_returns", indexes = @Index(name = "idx_order_returns_order_id", columnList = "order_id"))
@Getter
@Setter
@NoArgsConstructor
public class OrderReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    // Id yêu cầu bên Return Service, không FK
    @Column(name = "return_request_id", nullable = false, unique = true)
    private Long returnRequestId;

    // Số tiền đã hoàn cho lần trả này, trừ khỏi doanh thu. Null: dòng cũ trước khi có cột
    @Column(name = "refund_amount", precision = 15, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
