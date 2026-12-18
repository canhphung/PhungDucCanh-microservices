package com.phcanh.inventoryservice.controller;

import com.phcanh.inventoryservice.dto.AvailabilityResponse;
import com.phcanh.inventoryservice.dto.MigrationResponse;
import com.phcanh.inventoryservice.dto.PageResponse;
import com.phcanh.inventoryservice.dto.StockExportRequest;
import com.phcanh.inventoryservice.dto.StockImportRequest;
import com.phcanh.inventoryservice.dto.StockResponse;
import com.phcanh.inventoryservice.dto.TransactionResponse;
import com.phcanh.inventoryservice.entity.TransactionType;
import com.phcanh.inventoryservice.service.StockService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Tồn kho theo biến thể:
 *   GET   /api/stocks?productId=&lowStock=true&q=   => danh sách / cảnh báo size sắp hết / tìm theo sku, tên
 *   GET   /api/stocks/{variantId}                   => 1 biến thể
 *   GET   /api/stocks/availability?variantIds=1,2   => số còn bán được (Client, Order)
 *   POST  /api/stocks/import                        => nhập kho (IMPORT) / nhập hàng hoàn (RETURN_IN)
 *   POST  /api/stocks/export                        => xuất kho thủ công, bắt buộc lý do
 *   PATCH /api/stocks/{variantId}/threshold?value=  => đổi ngưỡng cảnh báo
 *   GET   /api/stocks/transactions?variantId=&type=&from=&to=&page=&size= => lịch sử nhập/xuất (phân trang)
 *   POST  /api/stocks/migrate-from-product          => chạy 1 lần: chép tồn kho cũ từ Product
 * import/export là hành động trên tồn kho (trả tồn kho sau khi đổi), không tạo tài nguyên mới => 200.
 */
@RestController
@Validated
@RequestMapping("/api/stocks")
public class StockController {

    private final StockService service;

    public StockController(StockService service) {
        this.service = service;
    }

    @GetMapping
    public List<StockResponse> search(@RequestParam(required = false) @Positive Long productId,
                                      @RequestParam(defaultValue = "false") boolean lowStock,
                                      @RequestParam(required = false) @Size(max = 100) String q) {
        return service.search(productId, lowStock, q);
    }

    @GetMapping("/{variantId}")
    public StockResponse getById(@PathVariable @Positive Long variantId) {
        return service.getById(variantId);
    }

    @GetMapping("/availability")
    public List<AvailabilityResponse> availability(@RequestParam List<Long> variantIds) {
        return service.availability(variantIds);
    }

    @PostMapping("/import")
    public List<StockResponse> importStock(@Valid @RequestBody StockImportRequest request) {
        return service.importStock(request);
    }

    @PostMapping("/export")
    public StockResponse export(@Valid @RequestBody StockExportRequest request) {
        return service.export(request);
    }

    @PatchMapping("/{variantId}/threshold")
    public StockResponse updateThreshold(@PathVariable @Positive Long variantId,
                                         @RequestParam @Min(value = 0, message = "Ngưỡng cảnh báo phải >= 0")
                                         @Max(value = 1000, message = "Ngưỡng cảnh báo tối đa 1000") int value) {
        return service.updateThreshold(variantId, value);
    }

    @GetMapping("/transactions")
    public PageResponse<TransactionResponse> transactions(
            @RequestParam(required = false) @Positive Long variantId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.transactions(variantId, type, from, to, page, size);
    }

    @PostMapping("/migrate-from-product")
    public MigrationResponse migrate() {
        return service.migrateFromProduct();
    }
}
