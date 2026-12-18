package com.phcanh.customerservice.controller;

import com.phcanh.customerservice.dto.AddressRequest;
import com.phcanh.customerservice.dto.AddressResponse;
import com.phcanh.customerservice.dto.CustomerResponse;
import com.phcanh.customerservice.dto.CustomerUpdateRequest;
import com.phcanh.customerservice.dto.LoginRequest;
import com.phcanh.customerservice.dto.PageResponse;
import com.phcanh.customerservice.dto.RegisterRequest;
import com.phcanh.customerservice.dto.ShippingInfoResponse;
import com.phcanh.customerservice.entity.CustomerStatus;
import com.phcanh.customerservice.service.AddressService;
import com.phcanh.customerservice.service.CustomerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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

import java.util.List;

/**
 *   POST   /api/customers/register                          => đăng ký
 *   POST   /api/customers/login                             => đăng nhập (JWT làm buổi sau)
 *   GET    /api/customers?keyword=&status=&page=&size=      => Admin: danh sách, tìm kiếm (phân trang)
 *   GET    /api/customers/{id}                              => chi tiết
 *   PUT    /api/customers/{id}                              => cập nhật thông tin, size chân
 *   PATCH  /api/customers/{id}/status?status=               => Admin: khóa / mở khóa
 *   GET    /api/customers/{id}/addresses                    => sổ địa chỉ (mặc định đứng đầu)
 *   POST   /api/customers/{id}/addresses                    => thêm địa chỉ
 *   PUT    /api/customers/{id}/addresses/{addressId}        => sửa địa chỉ
 *   PATCH  /api/customers/{id}/addresses/{addressId}/default => đặt mặc định
 *   DELETE /api/customers/{id}/addresses/{addressId}        => xóa địa chỉ
 *   GET    /api/customers/{id}/shipping-info?addressId=     => (nội bộ) Order lấy địa chỉ giao khi đặt hàng
 * {id} tạm lấy từ URL; khi làm JWT sẽ lấy từ token để khách không xem được dữ liệu người khác.
 */
@RestController
@Validated
@RequestMapping("/api/customers")
public class CustomerController {

    private static final String ID_MSG = "Id phải là số dương";

    private final CustomerService service;
    private final AddressService addressService;

    public CustomerController(CustomerService service, AddressService addressService) {
        this.service = service;
        this.addressService = addressService;
    }

    @PostMapping("/register")
    public ResponseEntity<CustomerResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.register(request));
    }

    @PostMapping("/login")
    public CustomerResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping
    public PageResponse<CustomerResponse> search(
            @RequestParam(required = false) @Size(max = 100, message = "Từ khóa tối đa 100 ký tự") String keyword,
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang phải >= 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Số dòng mỗi trang từ 1 đến 100")
            @Max(value = 100, message = "Số dòng mỗi trang từ 1 đến 100") int size) {
        return service.search(keyword, status, page, size);
    }

    @GetMapping("/{id}")
    public CustomerResponse getById(@PathVariable @Positive(message = ID_MSG) Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable @Positive(message = ID_MSG) Long id,
                                   @Valid @RequestBody CustomerUpdateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public CustomerResponse updateStatus(@PathVariable @Positive(message = ID_MSG) Long id,
                                         @RequestParam CustomerStatus status) {
        return service.updateStatus(id, status);
    }

    @GetMapping("/{id}/addresses")
    public List<AddressResponse> getAddresses(@PathVariable @Positive(message = ID_MSG) Long id) {
        return addressService.getAll(id);
    }

    @PostMapping("/{id}/addresses")
    public ResponseEntity<AddressResponse> createAddress(@PathVariable @Positive(message = ID_MSG) Long id,
                                                         @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.create(id, request));
    }

    @PutMapping("/{id}/addresses/{addressId}")
    public AddressResponse updateAddress(@PathVariable @Positive(message = ID_MSG) Long id,
                                         @PathVariable @Positive(message = ID_MSG) Long addressId,
                                         @Valid @RequestBody AddressRequest request) {
        return addressService.update(id, addressId, request);
    }

    @PatchMapping("/{id}/addresses/{addressId}/default")
    public AddressResponse setDefaultAddress(@PathVariable @Positive(message = ID_MSG) Long id,
                                             @PathVariable @Positive(message = ID_MSG) Long addressId) {
        return addressService.setDefault(id, addressId);
    }

    @DeleteMapping("/{id}/addresses/{addressId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable @Positive(message = ID_MSG) Long id,
                                              @PathVariable @Positive(message = ID_MSG) Long addressId) {
        addressService.delete(id, addressId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/shipping-info")
    public ShippingInfoResponse getShippingInfo(@PathVariable @Positive(message = ID_MSG) Long id,
                                                @RequestParam(required = false) @Positive(message = ID_MSG) Long addressId) {
        return service.getShippingInfo(id, addressId);
    }
}
