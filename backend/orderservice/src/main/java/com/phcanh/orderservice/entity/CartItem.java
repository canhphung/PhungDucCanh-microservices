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
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bảng cart_items - Chi tiết giỏ hàng.
 * Không lưu giá: giỏ hàng luôn lấy giá mới nhất từ Product Service (Lab 03).
 */
@Entity
@Table(name = "cart_items", indexes = @Index(name = "idx_cart_items_cart_id", columnList = "cart_id"))
@Getter
@Setter
@NoArgsConstructor
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    // MỚI: biến thể size/màu khách chọn. 1 dòng giỏ hàng = 1 biến thể.
    @Column(name = "variant_id", nullable = false)
    private Long variantId;

    @Column(nullable = false)
    private Integer quantity;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cart_id")
    @JsonIgnore
    private Cart cart;
}
