package com.phcanh.orderservice.controller;

import com.phcanh.orderservice.dto.OrderRequest;
import com.phcanh.orderservice.dto.OrderResponse;
import com.phcanh.orderservice.dto.VariantResponse;
import com.phcanh.orderservice.dto.CancelOrderRequest;
import com.phcanh.orderservice.dto.OrderPaidRequest;
import com.phcanh.orderservice.dto.OrderInfoRequest;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import java.util.List;

/**
 *   GET    /api/orders?customerId=&status=        => danh sách / lọc
 *   GET    /api/orders/{id}                       => chi tiết (kèm items)
 *   POST   /api/orders                            => đặt hàng (gọi Product Service lấy giá)
 *   PUT    /api/orders/{id}                       => sửa địa chỉ, ghi chú
 *   PATCH  /api/orders/{id}/status?status=...     => đổi trạng thái
 *   DELETE /api/orders/{id}                       => xóa đơn
 *   GET    /api/orders/variant/{id}               => lấy biến thể từ Product Service (test RestClient)
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public List<OrderResponse> getAll(@RequestParam(required = false) Long customerId,
                              @RequestParam(required = false) OrderStatus status) {
        return service.getAll(customerId, status);
    }

    @GetMapping("/variant/{id}")
    public VariantResponse getVariant(@PathVariable Long id) {
        return service.getVariant(id);
    }

    @GetMapping("/{id}")
    public OrderResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOrder(request));
    }

    @PutMapping("/{id}")
    public OrderResponse updateInfo(@PathVariable Long id, @Valid @RequestBody OrderInfoRequest order) {
        return service.updateInfo(id, order);
    }

    // PATCH: cập nhật 1 phần (chỉ trạng thái)
    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @RequestParam OrderStatus status) {
        return service.updateStatus(id, status);
    }

    // Hủy đơn (khách hoặc Admin): trả hàng đang giữ về kho. Body có thể bỏ trống
    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, @Valid @RequestBody(required = false) CancelOrderRequest request) {
        return service.cancel(id, request);
    }

    // (nội bộ) Payment báo đơn đã thanh toán online: PENDING -> CONFIRMED
    @PostMapping("/{id}/paid")
    public OrderResponse paid(@PathVariable Long id, @Valid @RequestBody OrderPaidRequest request) {
        return service.paid(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
