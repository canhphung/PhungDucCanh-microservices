package com.phcanh.paymentservice.controller;

import com.phcanh.paymentservice.dto.ConfirmRequest;
import com.phcanh.paymentservice.dto.PaymentRequest;
import com.phcanh.paymentservice.dto.PaymentResponse;
import com.phcanh.paymentservice.dto.PaymentStatsResponse;
import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.PaymentStatus;
import com.phcanh.paymentservice.service.PaymentService;
import com.phcanh.paymentservice.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.util.List;

/**
 * Giao dịch thanh toán:
 *   POST  /api/payments                                   => tạo giao dịch cho đơn (Client)
 *   GET   /api/payments?orderId=&customerId=&status=&method=&q=&from=&to=&page=&size=
 *                                                         => PageResponse, mới nhất trước (Admin, Client luôn gửi customerId)
 *   GET   /api/payments/{id}?customerId=                  => chi tiết kèm refund
 *   PATCH /api/payments/{id}/confirm                      => xác nhận đã nhận tiền (Admin: chuyển khoản; Order: COD)
 *   POST  /api/payments/{id}/simulate?customerId=&success= => ví điện tử mô phỏng (Client)
 *   GET   /api/payments/stats?from=&to=                   => đã thu / đã hoàn theo phương thức (Admin)
 */
@RestController
@Validated
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public PageResponse<PaymentResponse> search(@RequestParam(required = false) @Positive Long orderId,
                                                @RequestParam(required = false) @Positive Long customerId,
                                                @RequestParam(required = false) PaymentStatus status,
                                                @RequestParam(required = false) PaymentMethod method,
                                                @RequestParam(required = false) @Size(max = 30) String q,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                                @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.search(orderId, customerId, status, method, q, from, to, page, size);
    }

    @GetMapping("/stats")
    public List<PaymentStatsResponse> stats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.stats(from, to);
    }

    @GetMapping("/{id}")
    public PaymentResponse getById(@PathVariable @Positive Long id, @RequestParam(required = false) @Positive Long customerId) {
        return service.getById(id, customerId);
    }

    @PatchMapping("/{id}/confirm")
    public PaymentResponse confirm(@PathVariable @Positive Long id, @Valid @RequestBody(required = false) ConfirmRequest request) {
        return service.confirm(id, request != null ? request.note() : null);
    }

    @PostMapping("/{id}/simulate")
    public PaymentResponse simulate(@PathVariable @Positive Long id, @RequestParam @Positive Long customerId,
                                    @RequestParam boolean success) {
        return service.simulate(id, customerId, success);
    }
}
