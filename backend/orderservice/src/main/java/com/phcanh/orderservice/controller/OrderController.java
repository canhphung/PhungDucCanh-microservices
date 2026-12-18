package com.phcanh.orderservice.controller;

import com.phcanh.orderservice.dto.OrderRequest;
import com.phcanh.orderservice.dto.OrderResponse;
import com.phcanh.orderservice.dto.OrderReturnRequest;
import com.phcanh.orderservice.dto.OrderStatsResponse;
import com.phcanh.orderservice.dto.PurchaseCheckResponse;
import com.phcanh.orderservice.dto.TopProductResponse;
import com.phcanh.orderservice.dto.CancelOrderRequest;
import com.phcanh.orderservice.dto.OrderPaidRequest;
import com.phcanh.orderservice.dto.OrderInfoRequest;
import com.phcanh.orderservice.dto.PageResponse;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.entity.PaymentMethod;
import com.phcanh.orderservice.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
 *   GET    /api/orders?customerId=&status=&paymentMethod=&from=&to=&q=&page=&size= => danh sách phân trang
 *   GET    /api/orders/{id}?customerId=           => chi tiết (kèm items); customerId khác chủ đơn => 404
 *   POST   /api/orders                            => đặt hàng (gọi Product Service lấy giá)
 *   PUT    /api/orders/{id}?customerId=           => sửa địa chỉ, ghi chú
 *   PATCH  /api/orders/{id}/status?status=...     => đổi trạng thái
 *   DELETE /api/orders/{id}                       => xóa đơn
 *   POST   /api/orders/{id}/returns               => (nội bộ) Return báo đã trả hàng
 *   GET    /api/orders/purchased?customerId=&productId=&variantId= => (nội bộ) khách đã nhận mẫu giày (đúng biến thể) này chưa
 *   GET    /api/orders/stats?from=&to=            => thống kê doanh thu (Admin)
 *   GET    /api/orders/top-products?limit=        => mẫu giày bán chạy
 */
@RestController
@RequestMapping("/api/orders")
@Validated
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<OrderResponse> getAll(
            @RequestParam(required = false) @Positive(message = "customerId không hợp lệ") Long customerId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @Size(max = 100, message = "Từ khóa tối đa 100 ký tự") String q,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page phải >= 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size phải từ 1 đến 100")
            @Max(value = 100, message = "size phải từ 1 đến 100") int size) {
        return service.search(customerId, status, paymentMethod, from, to, q, page, size);
    }

    // Path cố định khai báo riêng, không bị hiểu nhầm là /{id}
    @GetMapping("/purchased")
    public PurchaseCheckResponse purchased(@RequestParam @Positive(message = "customerId không hợp lệ") Long customerId,
                                           @RequestParam @Positive(message = "productId không hợp lệ") Long productId,
                                           @RequestParam(required = false) @Positive(message = "variantId không hợp lệ") Long variantId) {
        return service.purchased(customerId, productId, variantId);
    }

    @GetMapping("/stats")
    public OrderStatsResponse stats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.stats(from, to);
    }

    @GetMapping("/top-products")
    public List<TopProductResponse> topProducts(@RequestParam(defaultValue = "8") @Min(value = 1, message = "limit phải từ 1 đến 50")
                                                @Max(value = 50, message = "limit phải từ 1 đến 50") int limit) {
        return service.topProducts(limit);
    }

    @GetMapping("/{id}")
    public OrderResponse getById(@PathVariable Long id,
                                 @RequestParam(required = false) @Positive(message = "customerId không hợp lệ") Long customerId) {
        return service.getById(id, customerId);
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOrder(request));
    }

    @PutMapping("/{id}")
    public OrderResponse updateInfo(@PathVariable Long id,
                                    @RequestParam(required = false) @Positive(message = "customerId không hợp lệ") Long customerId,
                                    @Valid @RequestBody OrderInfoRequest order) {
        return service.updateInfo(id, customerId, order);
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

    // (nội bộ) Return báo đã duyệt trả hàng; gọi lại cùng returnRequestId không cộng lần hai
    @PostMapping("/{id}/returns")
    public OrderResponse addReturn(@PathVariable Long id, @Valid @RequestBody OrderReturnRequest request) {
        return service.addReturn(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
