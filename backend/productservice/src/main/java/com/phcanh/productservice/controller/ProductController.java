package com.phcanh.productservice.controller;

import com.phcanh.productservice.dto.ProductRequest;
import com.phcanh.productservice.dto.ProductResponse;
import com.phcanh.productservice.dto.ImageRequest;
import com.phcanh.productservice.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 *   GET    /api/products?keyword=&categoryId=&brandId=&size=&color=&minPrice=&maxPrice=&active=&sort=
 *                                               => danh sách / tìm kiếm / lọc
 *   GET    /api/products/{id}                   => chi tiết (kèm category, brand, images)
 *   POST   /api/products                        => thêm mới
 *   PUT    /api/products/{id}                   => cập nhật
 *   DELETE /api/products/{id}                   => xóa (xóa luôn ảnh)
 *   POST   /api/products/{id}/images            => thêm ảnh
 *   DELETE /api/products/{id}/images/{imageId}  => xóa ảnh
 */
@RestController
@Validated
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    // @RequestParam(required = false): tham số ?keyword=... có thể có hoặc không
    @GetMapping
    public List<ProductResponse> search(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) @Positive(message = "categoryId phải lớn hơn 0") Long categoryId,
                                        @RequestParam(required = false) @Positive(message = "brandId phải lớn hơn 0") Long brandId,
                                        @RequestParam(required = false) String size,
                                        @RequestParam(required = false) String color,
                                        @RequestParam(required = false) @PositiveOrZero(message = "Giá không được âm") BigDecimal minPrice,
                                        @RequestParam(required = false) @PositiveOrZero(message = "Giá không được âm") BigDecimal maxPrice,
                                        @RequestParam(required = false) Boolean active,
                                        @RequestParam(required = false) String sort) {
        return service.search(keyword, categoryId, brandId, size, color, minPrice, maxPrice, active, sort);
    }

    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest product) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(product));
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest product) {
        return service.update(id, product);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/images")
    public ResponseEntity<ProductResponse.Image> addImage(@PathVariable Long id,
                                                 @Valid @RequestBody ImageRequest image) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addImage(id, image));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ResponseEntity<Void> deleteImage(@PathVariable Long id,
                                            @PathVariable Long imageId) {
        service.deleteImage(id, imageId);
        return ResponseEntity.noContent().build();
    }
}
