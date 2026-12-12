package com.phcanh.returnservice.controller;

import com.phcanh.returnservice.dto.ReturnCreateRequest;
import com.phcanh.returnservice.dto.ReturnDecisionRequest;
import com.phcanh.returnservice.dto.ReturnResponse;
import com.phcanh.returnservice.dto.ReturnStatsResponse;
import com.phcanh.returnservice.entity.ReturnStatus;
import com.phcanh.returnservice.entity.ReturnType;
import com.phcanh.returnservice.service.ReturnService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Yêu cầu đổi size / trả hàng:
 *   POST  /api/return-requests                                   => Client tạo yêu cầu
 *   GET   /api/return-requests?customerId=&orderId=&status=&type= => danh sách (Client luôn truyền customerId)
 *   GET   /api/return-requests/{id}?customerId=                  => chi tiết
 *   GET   /api/return-requests/stats?from=&to=                   => thống kê (Admin)
 *   PATCH /api/return-requests/{id}/cancel?customerId=           => Client hủy khi còn PENDING
 *   PATCH /api/return-requests/{id}/receive                      => Admin đã nhận giày gửi về
 *   PATCH /api/return-requests/{id}/approve                      => Admin duyệt (bấm lại an toàn sau lỗi)
 *   PATCH /api/return-requests/{id}/reject                       => Admin từ chối, bắt buộc adminNote
 */
@RestController
@RequestMapping("/api/return-requests")
public class ReturnController {

    private final ReturnService service;

    public ReturnController(ReturnService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse create(@Valid @RequestBody ReturnCreateRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<ReturnResponse> search(@RequestParam(required = false) Long customerId,
                                       @RequestParam(required = false) Long orderId,
                                       @RequestParam(required = false) ReturnStatus status,
                                       @RequestParam(required = false) ReturnType type) {
        return service.search(customerId, orderId, status, type);
    }

    @GetMapping("/stats")
    public ReturnStatsResponse stats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.stats(from, to);
    }

    @GetMapping("/{id}")
    public ReturnResponse getById(@PathVariable Long id, @RequestParam(required = false) Long customerId) {
        return service.getById(id, customerId);
    }

    @PatchMapping("/{id}/cancel")
    public ReturnResponse cancel(@PathVariable Long id, @RequestParam Long customerId) {
        return service.cancel(id, customerId);
    }

    @PatchMapping("/{id}/receive")
    public ReturnResponse receive(@PathVariable Long id) {
        return service.receive(id);
    }

    @PatchMapping("/{id}/approve")
    public ReturnResponse approve(@PathVariable Long id, @Valid @RequestBody(required = false) ReturnDecisionRequest request) {
        return service.approve(id, request != null ? request.adminNote() : null);
    }

    @PatchMapping("/{id}/reject")
    public ReturnResponse reject(@PathVariable Long id, @Valid @RequestBody(required = false) ReturnDecisionRequest request) {
        return service.reject(id, request != null ? request.adminNote() : null);
    }
}
