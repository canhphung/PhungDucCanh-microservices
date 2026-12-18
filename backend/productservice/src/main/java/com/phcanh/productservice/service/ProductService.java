package com.phcanh.productservice.service;

import com.phcanh.productservice.client.InventoryClient;
import com.phcanh.productservice.dto.ImageRequest;
import com.phcanh.productservice.dto.ProductRequest;
import com.phcanh.productservice.dto.ProductResponse;
import com.phcanh.productservice.dto.VariantResponse;
import com.phcanh.productservice.entity.Product;
import com.phcanh.productservice.entity.ProductImage;
import com.phcanh.productservice.exception.BadRequestException;
import com.phcanh.productservice.exception.ConflictException;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.ProductImageRepository;
import com.phcanh.productservice.repository.ProductRepository;
import com.phcanh.productservice.repository.ReviewRepository;
import org.springframework.data.domain.Sort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository repository;
    private final ProductImageRepository imageRepository;
    private final CategoryService categoryService;
    private final BrandService brandService;
    private final ReviewRepository reviewRepository;
    private final InventoryClient inventoryClient;

    public ProductService(ProductRepository repository,
                          ProductImageRepository imageRepository,
                          CategoryService categoryService,
                          BrandService brandService,
                          ReviewRepository reviewRepository,
                          InventoryClient inventoryClient) {
        this.inventoryClient = inventoryClient;
        this.repository = repository;
        this.imageRepository = imageRepository;
        this.categoryService = categoryService;
        this.brandService = brandService;
        this.reviewRepository = reviewRepository;
    }

    /**
     * GET /api/products?keyword=&categoryId=&brandId=&size=&color=&minPrice=&maxPrice=&sort=
     * Các điều kiện kết hợp với nhau (AND). sort: price_asc | price_desc | newest, mặc định theo id.
     */
    public List<ProductResponse> search(String keyword, Long categoryId, Long brandId, String size, String color,
                                        BigDecimal minPrice, BigDecimal maxPrice, Boolean active, String sort) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("Giá thấp nhất phải nhỏ hơn hoặc bằng giá cao nhất");
        }
        List<Product> products = repository.search(blankToNull(keyword), categoryId, brandId,
                blankToNull(size), blankToNull(color), minPrice, maxPrice, active, toSort(sort));
        if (products.isEmpty()) return List.of(); // tránh câu "in ()" rỗng
        Map<Long, ReviewRepository.RatingStat> stats = reviewRepository
                .statsByProductIds(products.stream().map(Product::getId).toList()).stream()
                .collect(Collectors.toMap(ReviewRepository.RatingStat::getProductId, s -> s));
        return products.stream().map(p -> toResponse(p, stats.get(p.getId()))).toList();
    }

    public ProductResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    private static Sort toSort(String sort) {
        if (sort == null || sort.isBlank()) return Sort.by("id");
        return switch (sort) {
            case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id"));
            case "price_desc" -> Sort.by("price").descending().and(Sort.by("id"));
            case "newest" -> Sort.by("id").descending(); // id tự tăng nên id lớn = mới thêm
            default -> throw new BadRequestException("sort chỉ nhận price_asc, price_desc hoặc newest");
        };
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Lấy Entity để dùng nội bộ (ProductVariantService, ảnh). Không có => 404. */
    public Product findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy sản phẩm id = " + id));
    }

    public ProductResponse create(ProductRequest data) {
        Product product = new Product();
        copyFields(product, data);
        Product saved = repository.save(product);
        log.info("Tạo mẫu giày id={}", saved.getId());
        return toResponse(saved);
    }

    public ProductResponse update(Long id, ProductRequest data) {
        Product product = findEntity(id);
        copyFields(product, data); // danh sách ảnh và biến thể giữ nguyên
        Product saved = repository.save(product);
        log.info("Cập nhật mẫu giày id={}", id);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Product product = findEntity(id);
        if (inventoryClient.hasStockForProduct(id)) {
            throw new ConflictException("Mẫu giày đã có tồn kho hoặc đơn hàng, không thể xóa. Hãy ngừng bán thay vì xóa");
        }
        repository.delete(product); // cascade = ALL => ảnh và biến thể bị xóa theo
        log.info("Xóa mẫu giày id={} cùng {} biến thể", id, product.getVariants().size());
    }

    // ================== Ảnh sản phẩm ==================

    public ProductResponse.Image addImage(Long productId, ImageRequest data) {
        Product product = findEntity(productId); // sản phẩm không có => 404

        ProductImage image = new ProductImage();
        image.setImageUrl(data.imageUrl().trim());
        image.setProduct(product);
        ProductImage saved = imageRepository.save(image);
        log.info("Thêm ảnh id={} cho mẫu giày id={}", saved.getId(), productId);
        return new ProductResponse.Image(saved.getId(), saved.getImageUrl());
    }

    public void deleteImage(Long productId, Long imageId) {
        ProductImage image = imageRepository.findById(imageId)
                // ảnh phải thuộc đúng sản phẩm trên URL
                .filter(img -> img.getProduct().getId().equals(productId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy ảnh id = " + imageId));
        imageRepository.delete(image);
        log.info("Xóa ảnh id={} của mẫu giày id={}", imageId, productId);
    }

    // ================== Hàm phụ ==================

    private ProductResponse toResponse(Product p) {
        List<ReviewRepository.RatingStat> stats = p.getId() == null ? List.of()
                : reviewRepository.statsByProductIds(List.of(p.getId()));
        return toResponse(p, stats.isEmpty() ? null : stats.get(0));
    }

    private ProductResponse toResponse(Product p, ReviewRepository.RatingStat stat) {
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getActive(),
                p.getCategory() != null ? p.getCategory().getId() : null,
                p.getCategory() != null ? p.getCategory().getName() : null,
                p.getBrand() != null ? p.getBrand().getId() : null,
                p.getBrand() != null ? p.getBrand().getName() : null,
                p.getImages().stream()
                        .map(img -> new ProductResponse.Image(img.getId(), img.getImageUrl()))
                        .toList(),
                p.getVariants().stream().map(VariantResponse::from).toList(),
                stat != null ? stat.getAverage() : null,
                stat != null ? stat.getTotal() : 0L
        );
    }

    /**
     * Chép dữ liệu client gửi lên vào entity.
     * Category và Brand được TÌM LẠI trong DB theo id:
     *  - id sai => 404
     *  - client không thể sửa tên Category/Brand thông qua API Product
     */
    private void copyFields(Product target, ProductRequest source) {
        target.setName(source.name().trim());
        target.setDescription(source.description());
        target.setPrice(source.price());
        target.setActive(source.active() == null || source.active());
        target.setCategory(source.categoryId() != null ? categoryService.findEntity(source.categoryId()) : null);
        target.setBrand(source.brandId() != null ? brandService.findEntity(source.brandId()) : null);
    }
}
