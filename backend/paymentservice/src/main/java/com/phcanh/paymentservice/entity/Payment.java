package com.phcanh.paymentservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Bảng payments - một lần thanh toán cho một đơn. orderId/customerId là id bên Order/Customer (không FK).
 * amount và method chụp từ đơn lúc tạo, client không gửi.
 */
@Entity
@Table(name = "payments", indexes = {
        @Index(columnList = "order_id"),
        @Index(columnList = "customer_id"),
        @Index(columnList = "status"),
        @Index(columnList = "created_at")
})
@Check(constraints = "amount > 0 AND refunded_amount >= 0 AND refunded_amount <= amount")
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    // transactionCode PAY{ngày}{id} được gán sau khi insert (xem PaymentService.create)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    // Tổng các refund đã tạo (cộng ngay khi tạo để chặn hoàn vượt)
    @Column(name = "refunded_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    // Khách ghi vào nội dung chuyển khoản
    @Column(name = "transaction_code", nullable = false, unique = true, length = 30)
    private String transactionCode;

    // null với COD. Cùng mốc với job hủy đơn quá hạn bên Order
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    private String note;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
