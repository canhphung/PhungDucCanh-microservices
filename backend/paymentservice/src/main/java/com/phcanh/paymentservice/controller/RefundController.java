package com.phcanh.paymentservice.controller;

import com.phcanh.paymentservice.dto.RefundRequest;
import com.phcanh.paymentservice.dto.RefundResponse;
import com.phcanh.paymentservice.entity.RefundStatus;
import com.phcanh.paymentservice.service.RefundService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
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
 * Hoàn tiền:
 *   POST  /api/refunds                          => (nội bộ) Order/Return tạo yêu cầu hoàn, idempotent
 *   GET   /api/refunds?orderId=&customerId=&status= => danh sách
 *   PATCH /api/refunds/{id}/complete            => Admin xác nhận đã chuyển tiền hoàn
 */
@RestController
@RequestMapping("/api/refunds")
public class RefundController {

    private final RefundService service;

    public RefundController(RefundService service) {
        this.service = service;
    }

    @PostMapping
    public RefundResponse create(@Valid @RequestBody RefundRequest request) {
        try {
            return service.create(request);
        } catch (DataIntegrityViolationException duplicate) {
            // 2 request cùng lúc: partial unique index chặn request sau => trả refund đã có (ORDER_CANCEL) hoặc 409
            return service.findExisting(request).orElseThrow(() -> duplicate);
        }
    }

    @GetMapping
    public List<RefundResponse> search(@RequestParam(required = false) Long orderId,
                                       @RequestParam(required = false) Long customerId,
                                       @RequestParam(required = false) RefundStatus status) {
        return service.search(orderId, customerId, status);
    }

    @PatchMapping("/{id}/complete")
    public RefundResponse complete(@PathVariable Long id) {
        return service.complete(id);
    }
}
