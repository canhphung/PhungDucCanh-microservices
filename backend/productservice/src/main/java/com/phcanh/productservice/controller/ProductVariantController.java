package com.phcanh.productservice.controller;

import com.phcanh.productservice.dto.VariantResponse;
import com.phcanh.productservice.entity.ProductVariant;
import com.phcanh.productservice.service.ProductVariantService;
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
 * Biến thể size/màu của mẫu giày:
 *
 *   GET    /api/products/{productId}/variants               => biến thể của 1 mẫu
 *   POST   /api/products/{productId}/variants               => thêm biến thể
 *   PUT    /api/products/{productId}/variants/{variantId}   => sửa biến thể
 *   DELETE /api/products/{productId}/variants/{variantId}   => xóa biến thể
 *   GET    /api/variants/{id}                               => xem 1 biến thể (dùng cho Order ở Lab 03)
 */
@RestController
@RequestMapping("/api")
public class ProductVariantController {

    private final ProductVariantService service;

    public ProductVariantController(ProductVariantService service) {
        this.service = service;
    }

    @GetMapping("/products/{productId}/variants")
    public List<VariantResponse> getByProduct(@PathVariable Long productId) {
        return service.getByProduct(productId);
    }

    @PostMapping("/products/{productId}/variants")
    public ResponseEntity<VariantResponse> create(@PathVariable Long productId,
                                                 @Valid @RequestBody ProductVariant variant) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(productId, variant));
    }

    @PutMapping("/products/{productId}/variants/{variantId}")
    public VariantResponse update(@PathVariable Long productId,
                                 @PathVariable Long variantId,
                                 @Valid @RequestBody ProductVariant variant) {
        return service.update(productId, variantId, variant);
    }

    @DeleteMapping("/products/{productId}/variants/{variantId}")
    public ResponseEntity<Void> delete(@PathVariable Long productId,
                                       @PathVariable Long variantId) {
        service.delete(productId, variantId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/variants/{id}")
    public VariantResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }
}
