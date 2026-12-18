package com.phcanh.orderservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.ColumnDefault;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Bảng order_items - Chi tiết đơn hàng.
 * Lưu "bản chụp" tên và giá sản phẩm lúc mua, để sau này
 * đổi giá sản phẩm thì đơn cũ không bị thay đổi.
 */
@Entity
// Postgres không tự tạo index cho khóa ngoại
@Table(name = "order_items", indexes = {
        @Index(name = "idx_order_items_order_id", columnList = "order_id"),
        @Index(name = "idx_order_items_product_id", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Chỉ lưu id - Product thuộc Product Service
    @Column(name = "product_id", nullable = false)
    private Long productId;

    // MỚI: biến thể size/màu mà khách mua (id của ProductVariant bên Product Service)
    @Column(name = "variant_id", nullable = false)
    private Long variantId;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    // MỚI: chụp lại size và màu lúc mua
    @Column(nullable = false, length = 10)
    private String size;

    @Column(nullable = false, length = 50)
    private String color;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    // Số đôi khách đã trả (Return báo qua /returns). DEFAULT 0 để thêm cột vào bảng đã có dữ liệu
    @ColumnDefault("0")
    @Column(name = "returned_quantity")
    private Integer returnedQuantity = 0;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id")
    @JsonIgnore
    private Order order;
}
