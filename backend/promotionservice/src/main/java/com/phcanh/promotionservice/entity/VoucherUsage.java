package com.phcanh.promotionservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Bảng voucher_usages - mỗi lần một đơn dùng mã. order_id UNIQUE: mỗi đơn tối đa 1 mã,
 * và redeem gọi lặp cho cùng đơn không tạo lượt thứ hai.
 */
@Entity
@Table(name = "voucher_usages",
        indexes = @Index(columnList = "voucher_id, customer_id, status"))
@Getter
@Setter
@NoArgsConstructor
public class VoucherUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "voucher_id")
    private Voucher voucher;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "order_id", nullable = false, unique = true)
    private Long orderId;

    // Tiền hàng của đơn lúc áp mã
    @Column(name = "order_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal orderAmount;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UsageStatus status = UsageStatus.APPLIED;

    @Column(name = "used_at", nullable = false)
    private LocalDateTime usedAt;

    @Column(name = "released_at")
    private LocalDateTime releasedAt;
}
