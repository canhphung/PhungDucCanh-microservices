package com.phcanh.paymentservice.controller;

import com.phcanh.paymentservice.dto.RefundRequest;
import com.phcanh.paymentservice.dto.RefundResponse;
import com.phcanh.paymentservice.entity.RefundStatus;
import com.phcanh.paymentservice.service.RefundService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/**
 * Hoàn tiền:
 *   POST  /api/refunds                          => (nội bộ) Order/Return tạo yêu cầu hoàn, idempotent (201 mới / 200 đã có)
 *   GET   /api/refunds?orderId=&customerId=&status= => danh sách
 *   PATCH /api/refunds/{id}/complete            => Admin xác nhận đã chuyển tiền hoàn
 */
@RestController
@Validated
@RequestMapping("/api/refunds")
public class RefundController {

    private static final Logger log = LoggerFactory.getLogger(RefundController.class);

    private final RefundService service;

    public RefundController(RefundService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<RefundResponse> create(@Valid @RequestBody RefundRequest request) {
        Optional<RefundResponse> existing = service.findExisting(request);
        if (existing.isPresent()) return ResponseEntity.ok(existing.get());
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
        } catch (DataIntegrityViolationException duplicate) {
            // 2 request cùng lúc: partial unique index chặn request sau => trả refund đã có (ORDER_CANCEL) hoặc 409
            log.info("Tạo trùng hoàn tiền orderId={} source={}, trả bản đã có", request.orderId(), request.source());
            return ResponseEntity.ok(service.findExisting(request).orElseThrow(() -> duplicate));
        }
    }

    @GetMapping
    public List<RefundResponse> search(@RequestParam(required = false) @Positive Long orderId,
                                       @RequestParam(required = false) @Positive Long customerId,
                                       @RequestParam(required = false) RefundStatus status) {
        return service.search(orderId, customerId, status);
    }

    @PatchMapping("/{id}/complete")
    public RefundResponse complete(@PathVariable @Positive Long id) {
        return service.complete(id);
    }
}
