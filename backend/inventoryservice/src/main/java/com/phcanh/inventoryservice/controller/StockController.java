package com.phcanh.inventoryservice.controller;

import com.phcanh.inventoryservice.dto.AvailabilityResponse;
import com.phcanh.inventoryservice.dto.MigrationResponse;
import com.phcanh.inventoryservice.dto.StockExportRequest;
import com.phcanh.inventoryservice.dto.StockImportRequest;
import com.phcanh.inventoryservice.dto.StockResponse;
import com.phcanh.inventoryservice.dto.TransactionResponse;
import com.phcanh.inventoryservice.entity.TransactionType;
import com.phcanh.inventoryservice.service.StockService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Tồn kho theo biến thể:
 *   GET   /api/stocks?productId=&lowStock=true      => danh sách / cảnh báo size sắp hết
 *   GET   /api/stocks/{variantId}                   => 1 biến thể
 *   GET   /api/stocks/availability?variantIds=1,2   => số còn bán được (Client, Order)
 *   POST  /api/stocks/import                        => nhập kho (IMPORT) / nhập hàng hoàn (RETURN_IN)
 *   POST  /api/stocks/export                        => xuất kho thủ công, bắt buộc lý do
 *   PATCH /api/stocks/{variantId}/threshold?value=  => đổi ngưỡng cảnh báo
 *   GET   /api/stocks/transactions?variantId=&type= => lịch sử nhập/xuất
 *   POST  /api/stocks/migrate-from-product          => chạy 1 lần: chép tồn kho cũ từ Product
 */
@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockService service;

    public StockController(StockService service) {
        this.service = service;
    }

    @GetMapping
    public List<StockResponse> search(@RequestParam(required = false) Long productId,
                                      @RequestParam(defaultValue = "false") boolean lowStock) {
        return service.search(productId, lowStock);
    }

    @GetMapping("/{variantId}")
    public StockResponse getById(@PathVariable Long variantId) {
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
    public StockResponse updateThreshold(@PathVariable Long variantId, @RequestParam int value) {
        return service.updateThreshold(variantId, value);
    }

    @GetMapping("/transactions")
    public List<TransactionResponse> transactions(@RequestParam(required = false) Long variantId,
                                                  @RequestParam(required = false) TransactionType type) {
        return service.transactions(variantId, type);
    }

    @PostMapping("/migrate-from-product")
    public MigrationResponse migrate() {
        return service.migrateFromProduct();
    }
}
