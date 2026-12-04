package com.phcanh.productservice.repository;

import com.phcanh.productservice.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    // SELECT * FROM product_variants WHERE product_id = ?
    List<ProductVariant> findByProductId(Long productId);

    boolean existsBySku(String sku);

    // Kiểm tra mẫu giày đã có biến thể (size, màu) này chưa
    boolean existsByProductIdAndSizeAndColor(Long productId, String size, String color);
}
