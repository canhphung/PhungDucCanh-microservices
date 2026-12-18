package com.phcanh.returnservice.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Bảng return_requests - yêu cầu đổi size / trả hàng. customerId, orderId là id bên service khác (không FK).
 * refundId, restocked, orderNotified đánh dấu từng bước đã xong khi duyệt để bấm duyệt lại an toàn.
 */
@Entity
@Table(name = "return_requests", indexes = {@Index(columnList = "order_id"), @Index(columnList = "customer_id"),
        @Index(columnList = "status, created_at"), @Index(columnList = "created_at")})
@Getter
@Setter
@NoArgsConstructor
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReturnType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReturnStatus status = ReturnStatus.PENDING;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "admin_note", length = 500)
    private String adminNote;

    // Chỉ RETURN: số dự kiến lúc tạo, chốt lại lúc duyệt
    @Column(name = "refund_amount", precision = 15, scale = 2)
    private BigDecimal refundAmount;

    // id refund bên Payment, khác null = đã hoàn tiền
    @Column(name = "refund_id")
    private Long refundId;

    @Column(nullable = false)
    private boolean restocked = false;

    @Column(name = "order_notified", nullable = false)
    private boolean orderNotified = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @OneToMany(mappedBy = "returnRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @BatchSize(size = 100)
    private List<ReturnItem> items = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
