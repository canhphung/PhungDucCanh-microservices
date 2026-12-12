package com.phcanh.productservice.controller;

import com.phcanh.productservice.dto.ReviewListResponse;
import com.phcanh.productservice.dto.ReviewRequest;
import com.phcanh.productservice.dto.ReviewResponse;
import com.phcanh.productservice.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *   GET    /api/products/{productId}/reviews  => danh sách, điểm trung bình, thống kê độ vừa chân
 *   POST   /api/products/{productId}/reviews  => khách đã nhận hàng gửi đánh giá
 *   DELETE /api/reviews/{id}                  => Admin gỡ đánh giá vi phạm
 */
@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping("/products/{productId}/reviews")
    public ReviewListResponse getByProduct(@PathVariable Long productId) {
        return service.getByProduct(productId);
    }

    @PostMapping("/products/{productId}/reviews")
    public ResponseEntity<ReviewResponse> create(@PathVariable Long productId,
                                                 @Valid @RequestBody ReviewRequest data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(productId, data));
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
