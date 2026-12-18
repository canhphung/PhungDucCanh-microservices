package com.phcanh.productservice.service;

import com.phcanh.productservice.client.OrderClient;
import com.phcanh.productservice.dto.ReviewListResponse;
import com.phcanh.productservice.dto.ReviewRequest;
import com.phcanh.productservice.dto.ReviewResponse;
import com.phcanh.productservice.entity.Product;
import com.phcanh.productservice.entity.ProductVariant;
import com.phcanh.productservice.entity.Review;
import com.phcanh.productservice.exception.BadRequestException;
import com.phcanh.productservice.exception.ConflictException;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.ProductVariantRepository;
import com.phcanh.productservice.repository.ReviewRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);

    private final ReviewRepository repository;
    private final ProductService productService;
    private final ProductVariantRepository variantRepository;
    private final OrderClient orderClient;

    public ReviewService(ReviewRepository repository, ProductService productService,
                         ProductVariantRepository variantRepository, OrderClient orderClient) {
        this.repository = repository;
        this.productService = productService;
        this.variantRepository = variantRepository;
        this.orderClient = orderClient;
    }

    public ReviewListResponse getByProduct(Long productId) {
        productService.findEntity(productId); // mẫu giày không có => 404
        return ReviewListResponse.of(repository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(ReviewResponse::from).toList());
    }

    public ReviewResponse create(Long productId, ReviewRequest data) {
        Product product = productService.findEntity(productId);
        ProductVariant variant = null;
        if (data.variantId() != null) {
            variant = variantRepository.findById(data.variantId())
                    .filter(v -> v.getProduct().getId().equals(productId))
                    .orElseThrow(() -> new BadRequestException("Biến thể không thuộc mẫu giày này"));
        }
        if (repository.existsByCustomerIdAndProductId(data.customerId(), productId)) {
            throw new ConflictException("Bạn đã đánh giá mẫu giày này");
        }
        // Order down => ResourceAccessException => 503, không lưu đánh giá
        // Có chọn size: size hiện công khai trong đánh giá nên phải là biến thể khách đã nhận
        if (!orderClient.hasPurchased(data.customerId(), productId, variant != null ? variant.getId() : null)) {
            log.warn("Từ chối đánh giá: khách id={} chưa nhận mẫu giày id={} (variant {})", data.customerId(), productId,
                    variant != null ? variant.getId() : null);
            throw new BadRequestException(variant != null ? "Bạn chỉ có thể chọn size đã nhận hàng của mẫu giày này"
                    : "Bạn chỉ có thể đánh giá giày đã nhận hàng");
        }

        Review review = new Review();
        review.setProduct(product);
        review.setVariantId(variant != null ? variant.getId() : null);
        review.setSize(variant != null ? variant.getSize() : null);
        review.setCustomerId(data.customerId());
        review.setDisplayName(data.displayName().trim());
        review.setRating(data.rating());
        review.setFit(data.fit());
        review.setComment(data.comment());
        // Hai request cùng lúc lọt qua existsBy... thì UNIQUE(customer_id, product_id) chặn => 409
        Review saved = repository.save(review);
        log.info("Tạo đánh giá id={} cho mẫu giày id={}", saved.getId(), productId);
        return ReviewResponse.from(saved);
    }

    public void delete(Long id) {
        repository.delete(repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đánh giá id = " + id)));
        log.info("Xóa đánh giá id={}", id);
    }
}
