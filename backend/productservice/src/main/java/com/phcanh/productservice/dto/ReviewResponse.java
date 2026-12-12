package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.FitRating;
import com.phcanh.productservice.entity.Review;

import java.time.LocalDateTime;

/** Không trả customerId ra ngoài: trang chi tiết là công khai, chỉ hiện tên khách tự nhập. */
public record ReviewResponse(Long id, Long productId, String size, String displayName, Integer rating,
                             FitRating fit, String comment, LocalDateTime createdAt) {

    public static ReviewResponse from(Review e) {
        return new ReviewResponse(e.getId(), e.getProduct().getId(), e.getSize(), e.getDisplayName(),
                e.getRating(), e.getFit(), e.getComment(), e.getCreatedAt());
    }
}
