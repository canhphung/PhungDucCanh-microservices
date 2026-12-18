package com.phcanh.productservice.service;

import com.phcanh.productservice.client.InventoryClient;
import com.phcanh.productservice.dto.VariantRequest;
import com.phcanh.productservice.dto.VariantResponse;
import com.phcanh.productservice.entity.Product;
import com.phcanh.productservice.entity.ProductVariant;
import com.phcanh.productservice.exception.BadRequestException;
import com.phcanh.productservice.exception.ConflictException;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.ProductVariantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProductVariantService {

    private static final Logger log = LoggerFactory.getLogger(ProductVariantService.class);

    private final ProductVariantRepository repository;
    private final ProductService productService;
    private final InventoryClient inventoryClient;

    public ProductVariantService(ProductVariantRepository repository,
                                 ProductService productService, InventoryClient inventoryClient) {
        this.repository = repository;
        this.productService = productService;
        this.inventoryClient = inventoryClient;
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
            throw new BadRequestException("Tối đa 100 biến thể mỗi lần");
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
            throw new ConflictException("SKU đã tồn tại");
        }
        if (repository.existsByProductIdAndSizeAndColor(productId, data.size().trim(), data.color().trim())) {
            throw new ConflictException(
                    "Mẫu giày đã có size " + data.size() + " màu " + data.color());
        }

        ProductVariant variant = new ProductVariant();
        copyFields(variant, data);
        variant.setProduct(product);
        ProductVariant saved = repository.save(variant);
        log.info("Tạo biến thể id={} cho mẫu giày id={}", saved.getId(), productId);
        return VariantResponse.from(saved);
    }

    public VariantResponse update(Long productId, Long variantId, VariantRequest data) {
        ProductVariant variant = getOfProduct(productId, variantId);

        String sku = data.sku().trim().toUpperCase();
        if (!variant.getSku().equals(sku) && repository.existsBySku(sku)) {
            throw new ConflictException("SKU đã tồn tại");
        }
        String size = data.size().trim(), color = data.color().trim();
        boolean changedSizeOrColor = !variant.getSize().equals(size) || !variant.getColor().equals(color);
        if (changedSizeOrColor && repository.existsByProductIdAndSizeAndColor(productId, size, color)) {
            throw new ConflictException("Mẫu giày đã có size " + size + " màu " + color);
        }
        // Kho, đơn hàng, đổi trả đã chụp size/màu/SKU cũ: đổi ở đây sẽ làm sai các bản chụp đó
        if ((changedSizeOrColor || !variant.getSku().equals(sku)) && inventoryClient.hasStock(variantId)) {
            throw new ConflictException("Biến thể đã có tồn kho, không thể đổi size/màu/SKU. Hãy tạo biến thể mới và ngừng bán biến thể này");
        }

        copyFields(variant, data);
        ProductVariant saved = repository.save(variant);
        log.info("Cập nhật biến thể id={} của mẫu giày id={}", variantId, productId);
        return VariantResponse.from(saved);
    }

    public void delete(Long productId, Long variantId) {
        ProductVariant variant = getOfProduct(productId, variantId);
        if (inventoryClient.hasStock(variantId)) {
            throw new ConflictException("Biến thể đã có tồn kho hoặc đơn hàng, không thể xóa. Hãy ngừng bán (tắt Đang bán) thay vì xóa");
        }
        repository.delete(variant);
        log.info("Xóa biến thể id={} của mẫu giày id={}", variantId, productId);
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
        target.setActive(source.active() == null || source.active());
    }
}
