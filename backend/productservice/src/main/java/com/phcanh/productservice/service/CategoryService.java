package com.phcanh.productservice.service;

import com.phcanh.productservice.dto.CategoryRequest;
import com.phcanh.productservice.dto.CategoryResponse;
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

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public List<CategoryResponse> getAll() {
        return repository.findAll().stream().map(CategoryResponse::from).toList();
    }

    public CategoryResponse getById(Long id) {
        return CategoryResponse.from(findEntity(id));
    }

    /** Lấy Entity để dùng nội bộ (ProductService gán category cho mẫu giày). Không có => 404. */
    public Category findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy loại sản phẩm id = " + id));
    }

    public CategoryResponse create(CategoryRequest data) {
        String name = data.name().trim();
        if (repository.existsByName(name)) {
            throw new IllegalArgumentException("Tên loại sản phẩm đã tồn tại");
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(data.description());
        return CategoryResponse.from(repository.save(category));
    }

    public CategoryResponse update(Long id, CategoryRequest data) {
        Category category = findEntity(id);
        String name = data.name().trim();
        // Đổi sang tên khác mà tên đó đã có => báo lỗi
        if (!category.getName().equals(name) && repository.existsByName(name)) {
            throw new IllegalArgumentException("Tên loại sản phẩm đã tồn tại");
        }
        category.setName(name);
        category.setDescription(data.description());
        return CategoryResponse.from(repository.save(category));
    }

    // Còn mẫu giày tham chiếu => DB báo lỗi, GlobalExceptionHandler trả 409
    public void delete(Long id) {
        repository.delete(findEntity(id));
    }
}
