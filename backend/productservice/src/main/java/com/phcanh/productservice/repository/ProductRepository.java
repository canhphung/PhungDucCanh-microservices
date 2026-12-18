package com.phcanh.productservice.repository;

import com.phcanh.productservice.entity.Product;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Tìm kiếm + lọc, tham số null = bỏ qua điều kiện đó.
     * size/color: có biến thể đang bán khớp CẢ size và màu (không xét tồn kho, đó là việc của Inventory).
     * Giá lọc theo giá gốc của mẫu giày.
     */
    @Query("""
            select p from Product p left join p.category c left join p.brand b
            where (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:categoryId is null or c.id = :categoryId)
              and (:brandId is null or b.id = :brandId)
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
              and (:active is null or p.active = :active)
              and ((:size is null and :color is null) or exists (
                    select v.id from ProductVariant v
                    where v.product = p and v.active = true
                      and (:size is null or v.size = :size)
                      and (:color is null or lower(v.color) = lower(:color))))
            """)
    List<Product> search(String keyword, Long categoryId, Long brandId, String size, String color,
                         BigDecimal minPrice, BigDecimal maxPrice, Boolean active, Sort sort);
}
