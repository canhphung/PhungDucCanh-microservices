package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.FitRating;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** averageRating = null khi chưa có đánh giá; fitCounts luôn đủ 3 khóa TIGHT/FIT/LOOSE (0 nếu không có). */
public record ReviewListResponse(Double averageRating, Long count, Map<FitRating, Long> fitCounts,
                                 List<ReviewResponse> reviews) {

    public static ReviewListResponse of(List<ReviewResponse> reviews) {
        Map<FitRating, Long> fitCounts = new EnumMap<>(FitRating.class);
        for (FitRating f : FitRating.values()) fitCounts.put(f, 0L);
        reviews.forEach(r -> fitCounts.merge(r.fit(), 1L, Long::sum));
        Double average = reviews.isEmpty() ? null
                : reviews.stream().mapToInt(ReviewResponse::rating).average().orElseThrow();
        return new ReviewListResponse(average, (long) reviews.size(), fitCounts, reviews);
    }
}
