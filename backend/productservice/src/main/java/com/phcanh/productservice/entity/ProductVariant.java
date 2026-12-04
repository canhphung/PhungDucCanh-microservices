package com.phcanh.productservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Bảng product_variants - Biến thể của 1 mẫu giày theo size + màu.
 * Ví dụ: Nike Air Force 1 (Product) có các biến thể
 *   - size 40, Trắng, SKU AF1-WHT-40
 *   - size 41, Trắng, SKU AF1-WHT-41
 *   - size 41, Đen,   SKU AF1-BLK-41
 * Khách hàng mua BIẾN THỂ, tồn kho cũng tính theo biến thể.
 *
 * Mỗi mẫu giày không được có 2 biến thể trùng (size, màu).
 */
@Entity
@Table(name = "product_variants",
        uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "size", "color"}))
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Size dạng chuỗi để chấp nhận "40", "40.5", "US 9"
    @NotBlank(message = "Size không được để trống")
    @Column(nullable = false, length = 10)
    private String size;

    @NotBlank(message = "Màu không được để trống")
    @Column(nullable = false, length = 50)
    private String color;

    // Mã quản lý kho, duy nhất toàn hệ thống
    @NotBlank(message = "SKU không được để trống")
    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    // Giá riêng của biến thể. Để null = dùng giá của mẫu giày (Product.price)
    @DecimalMin(value = "0.0", message = "Giá phải >= 0")
    @Column(precision = 15, scale = 2)
    private BigDecimal price;

    // Tồn kho theo size/màu. Lab 02 tạm lưu ở đây,
    // sau này chuyển sang Inventory Service.
    @Min(value = 0, message = "Số lượng phải >= 0")
    @Column(nullable = false)
    private Integer quantity = 0;

    @Column(nullable = false)
    private Boolean active = true;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id")
    @JsonIgnore
    private Product product;

    // ===== Các giá trị chỉ để HIỂN THỊ trong JSON (không phải cột DB) =====
    // Order Service (Lab 03) gọi GET /api/variants/{id} sẽ có đủ thông tin này.

    public Long getProductId() {
        return product != null ? product.getId() : null;
    }

    public String getProductName() {
        return product != null ? product.getName() : null;
    }

    // Giá bán thực tế: có giá riêng thì dùng, không thì lấy giá mẫu giày
    public BigDecimal getFinalPrice() {
        if (price != null) return price;
        return product != null ? product.getPrice() : null;
    }
}
