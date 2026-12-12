package com.phcanh.orderservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

// Return Service báo đã duyệt trả hàng: cộng returnedQuantity cho từng dòng của đơn
public record OrderReturnRequest(
        @NotNull(message = "returnRequestId không được để trống") Long returnRequestId,
        @NotEmpty(message = "Danh sách sản phẩm trả không được để trống") List<@NotNull @Valid Line> items) {

    public record Line(
            @NotNull(message = "orderItemId không được để trống") Long orderItemId,
            @NotNull(message = "Số lượng không được để trống") @Min(value = 1, message = "Số lượng phải lớn hơn 0") Integer quantity) {}
}
