package com.phcanh.productservice.service;

import com.phcanh.productservice.dto.ImageRequest;
import com.phcanh.productservice.dto.ProductRequest;
import com.phcanh.productservice.dto.ProductResponse;
import com.phcanh.productservice.dto.VariantResponse;
import com.phcanh.productservice.entity.Product;
import com.phcanh.productservice.entity.ProductImage;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.ProductImageRepository;
import com.phcanh.productservice.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final ProductImageRepository imageRepository;
    private final CategoryService categoryService;
    private final BrandService brandService;

    public ProductService(ProductRepository repository,
                          ProductImageRepository imageRepository,
                          CategoryService categoryService,
                          BrandService brandService) {
        this.repository = repository;
        this.imageRepository = imageRepository;
        this.categoryService = categoryService;
        this.brandService = brandService;
    }

    /**
     * GET /api/products                  => tất cả
     * GET /api/products?keyword=galaxy   => tìm theo tên
     * GET /api/products?categoryId=1     => lọc theo loại
     */
    public List<ProductResponse> search(String keyword, Long categoryId) {
        List<Product> products;
        if (keyword != null && !keyword.isBlank()) {
            products = repository.findByNameContainingIgnoreCase(keyword);
        } else if (categoryId != null) {
            products = repository.findByCategoryId(categoryId);
        } else {
            products = repository.findAll();
        }
        return products.stream().map(this::toResponse).toList();
    }

    public ProductResponse getById(Long id) {
        return toResponse(findEntity(id));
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
        return toResponse(repository.save(product));
    }

    public ProductResponse update(Long id, ProductRequest data) {
        Product product = findEntity(id);
        copyFields(product, data); // danh sách ảnh và biến thể giữ nguyên
        return toResponse(repository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        Product product = findEntity(id);
        repository.delete(product); // cascade = ALL => ảnh và biến thể bị xóa theo
    }

    // ================== Ảnh sản phẩm ==================

    public ProductResponse.Image addImage(Long productId, ImageRequest data) {
        Product product = findEntity(productId); // sản phẩm không có => 404

        ProductImage image = new ProductImage();
        image.setImageUrl(data.imageUrl().trim());
        image.setProduct(product); // gán quan hệ bằng code (vì field product bị @JsonIgnore)
        ProductImage saved = imageRepository.save(image);
        return new ProductResponse.Image(saved.getId(), saved.getImageUrl());
    }

    public void deleteImage(Long productId, Long imageId) {
        ProductImage image = imageRepository.findById(imageId)
                // ảnh phải thuộc đúng sản phẩm trên URL
                .filter(img -> img.getProduct().getId().equals(productId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy ảnh id = " + imageId));
        imageRepository.delete(image);
    }

    // ================== Hàm phụ ==================

    private ProductResponse toResponse(Product p) {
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
                p.getVariants().stream().map(VariantResponse::from).toList()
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
        target.setActive(source.active() != null ? source.active() : true);
        target.setCategory(source.categoryId() != null ? categoryService.findEntity(source.categoryId()) : null);
        target.setBrand(source.brandId() != null ? brandService.findEntity(source.brandId()) : null);
    }
}
