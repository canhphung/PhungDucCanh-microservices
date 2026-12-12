package com.phcanh.productservice.service;

import com.phcanh.productservice.dto.VariantRequest;
import com.phcanh.productservice.dto.VariantResponse;
import com.phcanh.productservice.entity.Product;
import com.phcanh.productservice.entity.ProductVariant;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.ProductVariantRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    /** Lấy nhiều biến thể một lần (Order đặt hàng, Inventory nhập kho). Thiếu id nào => 404. */
    public List<VariantResponse> getByIds(List<Long> ids) {
        List<Long> unique = ids.stream().distinct().toList();
        if (unique.size() > 100) {
            throw new IllegalArgumentException("Tối đa 100 biến thể mỗi lần");
        }
        Map<Long, ProductVariant> found = repository.findAllById(unique).stream()
                .collect(Collectors.toMap(ProductVariant::getId, v -> v));
        return unique.stream()
                .map(id -> {
                    ProductVariant v = found.get(id);
                    if (v == null) throw new ResourceNotFoundException("Không tìm thấy biến thể id = " + id);
                    return VariantResponse.from(v);
                })
                .toList();
    }

    /** Lấy 1 biến thể theo id. */
    public VariantResponse getById(Long id) {
        return VariantResponse.from(findEntity(id));
    }

    private ProductVariant findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy biến thể id = " + id));
    }

    public VariantResponse create(Long productId, VariantRequest data) {
        Product product = productService.findEntity(productId);

        String sku = data.sku().trim().toUpperCase();
        if (repository.existsBySku(sku)) {
            throw new IllegalArgumentException("SKU đã tồn tại");
        }
        if (repository.existsByProductIdAndSizeAndColor(productId, data.size().trim(), data.color().trim())) {
            throw new IllegalArgumentException(
                    "Mẫu giày đã có size " + data.size() + " màu " + data.color());
        }

        ProductVariant variant = new ProductVariant();
        copyFields(variant, data);
        variant.setProduct(product); // gán quan hệ bằng code (field product bị @JsonIgnore)
        return VariantResponse.from(repository.save(variant));
    }

    public VariantResponse update(Long productId, Long variantId, VariantRequest data) {
        ProductVariant variant = getOfProduct(productId, variantId);

        String sku = data.sku().trim().toUpperCase();
        if (!variant.getSku().equals(sku) && repository.existsBySku(sku)) {
            throw new IllegalArgumentException("SKU đã tồn tại");
        }
        String size = data.size().trim(), color = data.color().trim();
        boolean changedSizeOrColor = !variant.getSize().equals(size) || !variant.getColor().equals(color);
        if (changedSizeOrColor && repository.existsByProductIdAndSizeAndColor(productId, size, color)) {
            throw new IllegalArgumentException("Mẫu giày đã có size " + size + " màu " + color);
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

    private void copyFields(ProductVariant target, VariantRequest source) {
        target.setSize(source.size().trim());
        target.setColor(source.color().trim());
        target.setSku(source.sku().trim().toUpperCase());
        target.setPrice(source.price()); // null = dùng giá mẫu giày
        target.setActive(source.active() != null ? source.active() : true);
    }
}
