package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.FitRating;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReviewListResponseTest {

    private static ReviewResponse review(int rating, FitRating fit) {
        return new ReviewResponse(1L, 1L, "42", "An", rating, fit, null, null);
    }

    @Test
    void tinhDiemTrungBinhVaDemDoVuaChan() {
        ReviewListResponse res = ReviewListResponse.of(List.of(
                review(5, FitRating.FIT), review(4, FitRating.FIT), review(3, FitRating.TIGHT)));
        assertEquals(4.0, res.averageRating());
        assertEquals(3L, res.count());
        assertEquals(Map.of(FitRating.TIGHT, 1L, FitRating.FIT, 2L, FitRating.LOOSE, 0L), res.fitCounts());
    }

    @Test
    void chuaCoDanhGia() {
        ReviewListResponse res = ReviewListResponse.of(List.of());
        assertNull(res.averageRating());
        assertEquals(0L, res.count());
        assertEquals(Map.of(FitRating.TIGHT, 0L, FitRating.FIT, 0L, FitRating.LOOSE, 0L), res.fitCounts());
    }
}
