package com.phcanh.productservice.service;

import com.phcanh.productservice.dto.CategoryRequest;
import com.phcanh.productservice.dto.CategoryResponse;
import com.phcanh.productservice.entity.Category;
import com.phcanh.productservice.exception.ConflictException;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.CategoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Tầng Service: chứa logic nghiệp vụ (kiểm tra dữ liệu, báo lỗi),
 * gọi Repository để đọc/ghi DB. Controller KHÔNG gọi Repository trực tiếp.
 */
@Service
public class CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryService.class);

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
            throw new ConflictException("Tên loại sản phẩm đã tồn tại");
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(data.description());
        CategoryResponse saved = CategoryResponse.from(repository.save(category));
        log.info("Tạo loại sản phẩm id={}", saved.id());
        return saved;
    }

    public CategoryResponse update(Long id, CategoryRequest data) {
        Category category = findEntity(id);
        String name = data.name().trim();
        // Đổi sang tên khác mà tên đó đã có => báo lỗi (so không phân biệt hoa thường như collation của MariaDB)
        if (!category.getName().equalsIgnoreCase(name) && repository.existsByName(name)) {
            throw new ConflictException("Tên loại sản phẩm đã tồn tại");
        }
        category.setName(name);
        category.setDescription(data.description());
        return CategoryResponse.from(repository.save(category));
    }

    // Còn mẫu giày tham chiếu => DB báo lỗi, GlobalExceptionHandler trả 409
    public void delete(Long id) {
        repository.delete(findEntity(id));
        log.info("Xóa loại sản phẩm id={}", id);
    }
}
