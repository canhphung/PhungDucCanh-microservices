package com.phcanh.orderservice.entity;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Bảng orders - Đơn hàng.
 * Tên bảng là "orders" vì "order" là từ khóa SQL.
 */
@Entity
// Index cho cột lọc/sắp xếp của danh sách đơn, thống kê và job hết hạn
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_customer_id", columnList = "customer_id"),
        @Index(name = "idx_orders_status_created_at", columnList = "status, created_at"),
        @Index(name = "idx_orders_created_at", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Chỉ lưu id - KHÔNG khóa ngoại, vì Customer thuộc Service khác (database khác)
    @NotNull(message = "customerId là bắt buộc")
    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    // Lưu enum dưới dạng chữ (PENDING...) thay vì số 0, 1, 2
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    // Mã giảm giá đã áp dụng (null = không dùng mã). Đơn cũ trước khi có Promotion: subtotal/discount null
    @Column(name = "voucher_code", length = 30)
    private String voucherCode;

    @Column(precision = 15, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "discount_amount", precision = 15, scale = 2)
    private BigDecimal discountAmount;

    // Số khách phải trả = subtotal - discountAmount
    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    // Bản chụp từ Customer Service lúc đặt hàng: đổi sổ địa chỉ sau này không làm đổi đơn cũ
    @Column(name = "receiver_name", length = 100)
    private String receiverName;

    @Column(name = "receiver_phone", length = 20)
    private String receiverPhone;

    @Column(name = "shipping_address", length = 255)
    private String shippingAddress;

    @Column(length = 255)
    private String note;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    // null = đơn tạo trước khi có Payment, xử lý như COD
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 20)
    private PaymentMethod paymentMethod;

    // Thời điểm đã thu tiền: online khi Payment gọi /paid, COD khi giao xong (COMPLETED)
    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    // Giao dịch online đã thanh toán đơn này (để /paid gọi lại cùng giao dịch trả 200)
    @Column(name = "payment_id")
    private Long paymentId;

    // Đã gửi nhắc thanh toán lúc nào (null = chưa nhắc). Job nhắc dựa vào cột này để không nhắc 2 lần
    @Column(name = "payment_reminded_at")
    private LocalDateTime paymentRemindedAt;

    // Thời điểm giao thành công (Return tính hạn đổi/trả). Đơn COMPLETED cũ có thể null
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
