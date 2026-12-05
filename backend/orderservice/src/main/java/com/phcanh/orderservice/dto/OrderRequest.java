package com.phcanh.orderservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrderRequest(

        @NotNull(message = "customerId không được để trống")
        Long customerId,

        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String shippingAddress,

        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
        String note,

        @NotEmpty(message = "Đơn hàng phải có sản phẩm")
        List<@NotNull @Valid OrderItemRequest> items
) {}
