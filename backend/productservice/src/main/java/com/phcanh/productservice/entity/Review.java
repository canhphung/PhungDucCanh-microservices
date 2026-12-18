package com.phcanh.productservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Bảng reviews - đánh giá mẫu giày của khách đã nhận hàng. Mỗi khách đánh giá một mẫu một lần.
 * variant_id không đặt FK vì biến thể có thể bị xóa; size được chụp lại lúc đánh giá.
 */
@Entity
@Table(name = "reviews",
        uniqueConstraints = @UniqueConstraint(columnNames = {"customer_id", "product_id"}),
        // Danh sách đánh giá của 1 mẫu, mới nhất trước
        indexes = @Index(name = "idx_reviews_product_created", columnList = "product_id, created_at"))
@Getter
@Setter
@NoArgsConstructor
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Xóa mẫu giày thì DB xóa luôn đánh giá
    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Product product;

    @Column(name = "variant_id")
    private Long variantId;

    @Column(length = 10)
    private String size;

    // Thuộc Customer Service nên không có FK
    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(nullable = false, columnDefinition = "TINYINT")
    private Integer rating;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FitRating fit;

    @Column(length = 1000)
    private String comment;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
