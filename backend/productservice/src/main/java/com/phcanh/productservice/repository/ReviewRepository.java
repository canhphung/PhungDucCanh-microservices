package com.phcanh.productservice.repository;

import com.phcanh.productservice.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByProductIdOrderByCreatedAtDesc(Long productId);

    boolean existsByCustomerIdAndProductId(Long customerId, Long productId);

    // Điểm trung bình và số đánh giá của nhiều mẫu trong 1 câu (tránh N+1 ở trang danh sách)
    @Query("select r.product.id as productId, avg(r.rating) as average, count(r) as total "
            + "from Review r where r.product.id in :productIds group by r.product.id")
    List<RatingStat> statsByProductIds(Collection<Long> productIds);

    interface RatingStat {
        Long getProductId();
        Double getAverage();
        Long getTotal();
    }
}
