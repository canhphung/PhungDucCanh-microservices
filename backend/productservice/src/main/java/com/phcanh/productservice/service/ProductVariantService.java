package com.phcanh.productservice.service;

import com.phcanh.productservice.dto.VariantResponse;
import com.phcanh.productservice.entity.Product;
import com.phcanh.productservice.entity.ProductVariant;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.ProductVariantRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductVariantService {

    private final ProductVariantRepository repository;
    private final ProductService productService;

    public ProductVariantService(ProductVariantRepository repository,
                                 ProductService productService) {
        this.repository = repository;
        this.productService = productService;
    }

    /** Danh sách biến thể của 1 mẫu giày. */
    public List<VariantResponse> getByProduct(Long productId) {
        productService.findEntity(productId); // mẫu giày không có => 404
        return repository.findByProductId(productId).stream().map(VariantResponse::from).toList();
    }

    /** Lấy 1 biến thể theo id (Order Service gọi khi đặt hàng). */
    public VariantResponse getById(Long id) {
        return VariantResponse.from(findEntity(id));
    }

    private ProductVariant findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy biến thể id = " + id));
    }

    public VariantResponse create(Long productId, ProductVariant data) {
        Product product = productService.findEntity(productId);

        if (repository.existsBySku(data.getSku())) {
            throw new IllegalArgumentException("SKU đã tồn tại");
        }
        if (repository.existsByProductIdAndSizeAndColor(productId, data.getSize(), data.getColor())) {
            throw new IllegalArgumentException(
                    "Mẫu giày đã có size " + data.getSize() + " màu " + data.getColor());
        }

        ProductVariant variant = new ProductVariant();
        copyFields(variant, data);
        variant.setProduct(product); // gán quan hệ bằng code (field product bị @JsonIgnore)
        return VariantResponse.from(repository.save(variant));
    }

    public VariantResponse update(Long productId, Long variantId, ProductVariant data) {
        ProductVariant variant = getOfProduct(productId, variantId);

        if (!variant.getSku().equals(data.getSku()) && repository.existsBySku(data.getSku())) {
            throw new IllegalArgumentException("SKU đã tồn tại");
        }
        boolean changedSizeOrColor = !variant.getSize().equals(data.getSize())
                || !variant.getColor().equals(data.getColor());
        if (changedSizeOrColor
                && repository.existsByProductIdAndSizeAndColor(productId, data.getSize(), data.getColor())) {
            throw new IllegalArgumentException(
                    "Mẫu giày đã có size " + data.getSize() + " màu " + data.getColor());
        }

        copyFields(variant, data);
        return VariantResponse.from(repository.save(variant));
    }

    public void delete(Long productId, Long variantId) {
        repository.delete(getOfProduct(productId, variantId));
    }

    // ================== Hàm phụ ==================

    /** Lấy biến thể và đảm bảo nó thuộc đúng mẫu giày trên URL. */
    private ProductVariant getOfProduct(Long productId, Long variantId) {
        ProductVariant variant = findEntity(variantId);
        if (!variant.getProduct().getId().equals(productId)) {
            throw new ResourceNotFoundException(
                    "Biến thể id = " + variantId + " không thuộc mẫu giày id = " + productId);
        }
        return variant;
    }

    private void copyFields(ProductVariant target, ProductVariant source) {
        target.setSize(source.getSize().trim());
        target.setColor(source.getColor().trim());
        target.setSku(source.getSku().trim().toUpperCase());
        target.setPrice(source.getPrice()); // null = dùng giá mẫu giày
        target.setQuantity(source.getQuantity() != null ? source.getQuantity() : 0);
        target.setActive(source.getActive() != null ? source.getActive() : true);
    }
}
