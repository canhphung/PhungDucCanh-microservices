package com.phcanh.inventoryservice.controller;

import com.phcanh.inventoryservice.dto.ReservationRequest;
import com.phcanh.inventoryservice.dto.ReservationResponse;
import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Giữ hàng (Order, Return gọi nội bộ):
 *   POST /api/reservations                            => giữ nhiều biến thể, đủ hết hoặc không giữ gì
 *   GET  /api/reservations/{type}/{referenceId}         => xem hàng đang giữ
 *   POST /api/reservations/{type}/{referenceId}/commit  => xuất kho phần đang giữ
 *   POST /api/reservations/{type}/{referenceId}/release => trả lại kho
 */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping
    public ReservationResponse reserve(@Valid @RequestBody ReservationRequest request) {
        try {
            return service.reserve(request);
        } catch (DataIntegrityViolationException duplicate) {
            // 2 request trùng đến cùng lúc: unique key chặn request sau, trả kết quả request trước đã lưu
            return service.get(request.referenceType(), request.referenceId());
        }
    }

    @GetMapping("/{type}/{referenceId}")
    public ReservationResponse get(@PathVariable ReferenceType type, @PathVariable Long referenceId) {
        return service.get(type, referenceId);
    }

    @PostMapping("/{type}/{referenceId}/commit")
    public ReservationResponse commit(@PathVariable ReferenceType type, @PathVariable Long referenceId) {
        return service.commit(type, referenceId);
    }

    @PostMapping("/{type}/{referenceId}/release")
    public ReservationResponse release(@PathVariable ReferenceType type, @PathVariable Long referenceId) {
        return service.release(type, referenceId);
    }
}
