package com.phcanh.orderservice.dto;

import jakarta.validation.constraints.Size;

/** Sửa địa chỉ, ghi chú của đơn đang chờ xác nhận. */
public record OrderInfoRequest(

        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String shippingAddress,

        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
        String note
) {}
