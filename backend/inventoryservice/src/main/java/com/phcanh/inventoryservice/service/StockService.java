package com.phcanh.inventoryservice.service;

import com.phcanh.inventoryservice.client.ProductClient;
import com.phcanh.inventoryservice.dto.AvailabilityResponse;
import com.phcanh.inventoryservice.dto.MigrationResponse;
import com.phcanh.inventoryservice.dto.ProductVariantInfo;
import com.phcanh.inventoryservice.dto.StockExportRequest;
import com.phcanh.inventoryservice.dto.StockImportRequest;
import com.phcanh.inventoryservice.dto.StockItem;
import com.phcanh.inventoryservice.dto.StockResponse;
import com.phcanh.inventoryservice.dto.TransactionResponse;
import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.entity.Stock;
import com.phcanh.inventoryservice.entity.StockLevel;
import com.phcanh.inventoryservice.entity.StockTransaction;
import com.phcanh.inventoryservice.entity.TransactionType;
import com.phcanh.inventoryservice.exception.ConflictException;
import com.phcanh.inventoryservice.exception.ResourceNotFoundException;
import com.phcanh.inventoryservice.repository.StockRepository;
import com.phcanh.inventoryservice.repository.StockTransactionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StockService {

    static final int MAX_BATCH = 100;

    private final StockRepository stockRepository;
    private final StockTransactionRepository transactionRepository;
    private final ProductClient productClient;

    public StockService(StockRepository stockRepository, StockTransactionRepository transactionRepository,
                        ProductClient productClient) {
        this.stockRepository = stockRepository;
        this.transactionRepository = transactionRepository;
        this.productClient = productClient;
    }

    /** GET /api/stocks?productId=&lowStock=true. lowStock: còn bán được <= ngưỡng cảnh báo (gồm cả hết hàng). */
    public List<StockResponse> search(Long productId, boolean lowStock) {
        return stockRepository.findAll(Sort.by("productId", "variantId")).stream()
                .filter(s -> productId == null || s.getProductId().equals(productId))
                .filter(s -> !lowStock || s.getAvailable() <= s.getLowStockThreshold())
                .map(StockResponse::from)
                .toList();
    }

    public StockResponse getById(Long variantId) {
        return StockResponse.from(stockRepository.findById(variantId)
                .orElseThrow(() -> notFound(variantId)));
    }

    /** Biến thể chưa có dòng tồn kho trả available = 0, không 404, để trang chi tiết vẫn hiển thị được. */
    public List<AvailabilityResponse> availability(List<Long> variantIds) {
        List<Long> ids = variantIds.stream().distinct().toList();
        if (ids.size() > MAX_BATCH) {
            throw new IllegalArgumentException("Tối đa " + MAX_BATCH + " biến thể mỗi lần");
        }
        Map<Long, Stock> found = stockRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Stock::getVariantId, Function.identity()));
        return ids.stream().map(id -> {
            Stock s = found.get(id);
            int available = s != null ? s.getAvailable() : 0;
            int threshold = s != null ? s.getLowStockThreshold() : 0;
            return new AvailabilityResponse(id, available, StockLevel.of(available, threshold));
        }).toList();
    }

    /**
     * Nhập kho nhiều biến thể. Không có reference => IMPORT; referenceType=RETURN => RETURN_IN,
     * gọi lặp với cùng (RETURN, referenceId) thì bỏ qua biến thể đã nhập.
     */
    @Transactional
    public List<StockResponse> importStock(StockImportRequest request) {
        TransactionType type;
        if (request.referenceType() == null) {
            if (request.referenceId() != null) throw new IllegalArgumentException("Thiếu referenceType");
            type = TransactionType.IMPORT;
        } else if (request.referenceType() == ReferenceType.ORDER) {
            throw new IllegalArgumentException("Chỉ nhập hàng hoàn cho yêu cầu đổi/trả");
        } else {
            if (request.referenceId() == null) throw new IllegalArgumentException("Thiếu referenceId");
            type = TransactionType.RETURN_IN;
        }

        Map<Long, Integer> items = merge(request.items());
        createMissing(items.keySet());

        List<StockResponse> result = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : items.entrySet()) {
            Long variantId = e.getKey();
            if (type == TransactionType.RETURN_IN && transactionRepository.existsByTypeAndReferenceTypeAndReferenceIdAndVariantId(
                    type, request.referenceType(), request.referenceId(), variantId)) {
                result.add(getById(variantId));
                continue;
            }
            Stock stock = lock(variantId);
            stock.setOnHand(stock.getOnHand() + e.getValue());
            record(stock, type, e.getValue(), request.referenceType(), request.referenceId(), request.note());
            result.add(StockResponse.from(stock));
        }
        return result;
    }

    /** Xuất thủ công: không được lấy vào phần đang giữ cho đơn. */
    @Transactional
    public StockResponse export(StockExportRequest request) {
        Stock stock = lock(request.variantId());
        if (request.quantity() > stock.getAvailable()) {
            throw new ConflictException("Chỉ còn " + stock.getAvailable() + " đôi có thể xuất");
        }
        stock.setOnHand(stock.getOnHand() - request.quantity());
        record(stock, TransactionType.EXPORT, request.quantity(), null, null, request.note().trim());
        return StockResponse.from(stock);
    }

    @Transactional
    public StockResponse updateThreshold(Long variantId, int value) {
        if (value < 0) throw new IllegalArgumentException("Ngưỡng cảnh báo phải >= 0");
        Stock stock = lock(variantId);
        stock.setLowStockThreshold(value);
        return StockResponse.from(stock);
    }

    public List<TransactionResponse> transactions(Long variantId, TransactionType type) {
        return transactionRepository.search(variantId, type).stream().map(TransactionResponse::from).toList();
    }

    /**
     * Chạy một lần khi Product còn trả quantity: chép tồn kho cũ sang đây (transaction MIGRATION).
     * Biến thể đã có dòng thì bỏ qua nên chạy lại an toàn. Product lỗi => cả lần chuyển rollback.
     */
    @Transactional
    public MigrationResponse migrateFromProduct() {
        int created = 0, skipped = 0, total = 0;
        for (ProductVariantInfo.Product product : productClient.getProducts()) {
            for (ProductVariantInfo v : product.variants()) {
                if (stockRepository.existsById(v.id())) {
                    skipped++;
                    continue;
                }
                int quantity = v.quantity() != null ? v.quantity() : 0;
                Stock stock = newStock(v);
                stock.setOnHand(quantity);
                stockRepository.save(stock);
                if (quantity > 0) record(stock, TransactionType.MIGRATION, quantity, null, null, "Chuyển từ Product Service");
                created++;
                total += quantity;
            }
        }
        return new MigrationResponse(created, skipped, total);
    }

    // ================== Hàm phụ ==================

    /** Tạo dòng tồn kho (on_hand = 0) cho biến thể lần đầu nhập; thông tin hiển thị lấy từ Product. */
    private void createMissing(Iterable<Long> variantIds) {
        List<Long> missing = new ArrayList<>();
        variantIds.forEach(id -> {
            if (!stockRepository.existsById(id)) missing.add(id);
        });
        if (missing.isEmpty()) return;
        // Product trả 404 nếu có id không tồn tại => GlobalExceptionHandler chuyển tiếp, không ghi gì
        for (ProductVariantInfo v : productClient.getVariants(missing)) {
            stockRepository.saveAndFlush(newStock(v));
        }
    }

    private static Stock newStock(ProductVariantInfo v) {
        Stock stock = new Stock();
        stock.setVariantId(v.id());
        stock.setProductId(v.productId());
        stock.setProductName(v.productName());
        stock.setSku(v.sku());
        stock.setSize(v.size());
        stock.setColor(v.color());
        return stock;
    }

    Stock lock(Long variantId) {
        return stockRepository.lockById(variantId).orElseThrow(() -> notFound(variantId));
    }

    void record(Stock stock, TransactionType type, int quantity, ReferenceType refType, Long refId, String note) {
        StockTransaction t = new StockTransaction();
        t.setVariantId(stock.getVariantId());
        t.setType(type);
        t.setQuantity(quantity);
        t.setBalanceAfter(stock.getOnHand());
        t.setReferenceType(refType);
        t.setReferenceId(refId);
        t.setNote(note != null && !note.isBlank() ? note.trim() : null);
        transactionRepository.save(t);
    }

    /** Gộp các dòng trùng variantId, sắp theo variantId để mọi transaction khóa dòng cùng một thứ tự (tránh deadlock). */
    static Map<Long, Integer> merge(List<StockItem> items) {
        Map<Long, Integer> merged = new TreeMap<>();
        items.forEach(i -> merged.merge(i.variantId(), i.quantity(), Integer::sum));
        return merged;
    }

    private static ResourceNotFoundException notFound(Long variantId) {
        return new ResourceNotFoundException("Chưa có tồn kho cho biến thể id = " + variantId);
    }
}
