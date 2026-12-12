package com.phcanh.orderservice.dto;

import com.phcanh.orderservice.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrderRequest(

        @NotNull(message = "customerId không được để trống")
        Long customerId,

        // Địa chỉ lấy từ sổ địa chỉ bên Customer Service, không nhận địa chỉ gõ tay từ client
        @NotNull(message = "Vui lòng chọn địa chỉ nhận hàng")
        Long addressId,

        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
        String note,

        // Client chọn lúc đặt hàng; Payment lấy phương thức từ đơn, không chọn lại
        @NotNull(message = "Vui lòng chọn phương thức thanh toán")
        PaymentMethod paymentMethod,

        // Không bắt buộc. Promotion kiểm tra và tính tiền giảm, client không gửi số tiền giảm
        @Size(max = 30, message = "Mã giảm giá tối đa 30 ký tự")
        String voucherCode,

        @NotEmpty(message = "Đơn hàng phải có sản phẩm")
        List<@NotNull @Valid OrderItemRequest> items
) {}
