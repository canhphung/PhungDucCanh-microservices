package com.phcanh.productservice.service;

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
    public List<Product> search(String keyword, Long categoryId) {
        if (keyword != null && !keyword.isBlank()) {
            return repository.findByNameContainingIgnoreCase(keyword);
        }
        if (categoryId != null) {
            return repository.findByCategoryId(categoryId);
        }
        return repository.findAll();
    }

    public Product getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy sản phẩm id = " + id));
    }

    public Product create(Product data) {
        Product product = new Product();
        copyFields(product, data);
        return repository.save(product);
    }

    public Product update(Long id, Product data) {
        Product product = getById(id);
        copyFields(product, data); // danh sách ảnh và biến thể giữ nguyên
        return repository.save(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = getById(id);
        repository.delete(product); // cascade = ALL => ảnh và biến thể bị xóa theo
    }

    // ================== Ảnh sản phẩm ==================

    public ProductImage addImage(Long productId, ProductImage data) {
        Product product = getById(productId); // sản phẩm không có => 404

        ProductImage image = new ProductImage();
        image.setImageUrl(data.getImageUrl());
        image.setProduct(product); // gán quan hệ bằng code (vì field product bị @JsonIgnore)
        return imageRepository.save(image);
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

    /**
     * Chép dữ liệu client gửi lên vào entity.
     * Category và Brand được TÌM LẠI trong DB theo id:
     *  - id sai => 404
     *  - client không thể sửa tên Category/Brand thông qua API Product
     */
    private void copyFields(Product target, Product source) {
        target.setName(source.getName());
        target.setDescription(source.getDescription());
        target.setPrice(source.getPrice());
        // quantity đã chuyển sang ProductVariant (tồn kho theo size/màu)
        target.setActive(source.getActive() != null ? source.getActive() : true);

        if (source.getCategory() != null && source.getCategory().getId() != null) {
            target.setCategory(categoryService.getById(source.getCategory().getId()));
        } else {
            target.setCategory(null);
        }

        if (source.getBrand() != null && source.getBrand().getId() != null) {
            target.setBrand(brandService.getById(source.getBrand().getId()));
        } else {
            target.setBrand(null);
        }
    }
}
