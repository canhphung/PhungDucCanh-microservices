package com.phcanh.productservice.repository;

import com.phcanh.productservice.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Kế thừa JpaRepository là có sẵn: findAll, findById, save, delete, existsById, count...
 * Không cần viết class cài đặt - Spring tự sinh lúc chạy.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Spring tự hiểu tên hàm => SELECT COUNT(*) > 0 FROM categories WHERE name = ?
    boolean existsByName(String name);
}
