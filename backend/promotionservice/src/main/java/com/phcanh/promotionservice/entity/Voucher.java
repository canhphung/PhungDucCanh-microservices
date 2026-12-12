package com.phcanh.promotionservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Bảng vouchers - mã giảm giá.
 * brandId/categoryId là id bên Product (không FK); cùng null = áp dụng toàn shop.
 * usedCount = số lượt đang APPLIED, luôn <= usageLimit nếu có giới hạn.
 */
@Entity
@Table(name = "vouchers")
@Getter
@Setter
@NoArgsConstructor
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Lưu chữ IN HOA, không đổi sau khi đã có lượt dùng
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 10)
    private DiscountType discountType;

    // PERCENT: 1-100; FIXED: số tiền VND
    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue;

    // Trần số tiền giảm, chỉ dùng cho PERCENT. null = không giới hạn
    @Column(name = "max_discount_amount", precision = 12, scale = 2)
    private BigDecimal maxDiscountAmount;

    // So với tiền hàng đủ điều kiện (thuộc phạm vi mã), không phải cả đơn
    @Column(name = "min_order_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    @Column(name = "brand_id")
    private Long brandId;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    // null = không giới hạn tổng lượt
    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "usage_limit_per_customer", nullable = false)
    private Integer usageLimitPerCustomer = 1;

    @Column(name = "used_count", nullable = false)
    private Integer usedCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private VoucherStatus status = VoucherStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public boolean isExhausted() {
        return usageLimit != null && usedCount >= usageLimit;
    }

    /** Trạng thái hiển thị: INACTIVE, UPCOMING, EXPIRED, EXHAUSTED hoặc RUNNING. */
    public String getState(LocalDateTime now) {
        if (status == VoucherStatus.INACTIVE) return "INACTIVE";
        if (now.isBefore(startAt)) return "UPCOMING";
        if (now.isAfter(endAt)) return "EXPIRED";
        if (isExhausted()) return "EXHAUSTED";
        return "RUNNING";
    }
}
