package com.phcanh.paymentservice.dto;

import com.phcanh.paymentservice.entity.RefundSource;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Order (hủy đơn đã trả tiền) hoặc Return (trả hàng) gọi. */
public record RefundRequest(
        @NotNull(message = "orderId không được để trống") @Positive(message = "orderId phải lớn hơn 0") Long orderId,
        @NotNull(message = "Nguồn hoàn tiền là bắt buộc") RefundSource source,
        @Positive(message = "returnRequestId phải lớn hơn 0") Long returnRequestId,
        @NotNull(message = "Số tiền hoàn là bắt buộc") @Positive(message = "Số tiền hoàn phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Số tiền hoàn tối đa 13 chữ số, 2 chữ số thập phân") BigDecimal amount,
        @Size(max = 255, message = "Lý do tối đa 255 ký tự") String reason
) {}
