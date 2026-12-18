package com.phcanh.orderservice.controller;

import com.phcanh.orderservice.dto.CartItemRequest;
import com.phcanh.orderservice.dto.CartResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import com.phcanh.orderservice.service.CartService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Giỏ hàng làm theo nghiệp vụ (mỗi khách 1 giỏ), không CRUD thô từng bảng:
 *
 *   GET    /api/carts/customer/{customerId}                       => xem giỏ
 *   POST   /api/carts/customer/{customerId}/items                 => thêm sản phẩm
 *   PUT    /api/carts/customer/{customerId}/items/{itemId}?quantity=5 => đổi số lượng
 *   DELETE /api/carts/customer/{customerId}/items/{itemId}        => xóa 1 mục
 *   DELETE /api/carts/customer/{customerId}/items                 => xóa hết
 */
@RestController
@RequestMapping("/api/carts/customer/{customerId}")
@Validated
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @GetMapping
    public CartResponse get(@PathVariable Long customerId) {
        return CartResponse.from(service.getByCustomer(customerId));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(@PathVariable Long customerId,
                                                @Valid @RequestBody CartItemRequest item) {
        return ResponseEntity.status(HttpStatus.CREATED).body(CartResponse.from(service.addItem(customerId, item)));
    }

    @PutMapping("/items/{itemId}")
    public CartResponse updateItem(@PathVariable Long customerId,
                                   @PathVariable Long itemId,
                                   @RequestParam @Min(value = 1, message = "Số lượng phải lớn hơn 0")
                                   @Max(value = 100, message = "Số lượng tối đa 100") int quantity) {
        return CartResponse.from(service.updateItem(customerId, itemId, quantity));
    }

    @DeleteMapping("/items/{itemId}")
    public CartResponse removeItem(@PathVariable Long customerId,
                                   @PathVariable Long itemId) {
        return CartResponse.from(service.removeItem(customerId, itemId));
    }

    @DeleteMapping("/items")
    public ResponseEntity<Void> clear(@PathVariable Long customerId) {
        service.clear(customerId);
        return ResponseEntity.noContent().build();
    }
}
