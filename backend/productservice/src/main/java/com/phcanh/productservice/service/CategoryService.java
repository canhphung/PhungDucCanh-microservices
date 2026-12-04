package com.phcanh.productservice.service;

import com.phcanh.productservice.entity.Category;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Tầng Service: chứa logic nghiệp vụ (kiểm tra dữ liệu, báo lỗi),
 * gọi Repository để đọc/ghi DB. Controller KHÔNG gọi Repository trực tiếp.
 */
@Service
public class CategoryService {

    private final CategoryRepository repository;

    // Dependency Injection qua constructor: Spring tự truyền CategoryRepository vào
    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public List<Category> getAll() {
        return repository.findAll();
    }

    public Category getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy loại sản phẩm id = " + id));
    }

    public Category create(Category data) {
        if (repository.existsByName(data.getName())) {
            throw new IllegalArgumentException("Tên loại sản phẩm đã tồn tại");
        }
        data.setId(null); // không cho client tự đặt id
        return repository.save(data);
    }

    public Category update(Long id, Category data) {
        Category category = getById(id); // không có => 404

        // Đổi sang tên khác mà tên đó đã có => báo lỗi
        if (!category.getName().equals(data.getName())
                && repository.existsByName(data.getName())) {
            throw new IllegalArgumentException("Tên loại sản phẩm đã tồn tại");
        }

        category.setName(data.getName());
        category.setDescription(data.getDescription());
        return repository.save(category); // có id => UPDATE
    }

    public void delete(Long id) {
        Category category = getById(id);
        repository.delete(category);
    }
}
