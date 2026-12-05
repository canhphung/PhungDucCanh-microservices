package com.phcanh.productservice.controller;

import com.phcanh.productservice.dto.CategoryRequest;
import com.phcanh.productservice.dto.CategoryResponse;
import com.phcanh.productservice.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Tầng Controller: nhận HTTP request, gọi Service, trả JSON.
 *
 *   GET    /api/categories        => danh sách          (200)
 *   GET    /api/categories/{id}   => chi tiết           (200 / 404)
 *   POST   /api/categories        => thêm mới           (201 / 400)
 *   PUT    /api/categories/{id}   => cập nhật           (200 / 400 / 404)
 *   DELETE /api/categories/{id}   => xóa                (204 / 404 / 409)
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public List<CategoryResponse> getAll() {
        return service.getAll();
    }

    // @PathVariable: lấy {id} trên URL
    @GetMapping("/{id}")
    public CategoryResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    // @RequestBody: đọc JSON trong body thành object Category
    // @Valid: kiểm tra các annotation @NotBlank... trong Category
    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest category) {
        CategoryResponse created = service.create(category);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest category) {
        return service.update(id, category);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build(); // 204 No Content
    }
}
