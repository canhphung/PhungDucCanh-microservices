package com.phcanh.promotionservice.controller;

import com.phcanh.promotionservice.dto.VoucherRedeemRequest;
import com.phcanh.promotionservice.dto.VoucherReleaseRequest;
import com.phcanh.promotionservice.dto.VoucherRequest;
import com.phcanh.promotionservice.dto.VoucherResponse;
import com.phcanh.promotionservice.dto.VoucherStatsResponse;
import com.phcanh.promotionservice.dto.VoucherStatusRequest;
import com.phcanh.promotionservice.dto.VoucherUsageResponse;
import com.phcanh.promotionservice.dto.VoucherValidateRequest;
import com.phcanh.promotionservice.dto.VoucherValidateResponse;
import com.phcanh.promotionservice.entity.VoucherStatus;
import com.phcanh.promotionservice.repository.VoucherUsageRepository;
import com.phcanh.promotionservice.service.RedemptionService;
import com.phcanh.promotionservice.service.VoucherService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Mã giảm giá:
 *   GET    /api/vouchers?status=&keyword=     => danh sách (Admin)
 *   GET    /api/vouchers/available?customerId= => mã đang chạy (Client)
 *   GET    /api/vouchers/stats?from=&to=       => hiệu quả từng mã (Admin)
 *   POST   /api/vouchers/validate              => kiểm tra + tính tiền giảm, không ghi gì
 *   POST   /api/vouchers/redeem                => (nội bộ, Order) ghi lượt dùng cho đơn
 *   POST   /api/vouchers/release               => (nội bộ, Order) trả lượt khi hủy đơn
 *   GET/PUT/DELETE /api/vouchers/{id}, PATCH /api/vouchers/{id}/status, GET /api/vouchers/{id}/usages
 */
@RestController
@Validated
@RequestMapping("/api/vouchers")
public class VoucherController {

    private static final Logger log = LoggerFactory.getLogger(VoucherController.class);

    private final VoucherService service;
    private final RedemptionService redemption;
    private final VoucherUsageRepository usageRepository;

    public VoucherController(VoucherService service, RedemptionService redemption, VoucherUsageRepository usageRepository) {
        this.service = service;
        this.redemption = redemption;
        this.usageRepository = usageRepository;
    }

    @GetMapping
    public List<VoucherResponse> search(@RequestParam(required = false) @Size(max = 150, message = "Từ khóa tối đa 150 ký tự") String keyword,
                                        @RequestParam(required = false) VoucherStatus status) {
        return service.search(keyword, status);
    }

    @GetMapping("/available")
    public List<VoucherResponse> available(@RequestParam(required = false) @Positive(message = "customerId phải lớn hơn 0") Long customerId) {
        return service.available(customerId);
    }

    @GetMapping("/stats")
    public List<VoucherStatsResponse> stats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.stats(from, to);
    }

    @PostMapping("/validate")
    public VoucherValidateResponse validate(@Valid @RequestBody VoucherValidateRequest request) {
        return redemption.validate(request);
    }

    @PostMapping("/redeem")
    public VoucherUsageResponse redeem(@Valid @RequestBody VoucherRedeemRequest request) {
        try {
            return redemption.redeem(request);
        } catch (DataIntegrityViolationException duplicate) {
            // 2 request redeem cùng orderId đến cùng lúc: unique order_id chặn request sau, trả usage đã lưu
            log.warn("Redeem trùng đồng thời orderId={}, trả usage đã lưu", request.orderId());
            return usageRepository.findByOrderId(request.orderId()).map(VoucherUsageResponse::from).orElseThrow(() -> duplicate);
        }
    }

    @PostMapping("/release")
    public ResponseEntity<Void> release(@Valid @RequestBody VoucherReleaseRequest request) {
        redemption.release(request.orderId(), request.code(), request.customerId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public VoucherResponse getById(@PathVariable @Positive(message = "id phải lớn hơn 0") Long id) {
        return service.getById(id);
    }

    @PostMapping
    public ResponseEntity<VoucherResponse> create(@Valid @RequestBody VoucherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public VoucherResponse update(@PathVariable @Positive(message = "id phải lớn hơn 0") Long id, @Valid @RequestBody VoucherRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public VoucherResponse updateStatus(@PathVariable @Positive(message = "id phải lớn hơn 0") Long id, @Valid @RequestBody VoucherStatusRequest request) {
        return service.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive(message = "id phải lớn hơn 0") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/usages")
    public List<VoucherUsageResponse> usages(@PathVariable @Positive(message = "id phải lớn hơn 0") Long id) {
        return service.usages(id);
    }
}
