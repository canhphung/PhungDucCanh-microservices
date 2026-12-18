package com.phcanh.orderservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

// Return Service báo đã duyệt trả hàng: cộng returnedQuantity cho từng dòng của đơn.
// refundAmount: số tiền đã hoàn, để trừ khỏi doanh thu (không bắt buộc)
public record OrderReturnRequest(
        @NotNull(message = "returnRequestId không được để trống") @Positive(message = "returnRequestId không hợp lệ") Long returnRequestId,
        @NotEmpty(message = "Danh sách sản phẩm trả không được để trống")
        @Size(max = 100, message = "Tối đa 100 dòng mỗi lần") List<@NotNull @Valid Line> items,
        @PositiveOrZero(message = "Số tiền hoàn không hợp lệ") BigDecimal refundAmount) {

    public record Line(
            @NotNull(message = "orderItemId không được để trống") @Positive(message = "orderItemId không hợp lệ") Long orderItemId,
            @NotNull(message = "Số lượng không được để trống") @Min(value = 1, message = "Số lượng phải lớn hơn 0") Integer quantity) {}
}
